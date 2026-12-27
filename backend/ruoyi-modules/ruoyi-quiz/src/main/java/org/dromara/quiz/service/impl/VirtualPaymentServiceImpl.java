package org.dromara.quiz.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Dict;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.quiz.config.PayProperties;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.Order;
import org.dromara.quiz.domain.vo.AppOrderVo;
import org.dromara.quiz.domain.vo.AppPayParamsVo;
import org.dromara.quiz.enums.OrderChannel;
import org.dromara.quiz.enums.OrderStatus;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.OrderMapper;
import org.dromara.quiz.service.IAppOrderService;
import org.dromara.quiz.service.IVirtualPaymentService;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 微信虚拟支付 Service 实现（FR-I05~I08，§8.5/§9.1）
 * <p>
 * 客户端拉起：服务端拼装 signData（字符串即签名串，客户端原样透传保证一致）并计算
 * paySig（AppKey HMAC-SHA256）/ signature（session_key HMAC-SHA256）；
 * 支付确认三路（发货推送 / 主动查单 / 掉单补偿）共用 {@link IAppOrderService#markPaid} 幂等核心：
 * 条件更新 PENDING → PAID → 写支付记录 → 同一事务授权。
 * <p>
 * 安全校验：推送侧校验订单归属 openid 与实付金额（分）一致，不一致记 error 告警且不发货，
 * 防伪造推送错误开通课程。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class VirtualPaymentServiceImpl implements IVirtualPaymentService {

    /**
     * 掉单补偿扫描时忽略最近 2 分钟内创建的订单（可能正在支付中）
     */
    private static final int RECONCILE_SKIP_RECENT_MINUTES = 2;

    /**
     * 掉单补偿单批扫描上限（每分钟一批，避免微信查单接口压力）
     */
    private static final int RECONCILE_BATCH_SIZE = 50;

    private final OrderMapper orderMapper;
    private final AppUserMapper appUserMapper;
    private final IAppOrderService appOrderService;
    private final WechatVirtualPayClient payClient;
    private final PayProperties payProperties;

    @Override
    public AppPayParamsVo buildPayParams(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        checkOwner(order, userId);
        AppPayParamsVo vo = new AppPayParamsVo();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        // 联调模式：客户端改走 mock 支付接口
        if (payProperties.isMockEnabled()) {
            vo.setMock(true);
            return vo;
        }
        if (OrderStatus.PAID.getCode().equals(order.getStatus())) {
            throw new ServiceException("订单已支付，无需重复支付");
        }
        if (!OrderStatus.PENDING.getCode().equals(order.getStatus())) {
            throw new ServiceException("订单已关闭，请重新下单");
        }
        // 按环境取生效 AppKey（env=0 现网 / env=1 沙箱）
        String effectiveAppKey = payProperties.getEnv() == 1
            ? payProperties.getSandboxAppKey() : payProperties.getAppKey();
        if (StringUtils.isBlank(payProperties.getOfferId()) || StringUtils.isBlank(effectiveAppKey)) {
            throw new ServiceException("虚拟支付未配置，请联系管理员");
        }
        AppUser user = appUserMapper.selectById(userId);
        if (user == null || StringUtils.isBlank(user.getSessionKey())) {
            // session_key 缺失（登录态过期/联调登录），客户端需重新登录后重试
            throw new ServiceException("登录态已失效，请退出后重新进入小程序");
        }

        // 手工拼装 signData（固定字段顺序；值均来自服务端配置/订单，无用户可控字符串，无转义风险）
        String signData = "{\"offerId\":\"" + payProperties.getOfferId()
            + "\",\"buyQuantity\":1,\"env\":" + payProperties.getEnv()
            + ",\"currencyType\":\"CNY\",\"productId\":\"course_" + order.getCourseId()
            + "\",\"goodsPrice\":" + order.getAmount()
            + ",\"outTradeNo\":\"" + order.getOrderNo()
            + "\",\"attach\":\"{\\\"orderId\\\":" + order.getId() + "}\"}";

        vo.setMock(false);
        vo.setMode("short_series_goods");
        vo.setSignData(signData);
        vo.setPaySig(payClient.calcPaySig(signData));
        vo.setSignature(payClient.calcUserSig(signData, user.getSessionKey()));
        return vo;
    }

    @Override
    public AppOrderVo confirmPay(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        checkOwner(order, userId);
        if (OrderStatus.PAID.getCode().equals(order.getStatus())) {
            return appOrderService.toAppVo(order, false); // 幂等：推送已处理
        }
        if (!OrderStatus.PENDING.getCode().equals(order.getStatus())) {
            throw new ServiceException("订单已关闭，请重新下单");
        }
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new ServiceException("登录态异常，请重新登录");
        }
        resolveByQuery(order, user.getOpenid());
        return appOrderService.toAppVo(orderMapper.selectById(orderId), false);
    }

    @Override
    public boolean handleDeliverNotify(String rawBody) {
        Map<String, Object> body = parsePushBody(rawBody);
        String outTradeNo = str(body, "OutTradeNo");
        if (StringUtils.isBlank(outTradeNo)) {
            log.error("发货推送缺少 OutTradeNo，原文：{}", rawBody);
            return true;
        }
        Order order = orderMapper.selectOne(Wrappers.lambdaQuery(Order.class)
            .eq(Order::getOrderNo, outTradeNo));
        if (order == null) {
            log.warn("发货推送无对应订单：outTradeNo={}，原文：{}", outTradeNo, rawBody);
            return true;
        }
        // 幂等：已支付订单直接确认成功（微信重推场景）
        if (!OrderStatus.PENDING.getCode().equals(order.getStatus())) {
            log.info("订单 {} 状态为 {}（非待支付），发货推送幂等跳过：outTradeNo={}",
                order.getId(), order.getStatus(), outTradeNo);
            return true;
        }

        // 归属校验：推送 OpenId 必须与订单归属学员一致（防伪造推送）
        AppUser user = appUserMapper.selectById(order.getUserId());
        if (user == null || !user.getOpenid().equals(str(body, "OpenId"))) {
            log.error("发货推送 OpenId 与订单归属不一致：order={}, outTradeNo={}, openid={}，拒绝处理",
                order.getId(), outTradeNo, str(body, "OpenId"));
            return true;
        }
        // 金额校验：实付金额（分）必须与订单应付金额一致
        Map<String, Object> goodsInfo = nested(body, "GoodsInfo");
        long actualPrice = goodsInfo == null ? -1L
            : Convert.toLong(goodsInfo.get("ActualPrice"), -1L);
        if (actualPrice != order.getAmount()) {
            log.error("发货推送金额不一致：order={}, outTradeNo={}, expected={}分, actual={}分，拒绝处理",
                order.getId(), outTradeNo, order.getAmount(), actualPrice);
            return true;
        }
        Map<String, Object> payInfo = nested(body, "WeChatPayInfo");
        String transactionId = payInfo == null ? null : str(payInfo, "TransactionId");
        if (StringUtils.isBlank(transactionId)) {
            log.error("发货推送缺少 TransactionId：order={}, outTradeNo={}", order.getId(), outTradeNo);
            return false; // 响应 fail 触发微信重推（可能为旧协议报文，重推通常可恢复）
        }
        appOrderService.markPaid(order, transactionId, rawBody);
        log.info("发货推送处理成功：order={}, outTradeNo={}, transaction={}",
            order.getId(), outTradeNo, transactionId);
        return true;
    }

    @Override
    public int reconcilePendingOrders() {
        // 联调模式或未配置虚拟支付时直接跳过（避免每分钟无效的 access_token 失败请求）
        String effectiveAppKey = payProperties.getEnv() == 1
            ? payProperties.getSandboxAppKey() : payProperties.getAppKey();
        if (payProperties.isMockEnabled()
            || StringUtils.isBlank(payProperties.getOfferId())
            || StringUtils.isBlank(effectiveAppKey)) {
            return 0;
        }
        LocalDateTime now = LocalDateTime.now();
        List<Order> pendingOrders = orderMapper.selectList(Wrappers.lambdaQuery(Order.class)
            .eq(Order::getStatus, OrderStatus.PENDING.getCode())
            .eq(Order::getChannel, OrderChannel.WXPAY.getCode())
            .ge(Order::getCreatedAt, now.minusMinutes(payProperties.getPendingTimeoutMinutes()))
            .le(Order::getCreatedAt, now.minusMinutes(RECONCILE_SKIP_RECENT_MINUTES))
            .orderByAsc(Order::getId)
            .last("limit " + RECONCILE_BATCH_SIZE));
        int confirmed = 0;
        for (Order order : pendingOrders) {
            try {
                AppUser user = appUserMapper.selectById(order.getUserId());
                if (user == null || StringUtils.isBlank(user.getOpenid())) {
                    continue;
                }
                if (resolveByQuery(order, user.getOpenid())) {
                    confirmed++;
                }
            } catch (Exception e) {
                // 单笔异常（金额不一致等）不阻断本批次，仅告警人工介入
                log.error("掉单补偿确认失败：order={}, orderNo={}", order.getId(), order.getOrderNo(), e);
            }
        }
        return confirmed;
    }

    /**
     * 查单驱动的支付确认（confirmPay / 掉单补偿共用）
     *
     * @return true 表示微信侧已支付且本单已确认（或此前并发路径已确认）
     */
    private boolean resolveByQuery(Order order, String openid) {
        Dict resp = payClient.queryOrder(openid, order.getOrderNo());
        if (resp == null || Convert.toInt(resp.get("errcode"), -1) != 0) {
            // 网络/系统错误：按未支付处理，客户端可重试，补偿任务会再次扫描
            return false;
        }
        // 嵌套对象经 Jackson 反序列化为 LinkedHashMap（非 Dict），统一按 Map 读取
        Map<String, Object> wxOrder = nested(resp, "order");
        if (wxOrder == null) {
            return false;
        }
        int wxStatus = Convert.toInt(wxOrder.get("status"), 0);
        if (wxStatus == 2 || wxStatus == 3) { // 2 已支付 3 已发货
            Map<String, Object> wxpayInfo = nested(wxOrder, "wxpay_info");
            long paidFee = wxpayInfo == null ? -1L : Convert.toLong(wxpayInfo.get("paid_fee"), -1L);
            if (paidFee != order.getAmount()) {
                log.error("查单金额与订单不一致：order={}, orderNo={}, expected={}分, paid_fee={}分",
                    order.getId(), order.getOrderNo(), order.getAmount(), paidFee);
                throw new ServiceException("支付金额与订单不一致，已记录待人工核查");
            }
            String transactionId = wxpayInfo == null ? null : str(wxpayInfo, "transaction_id");
            if (StringUtils.isBlank(transactionId)) {
                transactionId = str(wxOrder, "wx_order_id");
            }
            appOrderService.markPaid(order, transactionId, JsonUtils.toJsonString(resp));
            // 查单路径补发货通知（推送丢失场景下把微信侧单子置为已发货，best-effort）
            try {
                payClient.notifyProvideGoods(order.getOrderNo());
            } catch (Exception e) {
                log.warn("发货通知调用失败（不影响本单确认）：orderNo={}", order.getOrderNo(), e);
            }
            return true;
        }
        if (wxStatus == 6) { // 微信侧已关闭：本地同步关单（条件更新幂等）
            orderMapper.update(null, Wrappers.lambdaUpdate(Order.class)
                .set(Order::getStatus, OrderStatus.CLOSED.getCode())
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.PENDING.getCode()));
        }
        return false;
    }

    /**
     * 解析发货推送原文：XML（默认）或 JSON，统一转 Map
     */
    private Map<String, Object> parsePushBody(String rawBody) {
        String body = rawBody == null ? "" : rawBody.trim();
        if (body.startsWith("<")) {
            return xmlToMap(body);
        }
        Dict dict = JsonUtils.parseMap(body);
        if (dict == null) {
            throw new IllegalArgumentException("推送报文解析失败：" + body);
        }
        return dict;
    }

    /**
     * XML → 嵌套 Map（仅支持微信推送的扁平两层结构：叶子节点取文本，含子节点递归）
     */
    private Map<String, Object> xmlToMap(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // XXE 加固：禁 DOCTYPE/外部实体，推送报文不可信
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            return elementToMap(doc.getDocumentElement());
        } catch (Exception e) {
            throw new IllegalArgumentException("推送 XML 解析失败", e);
        }
    }

    private Map<String, Object> elementToMap(Element element) {
        Map<String, Object> map = new LinkedHashMap<>();
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            Element child = (Element) node;
            if (isLeaf(child)) {
                map.put(child.getNodeName(), child.getTextContent());
            } else {
                map.put(child.getNodeName(), elementToMap(child));
            }
        }
        return map;
    }

    /**
     * 是否叶子节点（子节点全部为文本/CDATA）
     */
    private boolean isLeaf(Element element) {
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            short type = children.item(i).getNodeType();
            if (type != Node.TEXT_NODE && type != Node.CDATA_SECTION_NODE) {
                return false;
            }
        }
        return true;
    }

    private String str(Map<String, Object> map, String key) {
        Object value = map == null ? null : map.get(key);
        return value == null ? null : value.toString();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> nested(Map<String, Object> map, String key) {
        Object value = map == null ? null : map.get(key);
        return value instanceof Map ? (Map<String, Object>) value : null;
    }

    /**
     * 订单归属校验（不区分"不存在/无权查看"，避免越权探测订单）
     */
    private void checkOwner(Order order, Long userId) {
        if (order == null || !order.getUserId().equals(userId)) {
            throw new ServiceException("订单不存在");
        }
    }
}

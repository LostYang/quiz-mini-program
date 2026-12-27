package org.dromara.quiz.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.http.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.quiz.config.PayProperties;
import org.dromara.quiz.config.WechatProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 微信小程序虚拟支付服务器 API 客户端（工具组件）
 * <p>
 * 封装 access_token 获取（Redis 缓存）与 /xpay/** 接口调用（paySig 支付签名）。
 * 签名规则（官方《虚拟支付：企业、个体户》2.5 签名详解）：
 * paySig = hex(hmac_sha256(appKey, uri + '&' + post_body))，post_body 必须与实际发送的报文完全一致。
 *
 * @author quiz
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class WechatVirtualPayClient {

    /**
     * access_token 获取接口
     */
    private static final String ACCESS_TOKEN_URL =
        "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid={}&secret={}";

    /**
     * 查询订单（现金单）：POST /xpay/query_order
     */
    public static final String QUERY_ORDER_URI = "/xpay/query_order";

    /**
     * 通知已发货完成：POST /xpay/notify_provide_goods
     */
    public static final String NOTIFY_PROVIDE_GOODS_URI = "/xpay/notify_provide_goods";

    /**
     * access_token Redis 缓存 key
     */
    private static final String ACCESS_TOKEN_KEY = "quiz:app:wechat:access_token";

    /**
     * 客户端拉起支付 API 的 uri（wx.requestVirtualPayment 的 paySig 固定用它签名）
     */
    private static final String REQUEST_VIRTUAL_PAYMENT_URI = "requestVirtualPayment";

    /**
     * access_token 缓存时长（官方有效期 7200s，提前 200s 失效）
     */
    private static final Duration ACCESS_TOKEN_TTL = Duration.ofSeconds(7000);

    private final WechatProperties wechatProperties;
    private final PayProperties payProperties;

    /**
     * 计算客户端拉起支付的支付签名 paySig
     *
     * @param signData 客户端 signData 字符串（与 wx.requestVirtualPayment 传入完全一致）
     */
    public String calcPaySig(String signData) {
        return hmacSha256(currentAppKey(), REQUEST_VIRTUAL_PAYMENT_URI + '&' + signData);
    }

    /**
     * 计算用户态签名 signature（密钥为当前学员 session_key）
     */
    public String calcUserSig(String signData, String sessionKey) {
        return hmacSha256(sessionKey, signData);
    }

    /**
     * 查询创建的订单（现金单）
     *
     * @param openid    学员 openid
     * @param outTradeNo 业务订单号（即 order.order_no）
     * @return 微信侧订单信息；查询失败/无此单返回 null（由调用方按未支付处理）
     */
    public Dict queryOrder(String openid, String outTradeNo) {
        // 用 LinkedHashMap 固定字段顺序，保证序列化后的字符串既是签名串也是请求体
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("openid", openid);
        body.put("env", payProperties.getEnv());
        body.put("order_id", outTradeNo);
        return postXpay(QUERY_ORDER_URI, body);
    }

    /**
     * 通知微信侧已发货（查单路径授权后调用，best-effort）
     *
     * @param orderId 业务订单号（与 wx_order_id 二选一）
     */
    public void notifyProvideGoods(String orderId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("order_id", orderId);
        body.put("env", payProperties.getEnv());
        postXpay(NOTIFY_PROVIDE_GOODS_URI, body);
    }

    /**
     * 调用 /xpay/** 服务器接口（附带 access_token + pay_sig）
     *
     * @return 响应 Dict（errcode 非 0 时记日志仍返回，由调用方按 errcode 分支处理）
     */
    private Dict postXpay(String uri, Map<String, Object> body) {
        String postBody = JsonUtils.toJsonString(body);
        String paySig = hmacSha256(currentAppKey(), uri + '&' + postBody);
        String accessToken = getAccessToken();
        String url = StrUtil.format("https://api.weixin.qq.com{}?access_token={}&pay_sig={}",
            uri, accessToken, paySig);
        String respBody;
        try {
            respBody = HttpUtil.post(url, postBody, 5000);
        } catch (Exception e) {
            log.error("虚拟支付接口请求失败：uri={}", uri, e);
            return null;
        }
        Dict resp = JsonUtils.parseMap(respBody);
        if (resp == null) {
            log.error("虚拟支付接口响应解析失败：uri={}, body={}", uri, respBody);
            return null;
        }
        Integer errcode = Convert.toInt(resp.get("errcode"), 0);
        if (errcode != 0) {
            log.warn("虚拟支付接口返回错误：uri={}, errcode={}, errmsg={}", uri, errcode, resp.getStr("errmsg"));
        }
        return resp;
    }

    /**
     * 获取 access_token（Redis 缓存，过期前 200s 失效）
     */
    private String getAccessToken() {
        String cached = RedisUtils.getCacheObject(ACCESS_TOKEN_KEY);
        if (StringUtils.isNotBlank(cached)) {
            return cached;
        }
        String url = StrUtil.format(ACCESS_TOKEN_URL,
            wechatProperties.getAppid(), wechatProperties.getSecret());
        String body;
        try {
            body = HttpUtil.get(url, 5000);
        } catch (Exception e) {
            log.error("access_token 请求失败", e);
            throw new IllegalStateException("微信 access_token 获取失败");
        }
        Dict resp = JsonUtils.parseMap(body);
        if (resp == null || Convert.toInt(resp.get("errcode"), 0) != 0) {
            log.error("access_token 获取失败：{}", body);
            throw new IllegalStateException("微信 access_token 获取失败");
        }
        String accessToken = resp.getStr("access_token");
        RedisUtils.setCacheObject(ACCESS_TOKEN_KEY, accessToken, ACCESS_TOKEN_TTL);
        return accessToken;
    }

    /**
     * 当前环境 AppKey（env=0 现网 / env=1 沙箱）
     */
    private String currentAppKey() {
        return payProperties.getEnv() == 1 ? payProperties.getSandboxAppKey() : payProperties.getAppKey();
    }

    /**
     * HMAC-SHA256 十六进制签名
     */
    private String hmacSha256(String key, String msg) {
        return new HMac(HmacAlgorithm.HmacSHA256, key.getBytes(StandardCharsets.UTF_8))
            .digestHex(msg.getBytes(StandardCharsets.UTF_8));
    }
}

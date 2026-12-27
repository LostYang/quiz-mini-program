package org.dromara.quiz.service;

import org.dromara.quiz.domain.vo.AppOrderVo;
import org.dromara.quiz.domain.vo.AppPayParamsVo;

/**
 * 微信虚拟支付 Service 接口（FR-I05~I08，§8.5/§9.1）
 * <p>
 * 支付结果确认三条路径共用同一套幂等处理（IAppOrderService.markPaid）：
 * 1. 发货推送 xpay_goods_deliver_notify → /api/pay/notify（微信服务器回调，主路径）；
 * 2. 主动查单 /xpay/query_order → POST /api/order/{id}/pay/confirm（客户端支付回调后确认，补偿路径）；
 * 3. 掉单补偿定时任务 → reconcilePendingOrders()（推送与确认均丢失时兜底）。
 */
public interface IVirtualPaymentService {

    /**
     * 构建拉起支付参数（POST /api/order/{id}/pay/params）：
     * 服务端按官方规则拼装 signData 并计算 paySig / signature，
     * 客户端原样传给 wx.requestVirtualPayment（mode=short_series_goods 道具直购）
     *
     * @throws org.dromara.common.core.exception.ServiceException 订单不存在/已支付/已关闭、
     *                                                            虚拟支付未配置、登录态缺失时抛出
     */
    AppPayParamsVo buildPayParams(Long userId, Long orderId);

    /**
     * 支付结果主动确认（POST /api/order/{id}/pay/params 支付回调后调用）：
     * 查单 /xpay/query_order，微信侧已支付则校验金额后置 PAID 并授权（幂等），
     * 已发货通知 notify_provide_goods best-effort 补偿；未支付返回订单当前状态
     */
    AppOrderVo confirmPay(Long userId, Long orderId);

    /**
     * 处理发货推送 xpay_goods_deliver_notify（POST /api/pay/notify，微信服务器调用）
     *
     * @param rawBody 推送原文（XML 或 JSON 格式）
     * @return true 已处理或幂等跳过（响应微信 success 停止重推）；
     * false 处理异常（响应 fail 触发微信重推，最多 15 次）
     */
    boolean handleDeliverNotify(String rawBody);

    /**
     * 掉单补偿：扫描近窗口内仍 PENDING 的 WXPAY 订单，逐单查单确认
     * （推送丢失且学员未回来确认时，服务端主动发现已支付订单并授权）
     *
     * @return 本次扫描中被确认支付的订单数
     */
    int reconcilePendingOrders();
}

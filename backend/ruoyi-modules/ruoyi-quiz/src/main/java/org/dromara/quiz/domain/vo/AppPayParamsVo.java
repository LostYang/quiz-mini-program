package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序虚拟支付参数视图（POST /api/order/{id}/pay/params）
 * <p>
 * 客户端拿到后原样传给 wx.requestVirtualPayment（signData 保持服务端拼装字符串，
 * 保证与 paySig / signature 签名串完全一致）。
 */
@Data
public class AppPayParamsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否联调模式：true 时客户端改走 POST /{id}/pay mock 支付，不调 wx.requestVirtualPayment
     */
    private boolean mock;

    /**
     * 订单 id（回传便于客户端串联确认接口）
     */
    private Long orderId;

    /**
     * 业务订单号（即 signData.outTradeNo）
     */
    private String orderNo;

    /**
     * 支付类型：short_series_goods 道具直购
     */
    private String mode;

    /**
     * 支付参数（JSON 字符串，原样传给 wx.requestVirtualPayment 的 signData）
     */
    private String signData;

    /**
     * 支付签名：hmac_sha256(appKey, "requestVirtualPayment" + "&" + signData)
     */
    private String paySig;

    /**
     * 用户态签名：hmac_sha256(sessionKey, signData)
     */
    private String signature;
}

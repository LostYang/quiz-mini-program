package org.dromara.quiz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 课程购买支付配置
 * <p>
 * 对应 application.yml 中 quiz.pay 配置段。
 */
@Data
@Component
@ConfigurationProperties(prefix = "quiz.pay")
public class PayProperties {

    /**
     * 联调模式：true 时 POST /api/order/{id}/pay 为 mock 支付，
     * 直接置订单 PAID 并发放授权，不调用微信虚拟支付；
     * 生产环境必须置为 false（届时走 wx.requestVirtualPayment + 服务端验签查单）
     */
    private boolean mockEnabled = false;

    /**
     * 待支付订单超时关单阈值（分钟），下单/查询订单时惰性关闭超时 PENDING 订单
     */
    private int pendingTimeoutMinutes = 30;
}

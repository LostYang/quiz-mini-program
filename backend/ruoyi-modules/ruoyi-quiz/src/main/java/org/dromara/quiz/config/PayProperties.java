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

    /**
     * 虚拟支付 offerId：小程序管理后台「虚拟支付-基础配置」中的 offerid
     */
    private String offerId;

    /**
     * 现网 AppKey（env=0 时签名使用），MP「虚拟支付-基础配置」获取
     */
    private String appKey;

    /**
     * 沙箱 AppKey（env=1 时签名使用）
     */
    private String sandboxAppKey;

    /**
     * 支付环境：0 现网 / 1 沙箱（与客户端 signData.env 保持一致，AppKey 随环境选择）
     */
    private int env = 0;

    /**
     * 消息推送 Token：MP「开发-开发设置-消息推送」配置的 Token，
     * 用于 /api/pay/notify 的 GET echostr 服务器校验；留空则跳过校验
     */
    private String notifyToken;

    /**
     * 掉单补偿：是否开启 PENDING 订单定时查单（支付成功但推送/确认均丢失时兜底）
     */
    private boolean reconcileEnabled = true;

    /**
     * 掉单补偿扫描频率（cron），默认每分钟
     */
    private String reconcileCron = "0 * * * * ?";
}

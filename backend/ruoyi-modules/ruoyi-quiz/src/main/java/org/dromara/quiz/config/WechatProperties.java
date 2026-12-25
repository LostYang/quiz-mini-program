package org.dromara.quiz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 微信小程序配置（登录 code2session）
 * <p>
 * 对应 application.yml 中 quiz.wechat 配置段。
 */
@Data
@Component
@ConfigurationProperties(prefix = "quiz.wechat")
public class WechatProperties {

    /**
     * 小程序 appId（生产环境必填）
     */
    private String appid;

    /**
     * 小程序 appSecret（生产环境必填）
     */
    private String secret;

    /**
     * 联调模式：true 时不调用微信接口，openid 固定为 mock-openid-dev，
     * 便于未配置真实小程序时打通登录/浏览/兑换闭环；生产环境必须置为 false
     */
    private boolean mockEnabled = true;
}

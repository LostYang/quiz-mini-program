package org.dromara.quiz.controller.app;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.quiz.config.PayProperties;
import org.dromara.quiz.service.IVirtualPaymentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

/**
 * 虚拟支付发货推送回调（需求 §6.11 / §8.5）
 * <p>
 * 微信支付成功后推送 xpay_goods_deliver_notify 到本地址（MP「开发-消息推送」配置 URL，
 * 支持明文 XML / JSON 两种报文格式）。本端点由微信服务器调用，不走学员登录态；
 * 业务侧通过「订单号 + 归属 openid + 实付金额」三重校验防伪造，处理幂等。
 * <p>
 * 响应约定：处理成功返回 success；处理异常返回 fail 触发微信重推（最多 15 次，
 * 间隔 15s/15s/30s/3m/10m/20m/30m/30m/30m/60m/3h/3h/3h/6h/6h）。
 *
 * @author quiz
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/pay")
public class AppPayNotifyController {

    private final IVirtualPaymentService virtualPaymentService;
    private final PayProperties payProperties;

    /**
     * 消息推送 URL 有效性校验（在 MP 配置推送地址时，微信先发 GET 验证服务器归属）：
     * signature = sha1(sort(token, timestamp, nonce) 拼接)；校验通过回显 echostr
     */
    @GetMapping("/notify")
    public String verify(@RequestParam(value = "signature", required = false) String signature,
                         @RequestParam(value = "timestamp", required = false) String timestamp,
                         @RequestParam(value = "nonce", required = false) String nonce,
                         @RequestParam(value = "echostr", required = false) String echostr) {
        String token = payProperties.getNotifyToken();
        if (StrUtil.isNotBlank(token) && StrUtil.isAllNotBlank(signature, timestamp, nonce, echostr)) {
            String[] parts = {token, timestamp, nonce};
            Arrays.sort(parts);
            String expected = DigestUtil.sha1Hex(String.join("", parts));
            if (!expected.equals(signature)) {
                log.warn("推送 URL 校验签名不一致：expected={}, actual={}", expected, signature);
                return "";
            }
        }
        return StrUtil.nullToEmpty(echostr);
    }

    /**
     * 发货推送 xpay_goods_deliver_notify（XML/JSON 均支持）：
     * 校验归属与金额后置 PAID + 同一事务发放课程授权（幂等，重推安全）
     */
    @PostMapping("/notify")
    public String notify(@RequestBody String rawBody) {
        boolean ok;
        try {
            ok = virtualPaymentService.handleDeliverNotify(rawBody);
        } catch (Exception e) {
            log.error("发货推送处理异常", e);
            ok = false;
        }
        return ok ? "success" : "fail";
    }
}

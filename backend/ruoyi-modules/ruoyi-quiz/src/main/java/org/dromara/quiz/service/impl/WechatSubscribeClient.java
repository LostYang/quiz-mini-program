package org.dromara.quiz.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.quiz.config.WechatProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 微信小程序订阅消息客户端（工具组件）
 * <p>
 * 封装 access_token 获取（与虚拟支付共用同一 Redis 缓存）与
 * /cgi-bin/message/subscribe/send 下发（微信一次性订阅模板）。
 * errcode 43101 = 用户未订阅该模板或订阅额度不足（由调用方分支处理）。
 *
 * @author quiz
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class WechatSubscribeClient {

    /**
     * 订阅消息下发接口
     */
    private static final String SEND_URL =
        "https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token={}";

    /**
     * access_token 获取接口
     */
    private static final String ACCESS_TOKEN_URL =
        "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid={}&secret={}";

    /**
     * access_token Redis 缓存 key（与 WechatVirtualPayClient 共用，避免重复获取）
     */
    private static final String ACCESS_TOKEN_KEY = "quiz:app:wechat:access_token";

    /**
     * access_token 缓存时长（官方有效期 7200s，提前 200s 失效）
     */
    private static final Duration ACCESS_TOKEN_TTL = Duration.ofSeconds(7000);

    private final WechatProperties wechatProperties;

    /**
     * 是否联调模式（true 时不调用微信，下发仅记 SKIP 日志）
     */
    public boolean isMockEnabled() {
        return wechatProperties.isMockEnabled();
    }

    /**
     * 发送订阅消息（一次性订阅模板）
     *
     * @param openid     接收者 openid
     * @param templateId 模板 id
     * @param page       点击跳转的小程序页面（如 pages/index/index）
     * @param data       模板字段（key=字段名如 thing1，value=内容）
     * @return 响应 Dict（errcode 非 0 时记日志仍返回，由调用方分支处理）；请求异常返回 null
     */
    public Dict send(String openid, String templateId, String page, Map<String, String> data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("touser", openid);
        body.put("template_id", templateId);
        body.put("page", page);
        Map<String, Object> dataObj = new LinkedHashMap<>();
        data.forEach((k, v) -> dataObj.put(k, Dict.of("value", v)));
        body.put("data", dataObj);

        String accessToken = getAccessToken();
        String url = StrUtil.format(SEND_URL, accessToken);
        String respBody;
        try {
            respBody = HttpUtil.post(url, JsonUtils.toJsonString(body), 5000);
        } catch (Exception e) {
            log.error("订阅消息请求失败：openid={}", openid, e);
            return null;
        }
        Dict resp = JsonUtils.parseMap(respBody);
        if (resp == null) {
            log.error("订阅消息响应解析失败：openid={}, body={}", openid, respBody);
            return null;
        }
        Integer errcode = Convert.toInt(resp.get("errcode"), 0);
        if (errcode != 0) {
            log.warn("订阅消息下发返回错误：openid={}, errcode={}, errmsg={}", openid, errcode, resp.getStr("errmsg"));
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
}

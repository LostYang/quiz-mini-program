package org.dromara.quiz.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.quiz.config.WechatProperties;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.bo.AppLoginBo;
import org.dromara.quiz.domain.vo.AppLoginVo;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.service.IAppAuthService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.stereotype.Service;

/**
 * 小程序学员登录Service实现
 * <p>
 * 学员会话为独立于管理端 Sa-Token 的轻量体系：登录颁发随机 token，
 * Redis 存储 token -> 学员 id（30 天滑动过期），由 AppUserContext 在请求侧解析。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppAuthServiceImpl implements IAppAuthService {

    /**
     * 微信 code2session 接口
     */
    private static final String JSCODE2SESSION_URL =
        "https://api.weixin.qq.com/sns/jscode2session?appid={}&secret={}&js_code={}&grant_type=authorization_code";

    /**
     * 联调模式固定 openid（mock-enabled=true 时使用，未配置真实小程序时打通闭环）
     */
    private static final String MOCK_OPENID = "mock-openid-dev";

    private final AppUserMapper appUserMapper;
    private final WechatProperties wechatProperties;

    @Override
    public AppLoginVo login(AppLoginBo bo) {
        LoginSession session = exchangeSession(bo.getCode());
        String openid = session.openid;
        AppUser user = appUserMapper.selectOne(
            Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getOpenid, openid));
        boolean isNew = false;
        if (user == null) {
            // 首次登录自动注册（昵称/头像由学员后续填写资料补充）
            user = new AppUser();
            user.setOpenid(openid);
            user.setSessionKey(session.sessionKey);
            user.setStatus("NORMAL");
            appUserMapper.insert(user);
            isNew = true;
        } else if (!"NORMAL".equals(user.getStatus())) {
            throw new ServiceException("账号已被禁用，如有疑问请联系客服");
        } else if (!StrUtil.equals(user.getSessionKey(), session.sessionKey)) {
            // session_key 每次登录可能变化，刷新保存（虚拟支付用户态签名依赖）
            user.setSessionKey(session.sessionKey);
            appUserMapper.updateById(user);
        }
        String token = IdUtil.fastSimpleUUID();
        RedisUtils.setCacheObject(AppUserContext.TOKEN_KEY_PREFIX + token, user.getId(), AppUserContext.TOKEN_TTL);

        AppLoginVo vo = new AppLoginVo();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setIsNew(isNew);
        return vo;
    }

    @Override
    public void logout() {
        String token = AppUserContext.resolveTokenValue();
        if (StrUtil.isNotBlank(token)) {
            RedisUtils.deleteObject(AppUserContext.TOKEN_KEY_PREFIX + token);
        }
    }

    /**
     * 用 wx.login code 换取 openid + session_key
     * <p>
     * 联调模式（mock-enabled=true 或未配置 appid/secret）返回固定 openid 与空 session_key，
     * 不访问微信服务器，方便后端/小程序端在无真实资质时走通登录闭环。
     * <p>
     * session_key 用于虚拟支付用户态签名（hmac_sha256(session_key, signData)），
     * 过期后客户端需重新 wx.login 换新（支付错误码 -15007）。
     */
    private LoginSession exchangeSession(String code) {
        if (wechatProperties.isMockEnabled()
            || StrUtil.isBlank(wechatProperties.getAppid())
            || StrUtil.isBlank(wechatProperties.getSecret())) {
            log.info("微信登录联调模式：使用固定 openid（{}）", MOCK_OPENID);
            return new LoginSession(MOCK_OPENID, null);
        }
        String url = StrUtil.format(JSCODE2SESSION_URL,
            wechatProperties.getAppid(), wechatProperties.getSecret(), code);
        String body;
        try {
            body = HttpUtil.get(url, 5000);
        } catch (Exception e) {
            log.error("微信 code2session 请求失败", e);
            throw new ServiceException("微信登录失败，请稍后重试");
        }
        Dict resp;
        try {
            resp = JsonUtils.parseMap(body);
        } catch (Exception e) {
            log.error("微信 code2session 响应解析失败：{}", body);
            throw new ServiceException("微信登录失败，请稍后重试");
        }
        if (resp == null) {
            throw new ServiceException("微信登录失败，请稍后重试");
        }
        Integer errcode = Convert.toInt(resp.get("errcode"), 0);
        if (errcode != 0) {
            log.warn("微信 code2session 返回错误：{} {}", errcode, resp.getStr("errmsg"));
            throw new ServiceException("微信登录失败：" + resp.getStr("errmsg"));
        }
        String openid = resp.getStr("openid");
        if (StrUtil.isBlank(openid)) {
            throw new ServiceException("微信登录失败：openid 为空");
        }
        return new LoginSession(openid, resp.getStr("session_key"));
    }

    /**
     * code2session 结果（openid + session_key）
     */
    private record LoginSession(String openid, String sessionKey) {
    }
}

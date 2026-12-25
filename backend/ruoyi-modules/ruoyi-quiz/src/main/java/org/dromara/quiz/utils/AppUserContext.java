package org.dromara.quiz.utils;

import cn.hutool.core.util.StrUtil;
import org.dromara.common.core.constant.HttpStatus;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.redis.utils.RedisUtils;

import java.time.Duration;

/**
 * 小程序学员会话上下文
 * <p>
 * 学员登录由 POST /api/auth/login 颁发随机 token（Redis 存储 token -> 学员 id），
 * 请求携带头 Authorization: Bearer {token}。/api/** 不在管理端 Sa-Token 拦截范围内，
 * 学员鉴权由本工具在 App 端 Controller 中显式调用完成（未登录抛 401 语义业务异常）。
 */
public class AppUserContext {

    /**
     * 学员 token 请求头
     */
    public static final String TOKEN_HEADER = "Authorization";

    /**
     * token 前缀（与管理端 Sa-Token 头风格一致，携带时可省略）
     */
    public static final String BEARER_PREFIX = "Bearer ";

    /**
     * Redis 学员会话 key 前缀：quiz:app:token:{token} -> 学员 id
     */
    public static final String TOKEN_KEY_PREFIX = "quiz:app:token:";

    /**
     * 会话有效期（每次请求命中会话后滑动续期）
     */
    public static final Duration TOKEN_TTL = Duration.ofDays(30);

    /**
     * 获取当前学员 id（未登录/会话过期抛 401 业务异常）
     */
    public static Long getUserId() {
        Long userId = resolveUserId();
        if (userId == null) {
            throw new ServiceException("请先登录", HttpStatus.UNAUTHORIZED);
        }
        return userId;
    }

    /**
     * 获取当前学员 id（未登录返回 null，用于可选登录场景）
     */
    public static Long getUserIdOrNull() {
        return resolveUserId();
    }

    /**
     * 读取请求头中的学员 token（兼容 Bearer 前缀）
     */
    public static String resolveTokenValue() {
        String value = ServletUtils.getRequest().getHeader(TOKEN_HEADER);
        if (StrUtil.isBlank(value)) {
            return null;
        }
        String token = StrUtil.trim(value);
        if (token.startsWith(BEARER_PREFIX)) {
            token = token.substring(BEARER_PREFIX.length()).trim();
        }
        return StrUtil.isBlank(token) ? null : token;
    }

    /**
     * 解析当前请求 token 并查询学员会话（命中则滑动续期）
     */
    private static Long resolveUserId() {
        String token = resolveTokenValue();
        if (token == null) {
            return null;
        }
        Long userId = RedisUtils.getCacheObject(TOKEN_KEY_PREFIX + token);
        if (userId == null) {
            return null;
        }
        RedisUtils.setCacheObject(TOKEN_KEY_PREFIX + token, userId, TOKEN_TTL);
        return userId;
    }
}

package org.dromara.quiz.utils;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;

/**
 * 小程序学员上下文
 * <p>
 * 第一切片占位实现：从请求头 X-User-Id 直读学员 id，便于后端闭环联调；
 * 后续接入微信 code2session 登录后，替换为学员会话（Sa-Token 学员端体系）解析，接口签名不变。
 */
public class AppUserContext {

    public static final String HEADER = "X-User-Id";

    /**
     * 获取当前学员 id（未携带视为未登录）
     */
    public static Long getUserId() {
        String value = ServletUtils.getRequest().getHeader(HEADER);
        if (value == null || value.isBlank()) {
            throw new ServiceException("请先登录");
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new ServiceException("登录态无效");
        }
    }

    /**
     * 获取当前学员 id（未登录返回 null，用于可选登录场景）
     */
    public static Long getUserIdOrNull() {
        String value = ServletUtils.getRequest().getHeader(HEADER);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

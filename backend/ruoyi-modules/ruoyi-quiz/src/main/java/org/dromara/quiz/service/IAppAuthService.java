package org.dromara.quiz.service;

import org.dromara.quiz.domain.bo.AppLoginBo;
import org.dromara.quiz.domain.vo.AppLoginVo;

/**
 * 小程序学员登录Service接口（微信 code 换会话 token）
 */
public interface IAppAuthService {

    /**
     * 微信登录：code2session 换 openid -> 注册/查找学员 -> 颁发会话 token（Redis）
     */
    AppLoginVo login(AppLoginBo bo);

    /**
     * 退出登录：销毁当前请求 token 对应的学员会话
     */
    void logout();
}

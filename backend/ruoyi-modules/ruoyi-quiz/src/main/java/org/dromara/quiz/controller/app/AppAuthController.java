package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.AppLoginBo;
import org.dromara.quiz.domain.bo.AppPasswordLoginBo;
import org.dromara.quiz.domain.bo.AppRegisterBo;
import org.dromara.quiz.domain.vo.AppLoginVo;
import org.dromara.quiz.service.IAppAuthService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-微信登录
 * <p>
 * 防刷策略：接口幂等（重复提交拦截）+ IP 限流（60 秒 20 次）。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/auth")
public class AppAuthController extends BaseController {

    private final IAppAuthService appAuthService;

    /**
     * 微信登录（wx.login code 换取学员会话 token，首次登录自动注册）
     */
    @RepeatSubmit
    @RateLimiter(key = "api:auth:login", count = 20, time = 60, limitType = LimitType.IP)
    @PostMapping("/login")
    public R<AppLoginVo> login(@Validated @RequestBody AppLoginBo bo) {
        return R.ok(appAuthService.login(bo));
    }

    /**
     * 账密注册（FR-A11）：用户名/密码/姓名/身份证/手机号五项必填，注册成功即登录
     */
    @RepeatSubmit
    @RateLimiter(key = "api:auth:register", count = 5, time = 60, limitType = LimitType.IP)
    @PostMapping("/register")
    public R<AppLoginVo> register(@Validated @RequestBody AppRegisterBo bo) {
        return R.ok(appAuthService.register(bo));
    }

    /**
     * 账密登录（FR-A12）：用户名+密码；连续失败 5 次锁定 15 分钟
     */
    @RateLimiter(key = "api:auth:pwd-login", count = 20, time = 60, limitType = LimitType.IP)
    @PostMapping("/login-password")
    public R<AppLoginVo> passwordLogin(@Validated @RequestBody AppPasswordLoginBo bo) {
        return R.ok(appAuthService.passwordLogin(bo));
    }

    /**
     * 退出登录（销毁当前会话）
     */
    @PostMapping("/logout")
    public R<Void> logout() {
        appAuthService.logout();
        return R.ok();
    }
}

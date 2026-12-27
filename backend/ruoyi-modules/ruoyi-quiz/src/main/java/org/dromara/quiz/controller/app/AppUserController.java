package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.vo.CourseVo;
import org.dromara.quiz.service.IAppAuthService;
import org.dromara.quiz.service.IAppCourseService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-我的（学员已购/已兑换课程）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/user")
public class AppUserController extends BaseController {

    private final IAppCourseService appCourseService;
    private final IAppAuthService appAuthService;

    /**
     * 我的课程（已授权 ACTIVE）
     */
    @GetMapping("/courses")
    public R<PageResult<CourseVo>> myCourses(PageQuery pageQuery) {
        return R.ok(appCourseService.myCourses(AppUserContext.getUserId(), pageQuery));
    }

    /**
     * 账号注销（FR-A06/J12）：删除范围与保留期限由设置页注销说明展示；
     * 防重复提交 + IP 限流防刷
     */
    @RepeatSubmit
    @RateLimiter(key = "api:user:deletion", count = 5, time = 60, limitType = LimitType.IP)
    @PostMapping("/deletion")
    public R<Void> deletion() {
        appAuthService.deletionAccount(AppUserContext.getUserId());
        return R.ok();
    }
}

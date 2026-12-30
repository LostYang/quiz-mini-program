package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.AppIdCardBindBo;
import org.dromara.quiz.domain.bo.AppPhoneBindBo;
import org.dromara.quiz.domain.bo.AppProfileUpdateBo;
import org.dromara.quiz.domain.vo.AppProfileVo;
import org.dromara.quiz.domain.vo.CourseVo;
import org.dromara.quiz.service.IAppAuthService;
import org.dromara.quiz.service.IAppCourseService;
import org.dromara.quiz.service.IAppUserService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 小程序端-我的（学员已购/已兑换课程、资料与手机号）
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
    private final IAppUserService appUserService;

    /**
     * 我的课程（已授权 ACTIVE）
     */
    @GetMapping("/courses")
    public R<PageResult<CourseVo>> myCourses(PageQuery pageQuery) {
        return R.ok(appCourseService.myCourses(AppUserContext.getUserId(), pageQuery));
    }

    /**
     * 查询我的资料（FR-J01）
     */
    @GetMapping("/profile")
    public R<AppProfileVo> profile() {
        return R.ok(appUserService.profile(AppUserContext.getUserId()));
    }

    /**
     * 编辑资料（FR-J01）：昵称必填、头像可空（空则保持不变）
     */
    @RepeatSubmit
    @PutMapping("/profile")
    public R<AppProfileVo> updateProfile(@Validated @RequestBody AppProfileUpdateBo bo) {
        return R.ok(appUserService.updateProfile(AppUserContext.getUserId(), bo));
    }

    /**
     * 上传头像（FR-J01）：返回公开访问 URL，保存资料时随 profile 提交；
     * IP 限流防图片接口滥用
     */
    @RateLimiter(key = "api:user:avatar", count = 10, time = 60, limitType = LimitType.IP)
    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<String> uploadAvatar(@RequestPart("file") MultipartFile file) {
        return R.ok(appUserService.uploadAvatar(AppUserContext.getUserId(), file));
    }

    /**
     * 绑定手机号（FR-A02，可跳过）：微信手机号授权 code 换真实号码落库
     */
    @RepeatSubmit
    @RateLimiter(key = "api:user:phone", count = 5, time = 60, limitType = LimitType.IP)
    @PostMapping("/phone")
    public R<String> bindPhone(@Validated @RequestBody AppPhoneBindBo bo) {
        return R.ok(appUserService.bindPhone(AppUserContext.getUserId(), bo));
    }

    /**
     * 绑定身份证号（FR-A10）：18 位含校验位校验，已绑定可覆盖修正；
     * 防重复提交 + IP 限流防刷
     */
    @RepeatSubmit
    @RateLimiter(key = "api:user:idcard", count = 5, time = 60, limitType = LimitType.IP)
    @PostMapping("/idcard")
    public R<String> bindIdCard(@Validated @RequestBody AppIdCardBindBo bo) {
        return R.ok(appUserService.bindIdCard(AppUserContext.getUserId(), bo));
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

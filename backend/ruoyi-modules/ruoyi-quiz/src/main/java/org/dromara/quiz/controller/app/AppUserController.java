package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.vo.CourseVo;
import org.dromara.quiz.service.IAppCourseService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-我的（学员已购/已兑换课程）
 *
 * @author quiz
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/user")
public class AppUserController extends BaseController {

    private final IAppCourseService appCourseService;

    /**
     * 我的课程（已授权 ACTIVE）
     */
    @GetMapping("/courses")
    public R<PageResult<CourseVo>> myCourses(PageQuery pageQuery) {
        return R.ok(appCourseService.myCourses(AppUserContext.getUserId(), pageQuery));
    }
}

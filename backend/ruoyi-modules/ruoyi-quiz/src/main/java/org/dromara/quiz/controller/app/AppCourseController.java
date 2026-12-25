package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.vo.CourseChapterVo;
import org.dromara.quiz.domain.vo.CourseVo;
import org.dromara.quiz.domain.vo.WorkTypeVo;
import org.dromara.quiz.service.IAppCourseService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端-课程目录
 *
 * @author quiz
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/course")
public class AppCourseController extends BaseController {

    private final IAppCourseService appCourseService;

    /**
     * 工种目录（含培训项目名）
     */
    @GetMapping("/work-types")
    public R<List<WorkTypeVo>> workTypes() {
        return R.ok(appCourseService.workTypes());
    }

    /**
     * 上架课程分页（可选登录：填充 authorized）
     *
     * @param workTypeId 工种 id（可选）
     * @param keyword    课程名关键词（可选）
     */
    @GetMapping("/list")
    public R<PageResult<CourseVo>> list(@RequestParam(required = false) Long workTypeId,
                                        @RequestParam(required = false) String keyword,
                                        PageQuery pageQuery) {
        return R.ok(appCourseService.coursePage(workTypeId, keyword, AppUserContext.getUserIdOrNull(), pageQuery));
    }

    /**
     * 课程详情（含授权状态与试看配置）
     */
    @GetMapping("/{id}")
    public R<CourseVo> detail(@PathVariable Long id) {
        return R.ok(appCourseService.courseDetail(id, AppUserContext.getUserIdOrNull()));
    }

    /**
     * 课程章节目录（未获授权仅试看课时下发播放地址）
     */
    @GetMapping("/{id}/chapters")
    public R<List<CourseChapterVo>> chapters(@PathVariable Long id) {
        return R.ok(appCourseService.chapters(id, AppUserContext.getUserIdOrNull()));
    }
}

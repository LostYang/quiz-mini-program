package org.dromara.quiz.controller.app;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.AppPracticeAnswerBo;
import org.dromara.quiz.domain.bo.AppPracticeStartBo;
import org.dromara.quiz.domain.vo.AppChapterVo;
import org.dromara.quiz.domain.vo.AppPracticeAnswerVo;
import org.dromara.quiz.domain.vo.AppPracticeFinishedVo;
import org.dromara.quiz.domain.vo.AppPracticeSessionVo;
import org.dromara.quiz.service.IAppPracticeService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端-题库练习（做题闭环）
 * <p>
 * 开始/恢复会话、逐题作答即时判分、结束练习汇总。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/practice")
public class AppPracticeController extends BaseController {

    private final IAppPracticeService appPracticeService;

    /**
     * 课程题库章节列表（章节练习导航）
     */
    @GetMapping("/chapters")
    public R<List<AppChapterVo>> chapters(@RequestParam Long courseId) {
        return R.ok(appPracticeService.chapters(courseId));
    }

    /**
     * 开始练习（顺序/随机/章节/错题重练/收藏）
     */
    @PostMapping("/start")
    public R<AppPracticeSessionVo> start(@Valid @RequestBody AppPracticeStartBo bo) {
        return R.ok(appPracticeService.start(AppUserContext.getUserId(), bo));
    }

    /**
     * 会话详情（题目 + 已答回显，断点续答）
     */
    @GetMapping("/{sessionId}")
    public R<AppPracticeSessionVo> detail(@PathVariable Long sessionId) {
        return R.ok(appPracticeService.detail(AppUserContext.getUserId(), sessionId));
    }

    /**
     * 最近进行中的会话（继续上次）
     */
    @GetMapping("/last")
    public R<AppPracticeSessionVo> last(Long courseId) {
        return R.ok(appPracticeService.last(AppUserContext.getUserId(), courseId));
    }

    /**
     * 作答一题（即时判分）
     */
    @PostMapping("/{sessionId}/answer")
    public R<AppPracticeAnswerVo> answer(@PathVariable Long sessionId, @Valid @RequestBody AppPracticeAnswerBo bo) {
        return R.ok(appPracticeService.answer(AppUserContext.getUserId(), sessionId, bo));
    }

    /**
     * 结束练习（汇总）
     */
    @PostMapping("/{sessionId}/finish")
    public R<AppPracticeFinishedVo> finish(@PathVariable Long sessionId) {
        return R.ok(appPracticeService.finish(AppUserContext.getUserId(), sessionId));
    }
}

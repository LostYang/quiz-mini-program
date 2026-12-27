package org.dromara.quiz.controller.app;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.AppFeedbackSubmitBo;
import org.dromara.quiz.domain.vo.QuestionFeedbackVo;
import org.dromara.quiz.service.IQuestionFeedbackService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端-题目纠错（FR-C11/FR-F12/FR-AQ10）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/feedback")
public class AppFeedbackController extends BaseController {

    private final IQuestionFeedbackService feedbackService;

    /**
     * 提交纠错（题目底部入口）
     */
    @RateLimiter(key = "api:feedback:submit", count = 10, time = 60, limitType = LimitType.IP)
    @RepeatSubmit
    @PostMapping
    public R<Void> submit(@Valid @RequestBody AppFeedbackSubmitBo bo) {
        feedbackService.submit(AppUserContext.getUserId(), bo);
        return R.ok("已提交，感谢反馈，我们会尽快核实处理");
    }

    /**
     * 我的纠错列表（含处理状态与回复）
     */
    @GetMapping("/mine")
    public R<List<QuestionFeedbackVo>> mine(PageQuery pageQuery) {
        return R.ok(feedbackService.mine(AppUserContext.getUserId(), pageQuery).getRows().stream().toList());
    }
}

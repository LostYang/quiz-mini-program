package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.QuestionFeedbackBo;
import org.dromara.quiz.domain.bo.QuestionFeedbackHandleBo;
import org.dromara.quiz.domain.vo.QuestionFeedbackVo;
import org.dromara.quiz.service.IQuestionFeedbackService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 纠错工单管理（管理端，FR-AQ10）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/feedback")
public class QuestionFeedbackController extends BaseController {

    private final IQuestionFeedbackService feedbackService;

    /**
     * 纠错工单分页查询
     */
    @SaCheckPermission("quiz:feedback:list")
    @GetMapping("/list")
    public R<PageResult<QuestionFeedbackVo>> list(QuestionFeedbackBo bo, PageQuery pageQuery) {
        return R.ok(feedbackService.adminList(bo, pageQuery));
    }

    /**
     * 处理工单（更新状态与回复，学员端可见）
     */
    @SaCheckPermission("quiz:feedback:edit")
    @Log(title = "纠错工单", businessType = BusinessType.UPDATE)
    @PutMapping("/handle")
    public R<Void> handle(@Validated @RequestBody QuestionFeedbackHandleBo bo) {
        feedbackService.handle(bo);
        return R.ok();
    }
}

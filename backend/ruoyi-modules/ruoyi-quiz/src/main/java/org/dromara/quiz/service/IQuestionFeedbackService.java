package org.dromara.quiz.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.quiz.domain.bo.AppFeedbackSubmitBo;
import org.dromara.quiz.domain.bo.QuestionFeedbackBo;
import org.dromara.quiz.domain.bo.QuestionFeedbackHandleBo;
import org.dromara.quiz.domain.vo.QuestionFeedbackVo;

/**
 * 题目纠错工单服务（FR-C11/FR-F12/FR-AQ10）
 *
 * @author quiz
 */
public interface IQuestionFeedbackService {

    /**
     * 学员提交纠错（同一题目有待处理工单时不重复受理）
     */
    void submit(Long userId, AppFeedbackSubmitBo bo);

    /**
     * 我的纠错列表（含处理状态与回复）
     */
    PageResult<QuestionFeedbackVo> mine(Long userId, PageQuery pageQuery);

    /**
     * 管理端纠错工单分页查询
     */
    PageResult<QuestionFeedbackVo> adminList(QuestionFeedbackBo bo, PageQuery pageQuery);

    /**
     * 管理端处理工单（更新状态与回复，学员端可见）
     */
    void handle(QuestionFeedbackHandleBo bo);
}

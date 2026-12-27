package org.dromara.quiz.domain.bo;

import lombok.Data;

/**
 * 纠错工单查询（管理端）
 *
 * @author quiz
 */
@Data
public class QuestionFeedbackBo {

    /**
     * 状态：PENDING/ACCEPTED/REJECTED/CLOSED
     */
    private String status;

    /**
     * 纠错类型：ANSWER/ANALYSIS/TYPO/IMAGE/OTHER
     */
    private String type;

    /**
     * 题库 id
     */
    private Long bankId;

    /**
     * 学员 id
     */
    private Long userId;
}

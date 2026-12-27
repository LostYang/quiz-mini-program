package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 纠错工单视图（管理端列表 + 学员端我的纠错共用）
 *
 * @author quiz
 */
@Data
public class QuestionFeedbackVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 工单 id
     */
    private Long id;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 题干预览（截断展示）
     */
    private String questionStem;

    /**
     * 题库 id
     */
    private Long bankId;

    /**
     * 题库名称
     */
    private String bankName;

    /**
     * 提交学员 id
     */
    private Long userId;

    /**
     * 学员昵称（管理端展示）
     */
    private String userNickname;

    /**
     * 纠错类型：ANSWER/ANALYSIS/TYPO/IMAGE/OTHER
     */
    private String type;

    /**
     * 问题描述
     */
    private String content;

    /**
     * 状态：PENDING/ACCEPTED/REJECTED/CLOSED
     */
    private String status;

    /**
     * 处理回复
     */
    private String reply;

    /**
     * 处理时间
     */
    private LocalDateTime handledAt;

    /**
     * 提交时间
     */
    private LocalDateTime createdAt;
}

package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 小程序端-考试蓝图视图（含当前学员考试统计）
 */
@Data
public class AppExamBlueprintVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 蓝图 id
     */
    private Long id;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 蓝图名称
     */
    private String name;

    /**
     * 考试时长（分钟）
     */
    private Integer duration;

    /**
     * 总分
     */
    private Integer totalScore;

    /**
     * 及格线
     */
    private Integer passScore;

    /**
     * 组卷规则
     */
    private List<RuleVo> rules;

    /**
     * 已考次数
     */
    private Integer attemptCount;

    /**
     * 最好成绩（null 未考过）
     */
    private Integer bestScore;

    /**
     * 最近成绩（null 未考过）
     */
    private Integer lastScore;

    /**
     * 最近考试时间
     */
    private LocalDateTime lastAttemptAt;

    /**
     * 组卷规则视图
     */
    @Data
    public static class RuleVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 题型：JUDGE / SINGLE / MULTI
         */
        private String type;

        /**
         * 题量
         */
        private Integer questionCount;

        /**
         * 每题分值
         */
        private Integer scorePerQuestion;
    }
}

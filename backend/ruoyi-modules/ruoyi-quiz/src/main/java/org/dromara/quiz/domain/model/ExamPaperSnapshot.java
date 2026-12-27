package org.dromara.quiz.domain.model;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 试卷题目快照（exam_paper.snapshot_json）
 * <p>
 * 开始考试时冻结题目内容与分值（FR-E05），题目后续修改不影响已开始/已完成的考试。
 */
@Data
public class ExamPaperSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 快照题目列表（按蓝图规则顺序）
     */
    private List<ExamPaperQuestionSnapshot> questions;

    /**
     * 快照题目（含正确答案与解析，判分以本快照为准）
     */
    @Data
    public static class ExamPaperQuestionSnapshot implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 题目 id
         */
        private Long id;

        /**
         * 题型：JUDGE / SINGLE / MULTI
         */
        private String type;

        /**
         * 题干
         */
        private String stem;

        /**
         * 题干图片 URL 列表（FR-C08）
         */
        private List<String> stemImages;

        /**
         * 选项列表
         */
        private List<QuestionOption> options;

        /**
         * 正确答案（选项 key 数组）
         */
        private List<String> answer;

        /**
         * 解析
         */
        private String analysis;

        /**
         * 解析图片 URL 列表（FR-C08）
         */
        private List<String> analysisImages;

        /**
         * 该题分值
         */
        private Integer score;

        /**
         * 难度
         */
        private String difficulty;
    }
}

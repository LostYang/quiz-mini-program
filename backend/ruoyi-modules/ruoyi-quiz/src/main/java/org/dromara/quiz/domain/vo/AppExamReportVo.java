package org.dromara.quiz.domain.vo;

import lombok.Data;
import org.dromara.quiz.domain.model.QuestionOption;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 小程序端-考试成绩报告视图（FR-E10/E11：总分、及格、正确率与逐题解析）
 */
@Data
public class AppExamReportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 考试记录 id
     */
    private Long attemptId;

    /**
     * 考试蓝图 id（用于跳转成绩排行榜）
     */
    private Long blueprintId;

    /**
     * 蓝图名称
     */
    private String blueprintName;

    /**
     * 状态：SUBMITTED 已交卷 / AUTO_SUBMITTED 超时自动交卷
     */
    private String status;

    /**
     * 卷面总分
     */
    private Integer totalScore;

    /**
     * 得分
     */
    private Integer score;

    /**
     * 及格线
     */
    private Integer passScore;

    /**
     * 是否及格
     */
    private Boolean passed;

    /**
     * 总题数
     */
    private Integer questionCount;

    /**
     * 已作答题数
     */
    private Integer answeredCount;

    /**
     * 答对题数
     */
    private Integer correctCount;

    /**
     * 答错题数（含未答）
     */
    private Integer wrongCount;

    /**
     * 正确率（百分比整数，0-100）
     */
    private Integer accuracy;

    /**
     * 用时（秒）
     */
    private Long durationSeconds;

    /**
     * 切屏次数（防作弊记录，仅提示与记录）
     */
    private Integer switchCount;

    /**
     * 逐题作答明细（含正确答案与解析）
     */
    private List<QuestionReportVo> questions;

    /**
     * 逐题明细视图
     */
    @Data
    public static class QuestionReportVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 题目 id
         */
        private Long questionId;

        /**
         * 题型：JUDGE / SINGLE / MULTI
         */
        private String type;

        /**
         * 题干
         */
        private String stem;

        /**
         * 题干图片 URL 列表（FR-C08，无图为空数组）
         */
        private List<String> stemImages;

        /**
         * 选项列表
         */
        private List<QuestionOption> options;

        /**
         * 用户答案（null 表示未答）
         */
        private List<String> userAnswer;

        /**
         * 正确答案
         */
        private List<String> correctAnswer;

        /**
         * 是否答对
         */
        private Boolean correct;

        /**
         * 得分
         */
        private Integer score;

        /**
         * 满分
         */
        private Integer fullScore;

        /**
         * 解析
         */
        private String analysis;

        /**
         * 解析图片 URL 列表（FR-C08，无图为空数组）
         */
        private List<String> analysisImages;
    }
}

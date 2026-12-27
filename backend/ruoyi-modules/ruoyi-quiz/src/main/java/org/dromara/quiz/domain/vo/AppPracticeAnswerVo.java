package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 小程序端-练习作答即时反馈视图（FR-F04：练习模式答完即判）
 */
@Data
public class AppPracticeAnswerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 用户答案（选项 key 数组）
     */
    private List<String> userAnswer;

    /**
     * 正确答案（选项 key 数组）
     */
    private List<String> correctAnswer;

    /**
     * 是否答对
     */
    private Boolean correct;

    /**
     * 解析
     */
    private String analysis;

    /**
     * 解析图片 URL 列表（FR-C08，无图为空数组）
     */
    private List<String> analysisImages;

    /**
     * 本次总题数
     */
    private Integer total;

    /**
     * 已作答题数
     */
    private Integer answeredCount;

    /**
     * 答对题数
     */
    private Integer correctCount;
}

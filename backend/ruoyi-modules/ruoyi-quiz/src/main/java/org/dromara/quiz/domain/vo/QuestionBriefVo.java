package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 组卷预览题目摘要视图对象（按蓝图规则随机抽题后组装，非表映射）
 */
@Data
public class QuestionBriefVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 题型：JUDGE 判断 / SINGLE 单选 / MULTI 多选 / CASE 案例 / SHORT_ANSWER 简答
     */
    private String type;

    /**
     * 题干摘要（去 HTML 标签后截前 50 字）
     */
    private String stemBrief;

    /**
     * 难度：EASY 简单 / MEDIUM 中等 / HARD 困难
     */
    private String difficulty;

    /**
     * 该题分值（取自组卷规则 scorePerQuestion）
     */
    private Integer score;
}

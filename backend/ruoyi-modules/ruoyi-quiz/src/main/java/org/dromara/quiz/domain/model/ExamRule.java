package org.dromara.quiz.domain.model;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 考试蓝图组卷规则（exam_blueprint.rules_json 数组元素）
 */
@Data
public class ExamRule implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题型：JUDGE 判断 / SINGLE 单选 / MULTI 多选
     */
    private String type;

    /**
     * 抽题数量
     */
    private Integer questionCount;

    /**
     * 每题分值
     */
    private Integer scorePerQuestion;
}

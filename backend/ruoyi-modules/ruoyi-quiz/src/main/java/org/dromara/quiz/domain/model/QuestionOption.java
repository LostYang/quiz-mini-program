package org.dromara.quiz.domain.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 题目选项（question.options_json 数组元素）
 * <p>
 * isCorrect 仅管理端与判分快照内部使用，学员端拉题时不下发（序列化时 null 即隐藏）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class QuestionOption implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 选项标识：A / B / C / D / R（判断题正确）/ W（判断题错误）
     */
    private String key;

    /**
     * 选项内容
     */
    private String content;

    /**
     * 是否正确选项：0 否 / 1 是（学员端不返回）
     */
    private Boolean isCorrect;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 选项图片 URL（设备图/安全标识图，可空，FR-C08）
     */
    private String image;
}

package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 小程序端-练习作答业务对象
 */
@Data
public class AppPracticeAnswerBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id
     */
    @NotNull(message = "题目 id 不能为空")
    private Long questionId;

    /**
     * 用户答案（选项 key 数组）
     */
    private List<String> userAnswer;

    /**
     * 作答用时（毫秒）
     */
    private Integer durationMs;
}

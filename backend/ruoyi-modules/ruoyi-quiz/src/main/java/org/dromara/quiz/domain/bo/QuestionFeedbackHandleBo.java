package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 纠错工单处理（管理端，FR-AQ10）
 *
 * @author quiz
 */
@Data
public class QuestionFeedbackHandleBo {

    /**
     * 工单 id
     */
    @NotNull(message = "工单 id 不能为空")
    private Long id;

    /**
     * 处理结果：ACCEPTED 已采纳（确认有误，修订题目）/ REJECTED 不成立 / CLOSED 已关闭
     */
    @NotBlank(message = "请选择处理结果")
    @Pattern(regexp = "ACCEPTED|REJECTED|CLOSED", message = "处理结果不合法")
    private String status;

    /**
     * 处理回复（学员端可见）
     */
    @Size(max = 1000, message = "回复不能超过 1000 字")
    private String reply;
}

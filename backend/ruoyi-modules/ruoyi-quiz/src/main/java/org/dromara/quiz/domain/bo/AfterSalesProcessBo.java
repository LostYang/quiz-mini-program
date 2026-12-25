package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 售后工单处理入参（POST /quiz/afterSales/{id}/process）
 */
@Data
public class AfterSalesProcessBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 处理动作：PROCESSING 处理中 / RESOLVED 已解决 / CLOSED 已关闭
     */
    @NotBlank(message = "处理动作不能为空")
    @Pattern(regexp = "PROCESSING|RESOLVED|CLOSED", message = "处理动作仅支持 PROCESSING/RESOLVED/CLOSED")
    private String action;

    /**
     * 处理回复
     */
    @NotBlank(message = "处理回复不能为空")
    @Size(max = 1000, message = "处理回复不能超过1000个字符")
    private String reply;
}

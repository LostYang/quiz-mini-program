package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 订单线下收款登记入参（POST /quiz/order/{id}/offline）
 */
@Data
public class OrderOfflineBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 备注（线下收款凭证号）
     */
    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}

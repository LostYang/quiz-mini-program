package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学员兑换入参（POST /api/redeem）
 */
@Data
public class RedeemBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 兑换码明文（大小写不敏感，服务端统一大写）
     */
    @NotBlank(message = "兑换码不能为空")
    private String code;
}

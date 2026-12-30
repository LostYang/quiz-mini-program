package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 身份证绑定入参（FR-A10）：18 位号码，校验位由服务层校验
 */
@Data
public class AppIdCardBindBo {

    /**
     * 身份证号（18 位，末位允许 x/X）
     */
    @NotBlank(message = "请填写身份证号")
    @Pattern(regexp = "^\\d{17}[\\dXx]$", message = "身份证号格式不正确")
    private String idCard;
}

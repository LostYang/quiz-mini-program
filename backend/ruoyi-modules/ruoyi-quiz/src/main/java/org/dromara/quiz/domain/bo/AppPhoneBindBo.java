package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 手机号绑定入参（FR-A02）：微信手机号授权 code
 */
@Data
public class AppPhoneBindBo {

    /**
     * open-type=getPhoneNumber 返回的动态 code（后端换手机号）
     */
    @NotBlank(message = "缺少手机号授权码")
    private String code;
}

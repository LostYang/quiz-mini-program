package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 账密登录入参（FR-A12）
 */
@Data
public class AppPasswordLoginBo {

    /**
     * 用户名
     */
    @NotBlank(message = "请填写用户名")
    private String username;

    /**
     * 密码（明文仅用于校验，不落库不记日志）
     */
    @NotBlank(message = "请填写密码")
    private String password;
}

package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序微信登录入参（POST /api/auth/login）
 */
@Data
public class AppLoginBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * wx.login 获取的登录凭证（一次性，5 分钟有效）
     */
    @NotBlank(message = "登录凭证不能为空")
    private String code;
}

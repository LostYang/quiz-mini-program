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

    /**
     * 图形验证码标识（FR-I21 兑换防刷，由 /api/redeem/captcha 返回）
     */
    @NotBlank(message = "请输入图形验证码")
    private String captchaId;

    /**
     * 图形验证码内容（用户输入，忽略大小写，一次性校验）
     */
    @NotBlank(message = "请输入图形验证码")
    private String captchaCode;
}

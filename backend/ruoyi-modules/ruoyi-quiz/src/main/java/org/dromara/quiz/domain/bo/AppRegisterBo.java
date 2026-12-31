package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 账密注册入参（FR-A11）：五项必填，注册成功即登录
 */
@Data
public class AppRegisterBo {

    /**
     * 用户名（6-30 位字母/数字/下划线，全局唯一）
     */
    @NotBlank(message = "请填写用户名")
    @Pattern(regexp = "^[A-Za-z0-9_]{6,30}$", message = "用户名须为 6-30 位字母、数字或下划线")
    private String username;

    /**
     * 密码（≥8 位且同时包含字母与数字）
     */
    @NotBlank(message = "请填写密码")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,30}$", message = "密码须为 8-30 位且同时包含字母与数字")
    private String password;

    /**
     * 姓名（写入 user_profile.real_name）
     */
    @NotBlank(message = "请填写姓名")
    private String realName;

    /**
     * 身份证号（18 位，末位允许 x/X，校验位由服务层校验）
     */
    @NotBlank(message = "请填写身份证号")
    @Pattern(regexp = "^\\d{17}[\\dXx]$", message = "身份证号格式不正确")
    private String idCard;

    /**
     * 手机号
     */
    @NotBlank(message = "请填写手机号")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
    private String phone;
}

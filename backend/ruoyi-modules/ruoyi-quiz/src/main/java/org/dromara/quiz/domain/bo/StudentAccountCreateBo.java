package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 管理端新建学员账号入参（FR-A13/AU10）：五项必填；密码可留空由系统生成
 */
@Data
public class StudentAccountCreateBo {

    /**
     * 用户名（6-30 位字母/数字/下划线，全局唯一）
     */
    @NotBlank(message = "请填写用户名")
    @Pattern(regexp = "^[A-Za-z0-9_]{6,30}$", message = "用户名须为 6-30 位字母、数字或下划线")
    private String username;

    /**
     * 初始密码（可留空，系统生成 10 位字母数字随机密码，明文一次性返回）
     */
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,30}$", message = "密码须为 8-30 位且同时包含字母与数字")
    private String password;

    /**
     * 姓名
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

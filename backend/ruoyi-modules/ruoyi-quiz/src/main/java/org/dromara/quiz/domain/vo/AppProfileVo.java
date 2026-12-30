package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;

/**
 * 学员资料视图（FR-J01 资料 / FR-A02 手机号绑定）
 */
@Data
public class AppProfileVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像 URL（公开桶相对/绝对路径，小程序端展示拼 BASE_URL）
     */
    private String avatar;

    /**
     * 绑定手机号（未绑定为 null）
     */
    private String phone;

    /**
     * 绑定身份证号（未绑定为 null，前端脱敏展示）
     */
    private String idCard;
}

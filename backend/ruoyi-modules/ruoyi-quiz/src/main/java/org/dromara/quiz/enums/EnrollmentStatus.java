package org.dromara.quiz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 课程授权状态（回收不删除记录，重新开通走“复活”更新）
 */
@Getter
@AllArgsConstructor
public enum EnrollmentStatus {

    /**
     * 生效中
     */
    ACTIVE("ACTIVE", "生效中"),

    /**
     * 已回收（违规/错误开通/转班，不因退款回收）
     */
    REVOKED("REVOKED", "已回收");

    private final String code;
    private final String desc;
}

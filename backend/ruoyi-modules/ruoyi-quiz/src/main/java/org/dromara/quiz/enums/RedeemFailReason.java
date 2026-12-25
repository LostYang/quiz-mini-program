package org.dromara.quiz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 兑换失败原因（写入 redeem_attempt_log.fail_reason，对学员提示统一为“兑换失败”，明细仅管理端可见）
 */
@Getter
@AllArgsConstructor
public enum RedeemFailReason {

    NOT_FOUND("NOT_FOUND", "无效兑换码"),

    USED("USED", "兑换码已被使用"),

    EXPIRED("EXPIRED", "兑换码已过期"),

    DISABLED("DISABLED", "兑换码已作废"),

    BATCH_DISABLED("BATCH_DISABLED", "批次已停用"),

    COURSE_OFF("COURSE_OFF", "课程已下架"),

    OWNED("OWNED", "已拥有该课程"),

    ASSIGNED("ASSIGNED", "非预绑定学员");

    private final String code;
    private final String desc;
}

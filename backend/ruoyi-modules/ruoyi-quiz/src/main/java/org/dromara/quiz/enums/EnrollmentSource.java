package org.dromara.quiz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 课程授权来源
 */
@Getter
@AllArgsConstructor
public enum EnrollmentSource {

    FREE("FREE", "免费开通"),

    PURCHASE("PURCHASE", "在线支付"),

    REDEEM("REDEEM", "兑换码"),

    OFFLINE("OFFLINE", "线下收费"),

    GIFT("GIFT", "赠课"),

    MANUAL("MANUAL", "人工调整");

    private final String code;
    private final String desc;
}

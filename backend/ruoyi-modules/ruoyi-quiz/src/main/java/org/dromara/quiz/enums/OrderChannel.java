package org.dromara.quiz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单渠道
 */
@Getter
@AllArgsConstructor
public enum OrderChannel {

    WXPAY("WXPAY", "微信虚拟支付"),

    REDEEM("REDEEM", "兑换码"),

    OFFLINE("OFFLINE", "线下"),

    FREE("FREE", "免费"),

    MANUAL("MANUAL", "手动");

    private final String code;
    private final String desc;
}

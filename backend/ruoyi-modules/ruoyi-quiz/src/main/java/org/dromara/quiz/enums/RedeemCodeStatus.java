package org.dromara.quiz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 兑换码状态
 */
@Getter
@AllArgsConstructor
public enum RedeemCodeStatus {

    /**
     * 未使用
     */
    UNUSED("UNUSED", "未使用"),

    /**
     * 核销锁定（异步核销瞬时态，预留）
     */
    LOCKED("LOCKED", "核销锁定"),

    /**
     * 已核销
     */
    REDEEMED("REDEEMED", "已核销"),

    /**
     * 已作废
     */
    DISABLED("DISABLED", "已作废"),

    /**
     * 已过期
     */
    EXPIRED("EXPIRED", "已过期");

    private final String code;
    private final String desc;
}

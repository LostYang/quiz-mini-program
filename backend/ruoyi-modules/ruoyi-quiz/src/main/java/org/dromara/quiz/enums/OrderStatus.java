package org.dromara.quiz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态（无退款状态，售后仅修复/补发/更正）
 */
@Getter
@AllArgsConstructor
public enum OrderStatus {

    CREATED("CREATED", "已创建"),

    PENDING("PENDING", "待支付"),

    PAID("PAID", "已支付"),

    CLOSED("CLOSED", "已关闭"),

    FAILED("FAILED", "支付失败");

    private final String code;
    private final String desc;
}

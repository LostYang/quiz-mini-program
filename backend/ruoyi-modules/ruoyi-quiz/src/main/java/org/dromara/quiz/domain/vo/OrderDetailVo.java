package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 订单详情视图对象（订单 + 支付记录）
 */
@Data
public class OrderDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单基础信息（含学员昵称填充）
     */
    private OrderVo order;

    /**
     * 支付记录列表（微信虚拟支付回调/查单流水）
     */
    private List<PaymentRecordVo> payments;
}

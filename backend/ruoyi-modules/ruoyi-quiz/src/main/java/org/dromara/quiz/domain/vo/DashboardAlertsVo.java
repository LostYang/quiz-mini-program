package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 看板运营告警视图对象（/quiz/dashboard/alerts，FR-AD06）
 */
@Data
public class DashboardAlertsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 支付失败订单数（status=FAILED）
     */
    private long failedOrders;

    /**
     * 掉单数（PENDING 待支付超 24 小时未支付/未关闭）
     */
    private long droppedOrders;

    /**
     * 待处理售后工单数（status=OPEN）
     */
    private long openTickets;

    /**
     * 处理中售后工单数（status=PROCESSING）
     */
    private long processingTickets;
}

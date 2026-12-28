package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 对账单按日汇总VO（FR-AO06/AO07：财务按日与虚拟支付账单核对）
 * <p>
 * 口径：统计当日「已支付」订单；金额单位分；兑换码/免费/手动渠道为 0 元开通，仅计单数。
 */
@Data
public class ReconciliationDailyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日期（yyyy-MM-dd，按支付时间归日）
     */
    private String date;

    /**
     * 虚拟支付单数（WXPAY）
     */
    private Long wxpayCount;

    /**
     * 虚拟支付金额（分）
     */
    private Long wxpayAmount;

    /**
     * 线下收款单数（OFFLINE）
     */
    private Long offlineCount;

    /**
     * 线下收款金额（分）
     */
    private Long offlineAmount;

    /**
     * 兑换码开通单数（REDEEM，0 元）
     */
    private Long redeemCount;

    /**
     * 免费开通单数（FREE，0 元）
     */
    private Long freeCount;

    /**
     * 手动开通单数（MANUAL，0 元）
     */
    private Long manualCount;

    /**
     * 当日订单总数
     */
    private Long totalCount;

    /**
     * 当日实付金额合计（分）
     */
    private Long totalAmount;
}

package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 对账单明细VO（当日已支付订单 + 微信交易号，用于与虚拟支付账单逐笔核对）
 */
@Data
public class ReconciliationDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单 id
     */
    private Long id;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 微信虚拟支付交易号（非 WXPAY 渠道为 null）
     */
    private String transactionId;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 学员昵称
     */
    private String userNickname;

    /**
     * 课程名称快照
     */
    private String courseName;

    /**
     * 实付金额（分）
     */
    private Long amount;

    /**
     * 渠道：WXPAY / REDEEM / OFFLINE / FREE / MANUAL
     */
    private String channel;

    /**
     * 备注（线下凭证号等）
     */
    private String remark;

    /**
     * 支付时间
     */
    private LocalDateTime paidAt;

    /**
     * 下单时间
     */
    private LocalDateTime createdAt;
}

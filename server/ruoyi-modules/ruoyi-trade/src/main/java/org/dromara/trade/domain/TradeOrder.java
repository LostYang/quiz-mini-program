package org.dromara.trade.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;


/**
 * 订单表（只负责交易；PAID后生成课程授权） trade_order
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("trade_order")
public class TradeOrder extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 学员用户ID
     */
    private Long userId;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 实付金额（元）
     */
    private BigDecimal amount;

    /**
     * 状态（PENDING待支付/PAID已支付/CLOSED已关闭）
     */
    private String status;

    /**
     * 渠道（WXPAY微信虚拟支付/REDEEM兑换码/MANUAL后台开通）
     */
    private String channel;

    /**
     * 支付时间
     */
    private LocalDateTime paidAt;

}
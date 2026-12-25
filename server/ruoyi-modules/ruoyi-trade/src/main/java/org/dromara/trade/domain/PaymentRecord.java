package org.dromara.trade.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;


/**
 * 支付记录表 payment_record
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("payment_record")
public class PaymentRecord extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 渠道交易号
     */
    private String transactionId;

    /**
     * 支付金额（元）
     */
    private BigDecimal amount;

    /**
     * 支付渠道
     */
    private String channel;

    /**
     * 状态（SUCCESS/FAILED）
     */
    private String status;

}
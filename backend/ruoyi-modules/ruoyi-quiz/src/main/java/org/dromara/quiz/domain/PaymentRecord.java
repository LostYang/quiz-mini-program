package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 支付记录对象 payment_record
 */
@Data
@TableName("payment_record")
public class PaymentRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 订单 id
     */
    private Long orderId;

    /**
     * 微信虚拟支付交易号
     */
    private String transactionId;

    /**
     * 支付金额（分）
     */
    private Long amount;

    /**
     * 支付渠道：WXPAY
     */
    private String channel;

    /**
     * 状态：SUCCESS 成功 / REFUNDED 渠道侧退款（仅账务登记）
     */
    private String status;

    /**
     * 回调/查单原始报文
     */
    private String rawJson;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

}

package org.dromara.trade.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;


/**
 * 兑换码表（与在线支付授予同等课程权益） redeem_code
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("redeem_code")
public class RedeemCode extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 批次ID
     */
    private Long batchId;

    /**
     * 兑换码
     */
    private String code;

    /**
     * 绑定课程ID
     */
    private Long courseId;

    /**
     * 状态（UNUSED未使用/REDEEMED已核销/INVALID已作废）
     */
    private String status;

    /**
     * 兑换学员用户ID
     */
    private Long redeemedBy;

    /**
     * 兑换时间
     */
    private LocalDateTime redeemedAt;

}
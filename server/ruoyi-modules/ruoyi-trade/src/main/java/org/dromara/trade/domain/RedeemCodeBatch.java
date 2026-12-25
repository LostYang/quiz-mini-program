package org.dromara.trade.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 兑换码（开课码）批次表 redeem_code_batch
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("redeem_code_batch")
public class RedeemCodeBatch extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 绑定课程ID
     */
    private Long courseId;

    /**
     * 生成数量
     */
    private Integer total;

    /**
     * 生成人ID
     */
    private Long generatedBy;

    /**
     * 批次备注（用途：团报/赠课/补课）
     */
    private String remark;

    /**
     * 状态（ACTIVE有效 INVALID已作废）
     */
    private String status;

    /**
     * 删除标志（0存在 1删除）
     */
    @TableLogic
    private String delFlag;

}
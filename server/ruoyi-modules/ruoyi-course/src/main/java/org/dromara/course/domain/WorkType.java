package org.dromara.course.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 工种表（低压电工、消防设施操作员等） work_type
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("work_type")
public class WorkType extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 培训项目ID
     */
    private Long projectId;

    /**
     * 工种名称
     */
    private String name;

    /**
     * 工种编码
     */
    private String code;

    /**
     * 状态（0正常 1停用）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 删除标志（0存在 1删除）
     */
    @TableLogic
    private String delFlag;

}
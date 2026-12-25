package org.dromara.course.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.time.LocalDateTime;


/**
 * 课程授权表（权限核心，end_at为空表示长期有效） course_enrollment
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_enrollment")
public class CourseEnrollment extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 学员用户ID
     */
    private Long userId;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 来源订单ID
     */
    private Long orderId;

    /**
     * 授权来源（PURCHASE在线支付/REDEEM兑换码/MANUAL后台开通/FREE免费开通）
     */
    private String source;

    /**
     * 授权开始时间
     */
    private LocalDateTime startAt;

    /**
     * 授权结束时间（空=长期有效）
     */
    private LocalDateTime endAt;

    /**
     * 状态（ACTIVE有效 REVOKED已回收）
     */
    private String status;

}
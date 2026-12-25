package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.CourseEnrollment;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程授权视图对象（course_enrollment）
 */
@Data
@AutoMapper(target = CourseEnrollment.class)
public class EnrollmentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 学员昵称（关联查询填充）
     */
    private String userNickname;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课程名称（关联查询填充）
     */
    private String courseName;

    /**
     * 订单 id
     */
    private Long orderId;

    /**
     * 兑换码 id
     */
    private Long redeemCodeId;

    /**
     * 来源：FREE 免费开通 / PURCHASE 在线支付 / REDEEM 兑换码 / OFFLINE 线下收费 / GIFT 赠课 / MANUAL 人工调整
     */
    private String source;

    /**
     * 开通时间
     */
    private LocalDateTime startAt;

    /**
     * 状态：ACTIVE 生效中 / REVOKED 已回收
     */
    private String status;

    /**
     * 回收原因
     */
    private String revokedReason;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

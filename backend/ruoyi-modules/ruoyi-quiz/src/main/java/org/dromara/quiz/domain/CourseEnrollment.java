package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程授权（权限核心；回收后重新开通走“复活”更新而非新插入）对象 course_enrollment
 */
@Data
@TableName("course_enrollment")
public class CourseEnrollment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 订单 id
     */
    private Long orderId;

    /**
     * 兑换码 id（来源 REDEEM 时）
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
     * 到期时间，NULL 表示长期有效（本产品固定为 NULL）
     */
    private LocalDateTime endAt;

    /**
     * 状态：ACTIVE 生效中 / REVOKED 已回收（违规/错误开通/转班，不因退款回收）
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

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

}

package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 会员授权（P2 可选）对象 membership_enrollment
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("membership_enrollment")
public class MembershipEnrollment extends QuizEntity {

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
     * 套餐 id
     */
    private Long planId;

    /**
     * 开始时间
     */
    private LocalDateTime startAt;

    /**
     * 到期时间
     */
    private LocalDateTime endAt;

    /**
     * 状态：ACTIVE 生效中 / EXPIRED 已到期 / REVOKED 已回收
     */
    private String status;

}

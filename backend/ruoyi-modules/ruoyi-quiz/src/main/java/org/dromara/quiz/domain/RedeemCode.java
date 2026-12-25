package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 兑换码（开课码）对象 redeem_code
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("redeem_code")
public class RedeemCode extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 批次 id
     */
    private Long batchId;

    /**
     * 码哈希（SHA-256，明文不落库）
     */
    private String codeHash;

    /**
     * 码尾号（明文后 4 位，用于展示）
     */
    private String codeSuffix;

    /**
     * 课程 id（冗余自批次）
     */
    private Long courseId;

    /**
     * 状态：UNUSED 未使用 / LOCKED 核销锁定（瞬时态） / REDEEMED 已核销 / DISABLED 已作废 / EXPIRED 已过期
     */
    private String status;

    /**
     * 预绑定学员 id（P1，NULL 表示首兑绑定）
     */
    private Long assignedUserId;

    /**
     * 核销学员 id
     */
    private Long redeemedBy;

    /**
     * 核销时间
     */
    private LocalDateTime redeemedAt;

    /**
     * 兑换生成的课程授权 id
     */
    private Long enrollmentId;

    /**
     * 核销 IP
     */
    private String redeemIp;

    /**
     * 核销设备 UA
     */
    private String redeemUa;

    /**
     * 该码错误尝试次数
     */
    private Integer failCount;

    /**
     * 生效时间（冗余自批次）
     */
    private LocalDateTime validFrom;

    /**
     * 失效时间（冗余自批次）
     */
    private LocalDateTime validUntil;

    /**
     * 作废原因
     */
    private String disabledReason;

    /**
     * 生成人（sys_user.user_id）
     */
    private Long createdBy;

}

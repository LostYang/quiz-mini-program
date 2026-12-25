package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.RedeemCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 兑换码视图对象（redeem_code，明文永不返回，仅尾号）
 */
@Data
@AutoMapper(target = RedeemCode.class)
public class RedeemCodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 批次 id
     */
    private Long batchId;

    /**
     * 批次号（关联查询填充）
     */
    private String batchNo;

    /**
     * 码尾号（明文后 4 位）
     */
    private String codeSuffix;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课程名称（关联查询填充）
     */
    private String courseName;

    /**
     * 状态：UNUSED 未使用 / LOCKED 核销锁定 / REDEEMED 已核销 / DISABLED 已作废 / EXPIRED 已过期
     */
    private String status;

    /**
     * 预绑定学员 id
     */
    private Long assignedUserId;

    /**
     * 核销学员 id
     */
    private Long redeemedBy;

    /**
     * 核销学员昵称（关联查询填充）
     */
    private String redeemedNickname;

    /**
     * 核销时间
     */
    private LocalDateTime redeemedAt;

    /**
     * 错误尝试次数
     */
    private Integer failCount;

    /**
     * 作废原因
     */
    private String disabledReason;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

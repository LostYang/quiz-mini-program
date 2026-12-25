package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.RedeemCodeBatch;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 兑换码批次视图对象（redeem_code_batch）
 */
@Data
@AutoMapper(target = RedeemCodeBatch.class)
public class RedeemCodeBatchVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 批次名称
     */
    private String name;

    /**
     * 绑定课程 id
     */
    private Long courseId;

    /**
     * 课程名称（关联查询填充）
     */
    private String courseName;

    /**
     * 码类型：SINGLE 一码一用 / MULTI 多次码
     */
    private String codeType;

    /**
     * 生成数量
     */
    private Integer totalCount;

    /**
     * 已核销数量（动态统计填充）
     */
    private Integer redeemedCount;

    /**
     * 码前缀
     */
    private String prefix;

    /**
     * 生效时间（NULL 立即生效）
     */
    private LocalDateTime validFrom;

    /**
     * 失效时间（NULL 永久有效）
     */
    private LocalDateTime validUntil;

    /**
     * 发放渠道备注
     */
    private String channel;

    /**
     * 状态：ACTIVE 进行中 / DISABLED 已停用
     */
    private String status;

    /**
     * 创建人（sys_user.user_id）
     */
    private Long createdBy;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

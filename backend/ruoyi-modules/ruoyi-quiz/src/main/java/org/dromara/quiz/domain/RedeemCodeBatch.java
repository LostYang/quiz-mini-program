package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 兑换码批次对象 redeem_code_batch
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("redeem_code_batch")
public class RedeemCodeBatch extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 批次名称，如：低压电工 12 月班团报
     */
    private String name;

    /**
     * 绑定课程 id（一个批次一门课程）
     */
    private Long courseId;

    /**
     * 码类型：SINGLE 一码一用 / MULTI 多次码（P2）
     */
    private String codeType;

    /**
     * 生成数量
     */
    private Integer totalCount;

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
     * 发放渠道备注（线下招生/团报/赠课/补课）
     */
    private String channel;

    /**
     * 状态：ACTIVE 进行中 / DISABLED 已停用（未使用码立即不可兑换）
     */
    private String status;

    /**
     * 创建人（sys_user.user_id）
     */
    private Long createdBy;

}

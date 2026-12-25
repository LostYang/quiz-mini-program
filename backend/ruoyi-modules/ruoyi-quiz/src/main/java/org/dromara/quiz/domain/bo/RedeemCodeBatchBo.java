package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.RedeemCodeBatch;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 兑换码批次业务对象（redeem_code_batch）
 */
@Data
@AutoMapper(target = RedeemCodeBatch.class, reverseConvertGenerate = false)
public class RedeemCodeBatchBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 批次名称
     */
    @NotBlank(message = "批次名称不能为空")
    @Size(max = 128, message = "批次名称不能超过128个字符")
    private String name;

    /**
     * 绑定课程 id（一个批次一门课程）
     */
    @NotNull(message = "绑定课程不能为空")
    private Long courseId;

    /**
     * 码类型：SINGLE 一码一用 / MULTI 多次码（P2）
     */
    private String codeType;

    /**
     * 生成数量（1-5000）
     */
    @NotNull(message = "生成数量不能为空")
    @Min(value = 1, message = "生成数量至少 1 个")
    @Max(value = 5000, message = "单批次最多生成 5000 个")
    private Integer totalCount;

    /**
     * 码前缀（可空，限 8 位内大写字母数字）
     */
    @Size(max = 8, message = "码前缀不能超过8个字符")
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
     * 批次状态（列表查询条件）：ENABLED 启用 / DISABLED 停用
     */
    private String status;

    /**
     * 发放渠道备注
     */
    @Size(max = 64, message = "发放渠道不能超过64个字符")
    private String channel;
}

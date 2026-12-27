package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.Course;

import java.io.Serial;
import java.io.Serializable;

/**
 * 课程管理业务对象（course）
 */
@Data
@AutoMapper(target = Course.class, reverseConvertGenerate = false)
public class CourseBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 工种 id
     */
    @NotNull(message = "工种不能为空")
    private Long workTypeId;

    /**
     * 主科目 id
     */
    private Long primarySubjectId;

    /**
     * 课程名称
     */
    @NotBlank(message = "课程名称不能为空")
    @Size(max = 128, message = "课程名称不能超过128个字符")
    private String name;

    /**
     * 封面 URL
     */
    @Size(max = 500, message = "封面地址不能超过500个字符")
    private String cover;

    /**
     * 课程简介（富文本）
     */
    private String summary;

    /**
     * 收费类型：FREE 免费 / PAID 收费
     */
    @NotBlank(message = "收费类型不能为空")
    private String chargeType;

    /**
     * 现价（分），收费课程必填
     */
    private Long price;

    /**
     * 原价（分）
     */
    private Long originalPrice;

    /**
     * 可试看课时数
     */
    private Integer trialVideoCount;

    /**
     * 试看时长（分钟，0 表示按课时数限制）
     */
    private Integer trialMinutes;

    /**
     * 可试做题目数
     */
    private Integer trialQuestionCount;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ON 上架 / OFF 下架
     */
    private String status;

    /**
     * 学习模式：FREE 自由学习 / SEQUENTIAL 顺序解锁（FR-V11）
     */
    @Pattern(regexp = "FREE|SEQUENTIAL", message = "学习模式不合法")
    private String learnMode;
}

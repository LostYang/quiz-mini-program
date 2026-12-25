package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.ExamBlueprint;

import java.io.Serial;
import java.io.Serializable;

/**
 * 考试蓝图业务对象（exam_blueprint）
 */
@Data
@AutoMapper(target = ExamBlueprint.class, reverseConvertGenerate = false)
public class ExamBlueprintBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 课程 id
     */
    @NotNull(message = "课程不能为空")
    private Long courseId;

    /**
     * 工种 id
     */
    private Long workTypeId;

    /**
     * 蓝图名称
     */
    @NotBlank(message = "蓝图名称不能为空")
    @Size(max = 128, message = "蓝图名称不能超过128个字符")
    private String name;

    /**
     * 考试时长（分钟）
     */
    @NotNull(message = "考试时长不能为空")
    @Min(value = 1, message = "考试时长必须大于0分钟")
    private Integer duration;

    /**
     * 总分
     */
    @NotNull(message = "总分不能为空")
    @Min(value = 1, message = "总分必须大于0")
    private Integer totalScore;

    /**
     * 及格线
     */
    @NotNull(message = "及格线不能为空")
    @Min(value = 1, message = "及格线必须大于0")
    private Integer passScore;

    /**
     * 组卷规则 JSON 数组字符串 [{type,questionCount,scorePerQuestion}]
     */
    @NotBlank(message = "组卷规则不能为空")
    private String rulesJson;

    /**
     * 状态：ON 启用 / OFF 停用
     */
    private String status;
}

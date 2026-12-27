package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.dromara.quiz.domain.VideoTask;

import java.io.Serial;
import java.io.Serializable;

/**
 * 章节任务点业务对象（video_task，管理端整章覆盖保存）
 */
@Data
@AutoMapper(target = VideoTask.class, reverseConvertGenerate = false)
public class VideoTaskBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务点 id（编辑时回传，新增为空）
     */
    private Long id;

    /**
     * 类型：VIDEO 视频观看 / PRACTICE 章节练习 / EXAM 模拟考试
     */
    @NotBlank(message = "任务点类型不能为空")
    @Pattern(regexp = "VIDEO|PRACTICE|EXAM", message = "任务点类型不合法")
    private String type;

    /**
     * 目标值：VIDEO 完成率门槛%（仅展示，如 90）/ PRACTICE 做题数 / EXAM 及格次数
     */
    @NotNull(message = "目标值不能为空")
    @Min(value = 1, message = "目标值最小为 1")
    @Max(value = 10000, message = "目标值过大")
    private Integer targetValue;

    /**
     * 排序号
     */
    private Integer sort;
}

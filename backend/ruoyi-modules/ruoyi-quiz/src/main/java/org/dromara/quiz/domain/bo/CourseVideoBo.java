package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.CourseVideo;

import java.io.Serial;
import java.io.Serializable;

/**
 * 课程视频课时业务对象（course_video）
 */
@Data
@AutoMapper(target = CourseVideo.class, reverseConvertGenerate = false)
public class CourseVideoBo implements Serializable {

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
     * 章节 id
     */
    @NotNull(message = "章节不能为空")
    private Long chapterId;

    /**
     * 课时标题
     */
    @NotBlank(message = "课时标题不能为空")
    @Size(max = 128, message = "课时标题不能超过128个字符")
    private String title;

    /**
     * 封面 URL
     */
    @Size(max = 500, message = "封面地址不能超过500个字符")
    private String cover;

    /**
     * 时长（秒）
     */
    @Min(value = 0, message = "时长不能为负数")
    private Integer duration;

    /**
     * 原始视频地址（私有存储）
     */
    @Size(max = 500, message = "视频地址不能超过500个字符")
    private String fileUrl;

    /**
     * HLS 播放地址（转码后）
     */
    @Size(max = 500, message = "HLS地址不能超过500个字符")
    private String hlsUrl;

    /**
     * 是否试看课时：0 否 / 1 是
     */
    @Min(value = 0, message = "试看标记只能为0或1")
    @Max(value = 1, message = "试看标记只能为0或1")
    private Integer freeTrial;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ON 上架 / OFF 下架
     */
    private String status;
}

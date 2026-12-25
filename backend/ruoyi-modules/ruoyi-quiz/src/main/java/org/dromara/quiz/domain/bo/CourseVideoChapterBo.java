package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.CourseVideoChapter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 课程视频章节业务对象（course_video_chapter）
 */
@Data
@AutoMapper(target = CourseVideoChapter.class, reverseConvertGenerate = false)
public class CourseVideoChapterBo implements Serializable {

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
     * 章节名称
     */
    @NotBlank(message = "章节名称不能为空")
    @Size(max = 128, message = "章节名称不能超过128个字符")
    private String name;

    /**
     * 排序号
     */
    private Integer sort;
}

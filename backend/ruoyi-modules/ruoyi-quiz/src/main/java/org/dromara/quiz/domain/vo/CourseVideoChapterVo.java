package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.CourseVideoChapter;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程视频章节视图对象（course_video_chapter）
 */
@Data
@AutoMapper(target = CourseVideoChapter.class)
public class CourseVideoChapterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 章节名称
     */
    private String name;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ON 上架 / OFF 下架
     */
    private String status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

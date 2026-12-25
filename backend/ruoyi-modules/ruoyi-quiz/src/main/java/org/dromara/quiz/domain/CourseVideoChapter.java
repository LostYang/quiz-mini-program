package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 课程视频章节对象 course_video_chapter
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_video_chapter")
public class CourseVideoChapter extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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

}

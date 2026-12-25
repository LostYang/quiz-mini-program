package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 学员端课程章节视图（GET /api/course/{id}/chapters 目录树）
 */
@Data
public class CourseChapterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 章节 id
     */
    private Long id;

    /**
     * 章节名称
     */
    private String name;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 章节下课时列表（按 sort 升序）
     */
    private List<AppCourseVideoVo> videos;
}

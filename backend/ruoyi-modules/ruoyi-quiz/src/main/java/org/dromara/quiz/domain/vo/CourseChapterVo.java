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

    /**
     * 章节是否已完成（任务点全部完成；未配置任务点视为完成，FR-V11）
     */
    private Boolean finished;

    /**
     * 章节是否锁定（仅 SEQUENTIAL 顺序解锁模式：前面章节未全部完成时锁定）
     */
    private Boolean locked;

    /**
     * 章节任务点及进度（未配置为空列表）
     */
    private List<ChapterTaskVo> tasks;
}

package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学员端章节任务点进度视图（挂载在 CourseChapterVo.tasks）
 */
@Data
public class ChapterTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务点 id
     */
    private Long id;

    /**
     * 类型：VIDEO 视频观看 / PRACTICE 章节练习 / EXAM 模拟考试
     */
    private String type;

    /**
     * 目标值：VIDEO 完成率门槛%（仅展示）/ PRACTICE 做题数 / EXAM 及格次数
     */
    private Integer targetValue;

    /**
     * 当前进度值：VIDEO=已完成课时数 / PRACTICE=去重做题数 / EXAM=及格次数
     */
    private Integer currentValue;

    /**
     * 是否完成
     */
    private Boolean done;
}

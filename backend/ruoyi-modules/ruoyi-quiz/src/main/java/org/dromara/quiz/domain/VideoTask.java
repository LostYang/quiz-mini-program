package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 章节任务点配置对象 video_task
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("video_task")
public class VideoTask extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 章节 id
     */
    private Long chapterId;

    /**
     * 任务点类型：VIDEO 视频观看 / PRACTICE 章节练习 / EXAM 模拟考试
     */
    private String type;

    /**
     * 目标值：VIDEO 为百分比(90=90%)，PRACTICE 为题数，EXAM 为次数
     */
    private Integer targetValue;

    /**
     * 排序号
     */
    private Integer sort;

}

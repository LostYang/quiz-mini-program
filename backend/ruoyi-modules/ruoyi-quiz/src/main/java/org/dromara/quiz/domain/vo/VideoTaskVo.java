package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.VideoTask;

import java.io.Serial;
import java.io.Serializable;

/**
 * 章节任务点视图对象（video_task，管理端配置列表）
 */
@Data
@AutoMapper(target = VideoTask.class)
public class VideoTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务点 id
     */
    private Long id;

    /**
     * 课程视频章节 id
     */
    private Long chapterId;

    /**
     * 类型：VIDEO 视频观看 / PRACTICE 章节练习 / EXAM 模拟考试
     */
    private String type;

    /**
     * 目标值：VIDEO 完成率门槛%（仅展示）/ PRACTICE 做题数 / EXAM 及格次数
     */
    private Integer targetValue;

    /**
     * 排序号
     */
    private Integer sort;
}

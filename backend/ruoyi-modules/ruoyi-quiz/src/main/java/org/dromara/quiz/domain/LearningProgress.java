package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 视频学习进度（断点续看）对象 learning_progress
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("learning_progress")
public class LearningProgress extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课时 id
     */
    private Long videoId;

    /**
     * 断点位置（秒）
     */
    private Integer lastPositionSeconds;

    /**
     * 已观看有效时长（秒）
     */
    private Integer watchedSeconds;

    /**
     * 是否看完（>=90%）：0 否 / 1 是
     */
    private Integer completed;

}

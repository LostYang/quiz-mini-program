package org.dromara.study.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 视频学习进度表（断点续看） learning_progress
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("learning_progress")
public class LearningProgress extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 学员用户ID
     */
    private Long userId;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 视频课时ID
     */
    private Long videoId;

    /**
     * 最后播放位置（秒）
     */
    private Integer lastPositionSeconds;

    /**
     * 累计观看时长（秒）
     */
    private Integer watchedSeconds;

    /**
     * 是否完成（0否 1是）
     */
    private Integer completed;

}
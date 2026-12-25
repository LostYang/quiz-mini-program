package org.dromara.course.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 章节任务点表（VIDEO视频/PRACTICE练习/EXAM考试） video_task
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("video_task")
public class VideoTask extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 章节ID
     */
    private Long chapterId;

    /**
     * 任务类型（VIDEO/PRACTICE/EXAM）
     */
    private String taskType;

    /**
     * 目标值（视频ID/题库ID/蓝图ID）
     */
    private String targetValue;

    /**
     * 排序号
     */
    private Integer sortNum;

}
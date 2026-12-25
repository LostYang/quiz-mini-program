package org.dromara.study.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;


/**
 * 学时统计表（按日汇总） study_record
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("study_record")
public class StudyRecord extends TenantEntity {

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
     * 学习日期
     */
    private LocalDate studyDate;

    /**
     * 当日学习时长（秒）
     */
    private Integer durationSeconds;

}
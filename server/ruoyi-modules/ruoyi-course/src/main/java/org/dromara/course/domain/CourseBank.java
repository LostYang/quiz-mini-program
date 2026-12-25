package org.dromara.course.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 课程-题库绑定表 course_bank
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_bank")
public class CourseBank extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 题库ID
     */
    private Long bankId;

    /**
     * 是否主题库（0否 1是）
     */
    private Integer primaryFlag;

}
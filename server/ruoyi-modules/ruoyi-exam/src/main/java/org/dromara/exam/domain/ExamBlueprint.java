package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 模拟考试蓝图表（按真实考试题型/题量/分值/时长组卷） exam_blueprint
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_blueprint")
public class ExamBlueprint extends TenantEntity {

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
     * 蓝图名称（如：低压电工作业理论模拟卷）
     */
    private String name;

    /**
     * 考试时长（分钟）
     */
    private Integer durationMinutes;

    /**
     * 总分
     */
    private Integer totalScore;

    /**
     * 及格分
     */
    private Integer passScore;

    /**
     * 组卷规则JSON（题型/数量/分值/抽题范围）
     */
    private String rulesJson;

    /**
     * 状态（0启用 1停用）
     */
    private String status;

    /**
     * 删除标志（0存在 1删除）
     */
    @TableLogic
    private String delFlag;

}
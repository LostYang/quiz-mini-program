package org.dromara.course.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.math.BigDecimal;


/**
 * 课程表（售卖与授权单元：视频+题库） course
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course")
public class Course extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 所属工种ID
     */
    private Long workTypeId;

    /**
     * 主科目ID
     */
    private Long primarySubjectId;

    /**
     * 课程名称
     */
    private String name;

    /**
     * 封面图URL
     */
    private String cover;

    /**
     * 课程简介
     */
    private String summary;

    /**
     * 收费类型（free免费 paid收费）
     */
    private String chargeType;

    /**
     * 售价（元）
     */
    private BigDecimal price;

    /**
     * 原价（元）
     */
    private BigDecimal originalPrice;

    /**
     * 视频课时数
     */
    private Integer videoCount;

    /**
     * 视频总时长（秒）
     */
    private Integer totalDuration;

    /**
     * 免费试看视频数
     */
    private Integer trialVideoCount;

    /**
     * 免费试刷题数
     */
    private Integer trialQuestionCount;

    /**
     * 状态（0上架 1下架）
     */
    private String status;

    /**
     * 删除标志（0存在 1删除）
     */
    @TableLogic
    private String delFlag;

}
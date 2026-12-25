package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 会员套餐（P2 可选）对象 membership_plan
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("membership_plan")
public class MembershipPlan extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 套餐名称，如：全课程通
     */
    private String name;

    /**
     * 覆盖范围 [{scope, value}]，ALL 全部 / PROJECT 项目 / COURSE 课程
     */
    private String scopeJson;

    /**
     * 价格（分）
     */
    private Long price;

    /**
     * 原价（分）
     */
    private Long originalPrice;

    /**
     * 有效天数
     */
    private Integer durationDays;

    /**
     * 状态：ON 启用 / OFF 停用
     */
    private String status;

}

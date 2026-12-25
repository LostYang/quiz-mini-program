package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 优惠券（P1）对象 coupon
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("coupon")
public class Coupon extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 名称
     */
    private String name;

    /**
     * 类型：AMOUNT 满减 / DISCOUNT 折扣
     */
    private String type;

    /**
     * 面额（分）或折扣（百分比 1-99）
     */
    private Long value;

    /**
     * 使用门槛（分）
     */
    private Long minAmount;

    /**
     * 适用范围：ALL 全部课程 / PROJECT 指定培训项目 / COURSE 指定课程
     */
    private String scope;

    /**
     * 范围目标 id
     */
    private Long scopeValue;

    /**
     * 生效时间
     */
    private LocalDateTime startAt;

    /**
     * 失效时间
     */
    private LocalDateTime endAt;

    /**
     * 状态：ON 启用 / OFF 停用
     */
    private String status;

}

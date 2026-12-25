package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 兑换结果（POST /api/redeem 成功时返回）
 */
@Data
public class RedeemResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课程名称
     */
    private String courseName;

    /**
     * 课程授权 id
     */
    private Long enrollmentId;

    /**
     * 订单 id（0 元兑换订单）
     */
    private Long orderId;
}

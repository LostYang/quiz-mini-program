package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Order;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程订单视图对象（`order`）
 */
@Data
@AutoMapper(target = Order.class)
public class OrderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 学员昵称（关联查询填充）
     */
    private String userNickname;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课程名称快照
     */
    private String courseName;

    /**
     * 实付金额（分）；兑换开通为 0
     */
    private Long amount;

    /**
     * 状态：CREATED 已创建 / PENDING 待支付 / PAID 已支付 / CLOSED 已关闭 / FAILED 支付失败
     */
    private String status;

    /**
     * 渠道：WXPAY 虚拟支付 / REDEEM 兑换码 / OFFLINE 线下 / FREE 免费 / MANUAL 手动
     */
    private String channel;

    /**
     * 备注
     */
    private String remark;

    /**
     * 支付时间
     */
    private LocalDateTime paidAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

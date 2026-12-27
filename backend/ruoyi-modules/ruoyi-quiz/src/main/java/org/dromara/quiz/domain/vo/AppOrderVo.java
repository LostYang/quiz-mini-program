package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Order;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学员端订单视图对象（`order`）
 * <p>
 * 相比管理端 OrderVo 去除学员昵称/备注，增加状态与渠道文案（FR-I09 订单列表展示）。
 */
@Data
@AutoMapper(target = Order.class)
public class AppOrderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 订单号（幂等键）
     */
    private String orderNo;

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
     * 状态：CREATED / PENDING / PAID / CLOSED / FAILED
     */
    private String status;

    /**
     * 状态文案（已支付/待支付/已关闭…）
     */
    private String statusText;

    /**
     * 渠道：WXPAY / REDEEM / OFFLINE / FREE / MANUAL
     */
    private String channel;

    /**
     * 渠道文案（微信虚拟支付/兑换码…）
     */
    private String channelText;

    /**
     * 支付时间
     */
    private LocalDateTime paidAt;

    /**
     * 创建时间（下单时间）
     */
    private LocalDateTime createdAt;

    /**
     * 是否复用了既有待支付订单（继续支付场景，前端提示用）
     */
    private Boolean reused;
}

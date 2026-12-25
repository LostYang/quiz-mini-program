package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 课程订单（无退款状态）对象 `order`
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`order`")
public class Order extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 订单号（幂等键）
     */
    private String orderNo;

    /**
     * 学员 id
     */
    private Long userId;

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
     * 备注（线下凭证号等）
     */
    private String remark;

    /**
     * 支付时间
     */
    private LocalDateTime paidAt;

}

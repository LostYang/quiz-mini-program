package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 学员端订单详情视图对象（FR-I10：金额、支付时间、课程授权、无退款入口）
 */
@Data
public class AppOrderDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单信息
     */
    private AppOrderVo order;

    /**
     * 支付记录（按时间倒序）
     */
    private List<PaymentRecordVo> payments;

    /**
     * 该课程当前是否已获授权（支付成功即解锁视频与题库）
     */
    private Boolean authorized;
}

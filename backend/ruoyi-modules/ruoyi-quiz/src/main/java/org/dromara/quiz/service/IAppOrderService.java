package org.dromara.quiz.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.Order;
import org.dromara.quiz.domain.bo.OrderCreateBo;
import org.dromara.quiz.domain.vo.AppOrderDetailVo;
import org.dromara.quiz.domain.vo.AppOrderVo;

/**
 * 小程序端订单与支付Service接口（FR-I04~I10）
 */
public interface IAppOrderService {

    /**
     * 下单（FR-I04）：校验课程上架/收费/未拥有；同课程存在待支付订单时复用返回（继续支付）
     *
     * @return 订单（reused=true 表示复用了既有待支付订单）
     */
    AppOrderVo create(Long userId, OrderCreateBo bo);

    /**
     * mock 支付（FR-I06 联调模式，quiz.pay.mock-enabled=true 时可用）：
     * 订单 PENDING → PAID + 写支付记录 + 同一事务发放授权（source=PURCHASE）
     * <p>
     * 已 PAID 订单重复调用幂等返回，不重复写支付记录、不重复授权；
     * 生产环境由 wx.requestVirtualPayment 回调/查单驱动同一套状态流转。
     */
    AppOrderVo payMock(Long userId, Long orderId);

    /**
     * 支付成功置 PAID 并授权（虚拟支付三路共用核心，事务内执行）：
     * 条件更新 PENDING → PAID 保证幂等（已 PAID 直接跳过），写 payment_record
     * （uk_pr_transaction 唯一键兜底防重放），同一事务调 grant 开通课程授权。
     *
     * @param order         待确认订单（调用前调用方已完成归属与金额校验）
     * @param transactionId 微信支付单号（发货推送 TransactionId / 查单 wxpay_order_id）
     * @param rawJson       支付结果原文（查单响应或发货推送报文，便于对账排障）
     */
    void markPaid(Order order, String transactionId, String rawJson);

    /**
     * 我的订单分页（FR-I09）：状态、金额、渠道、时间
     */
    PageResult<AppOrderVo> myOrders(Long userId, PageQuery pageQuery);

    /**
     * 订单详情（FR-I10）：订单 + 支付记录 + 课程授权状态；不提供退款入口
     */
    AppOrderDetailVo detail(Long userId, Long orderId);

    /**
     * 订单实体 → 学员端订单视图（虚拟支付确认接口复用状态/渠道文案组装）
     */
    AppOrderVo toAppVo(Order order, boolean reused);
}

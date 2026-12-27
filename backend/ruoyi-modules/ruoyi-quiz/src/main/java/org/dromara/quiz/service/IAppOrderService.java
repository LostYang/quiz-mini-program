package org.dromara.quiz.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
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
     * 我的订单分页（FR-I09）：状态、金额、渠道、时间
     */
    PageResult<AppOrderVo> myOrders(Long userId, PageQuery pageQuery);

    /**
     * 订单详情（FR-I10）：订单 + 支付记录 + 课程授权状态；不提供退款入口
     */
    AppOrderDetailVo detail(Long userId, Long orderId);
}

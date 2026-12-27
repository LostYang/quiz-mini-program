package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.OrderCreateBo;
import org.dromara.quiz.domain.vo.AppOrderDetailVo;
import org.dromara.quiz.domain.vo.AppOrderVo;
import org.dromara.quiz.service.IAppOrderService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-课程订单与支付（需求 §6.11 / §8.5）
 * <p>
 * 支付说明：生产环境客户端调 wx.requestVirtualPayment 后由服务端回调/查单驱动订单 PAID；
 * 联调模式（quiz.pay.mock-enabled=true）下 POST /{id}/pay 直接模拟支付成功并发放授权。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/order")
public class AppOrderController extends BaseController {

    private final IAppOrderService appOrderService;

    /**
     * 下单（FR-I04）：收费课程校验 + 待支付订单复用（继续支付）
     */
    @RepeatSubmit
    @PostMapping
    public R<AppOrderVo> create(@Validated @RequestBody OrderCreateBo bo) {
        return R.ok(appOrderService.create(AppUserContext.getUserId(), bo));
    }

    /**
     * 支付（FR-I06/FR-I07 联调模式）：幂等，重复调用已支付订单不重复授权
     */
    @RepeatSubmit
    @RateLimiter(key = "api:order:pay", count = 10, time = 60, limitType = LimitType.IP)
    @PostMapping("/{id}/pay")
    public R<AppOrderVo> pay(@PathVariable Long id) {
        return R.ok(appOrderService.payMock(AppUserContext.getUserId(), id));
    }

    /**
     * 我的订单分页（FR-I09）：状态、金额、渠道、时间
     */
    @GetMapping("/list")
    public R<PageResult<AppOrderVo>> list(PageQuery pageQuery) {
        return R.ok(appOrderService.myOrders(AppUserContext.getUserId(), pageQuery));
    }

    /**
     * 订单详情（FR-I10）：订单 + 支付记录 + 课程授权状态；不提供退款入口
     */
    @GetMapping("/{id}")
    public R<AppOrderDetailVo> detail(@PathVariable Long id) {
        return R.ok(appOrderService.detail(AppUserContext.getUserId(), id));
    }
}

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
import org.dromara.quiz.domain.vo.AppPayParamsVo;
import org.dromara.quiz.service.IAppOrderService;
import org.dromara.quiz.service.IVirtualPaymentService;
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
 * 支付链路：
 * 1. 联调模式（quiz.pay.mock-enabled=true）：POST /{id}/pay 直接模拟支付成功并发放授权；
 * 2. 生产模式：POST /{id}/pay/params 获取支付参数（服务端签名）→ 客户端 wx.requestVirtualPayment
 *    → POST /{id}/pay/confirm 查单确认；发货推送回调见 AppPayNotifyController。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/order")
public class AppOrderController extends BaseController {

    private final IAppOrderService appOrderService;
    private final IVirtualPaymentService virtualPaymentService;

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
     * 支付参数（FR-I05/FR-I06 生产模式）：服务端拼装 signData 并计算 paySig/signature，
     * 客户端原样传给 wx.requestVirtualPayment；mock 开启时返回 mock=true 改走联调支付
     */
    @RepeatSubmit
    @RateLimiter(key = "api:order:payparams", count = 10, time = 60, limitType = LimitType.IP)
    @PostMapping("/{id}/pay/params")
    public R<AppPayParamsVo> payParams(@PathVariable Long id) {
        return R.ok(virtualPaymentService.buildPayParams(AppUserContext.getUserId(), id));
    }

    /**
     * 支付结果确认（FR-I07）：客户端 wx.requestVirtualPayment 成功回调后调用，
     * 服务端查单校验金额后置 PAID 并授权（幂等）；未支付返回订单当前状态
     */
    @RepeatSubmit
    @RateLimiter(key = "api:order:payconfirm", count = 10, time = 60, limitType = LimitType.IP)
    @PostMapping("/{id}/pay/confirm")
    public R<AppOrderVo> payConfirm(@PathVariable Long id) {
        return R.ok(virtualPaymentService.confirmPay(AppUserContext.getUserId(), id));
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

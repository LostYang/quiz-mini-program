package org.dromara.quiz.controller.app;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.RedeemBo;
import org.dromara.quiz.domain.vo.RedeemResultVo;
import org.dromara.quiz.service.IRedeemService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-兑换码
 * <p>
 * 防刷策略：接口幂等（重复提交拦截）+ IP 限流（60 秒 10 次），
 * 更细粒度的风控（按学员频控、锁定告警）由 redeem_attempt_log 支撑后续迭代。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/redeem")
public class AppRedeemController extends BaseController {

    private final IRedeemService redeemService;

    /**
     * 兑换开课（登录态必填）
     */
    @RepeatSubmit
    @RateLimiter(key = "api:redeem", count = 10, time = 60, limitType = LimitType.IP)
    @PostMapping
    public R<RedeemResultVo> redeem(@Validated @RequestBody RedeemBo bo) {
        String code = StrUtil.trimToEmpty(bo.getCode());
        RedeemBo target = new RedeemBo();
        target.setCode(code);
        return R.ok(redeemService.redeem(AppUserContext.getUserId(), target));
    }
}

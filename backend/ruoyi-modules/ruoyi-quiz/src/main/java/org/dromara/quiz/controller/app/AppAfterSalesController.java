package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.AppAfterSalesCreateBo;
import org.dromara.quiz.domain.vo.AppAfterSalesVo;
import org.dromara.quiz.service.IAppAfterSalesService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-售后工单（需求 §6.11 FR-I13）
 * <p>
 * 仅技术修复/补发授权/内容更正类问题，客服处理并回复；不提供退款入口（§8.6）。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/after-sales")
public class AppAfterSalesController extends BaseController {

    private final IAppAfterSalesService appAfterSalesService;

    /**
     * 提交工单（FR-I13）：视频无法播放/账号换绑/课程未解锁/内容错误/其他
     */
    @RepeatSubmit
    @RateLimiter(key = "api:after-sales:create", count = 5, time = 60, limitType = LimitType.IP)
    @PostMapping
    public R<AppAfterSalesVo> create(@Validated @RequestBody AppAfterSalesCreateBo bo) {
        return R.ok(appAfterSalesService.create(AppUserContext.getUserId(), bo));
    }

    /**
     * 我的工单分页（含客服回复与状态）
     */
    @GetMapping("/list")
    public R<PageResult<AppAfterSalesVo>> list(PageQuery pageQuery) {
        return R.ok(appAfterSalesService.myTickets(AppUserContext.getUserId(), pageQuery));
    }

    /**
     * 工单详情（归属校验，仅可查看本人工单）
     */
    @GetMapping("/{id}")
    public R<AppAfterSalesVo> detail(@PathVariable Long id) {
        return R.ok(appAfterSalesService.detail(AppUserContext.getUserId(), id));
    }
}

package org.dromara.quiz.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.vo.RedeemCodeVo;
import org.dromara.quiz.service.IRedeemService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 兑换码管理（管理端，明文不可查，仅尾号）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/redeem/code")
public class RedeemCodeController extends BaseController {

    private final IRedeemService redeemService;

    /**
     * 兑换码分页查询
     */
    @SaCheckPermission("quiz:redeem:list")
    @GetMapping("/list")
    public R<PageResult<RedeemCodeVo>> list(RedeemCodeVo vo, PageQuery pageQuery) {
        return R.ok(redeemService.queryCodePage(vo, pageQuery));
    }

    /**
     * 作废单个兑换码（仅未使用可作废）
     *
     * @param body 含 reason（作废原因）
     */
    @SaCheckPermission("quiz:redeem:disable")
    @Log(title = "兑换码作废", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/disable")
    public R<Void> disable(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String reason = body == null ? null : body.get("reason");
        return toAjax(redeemService.disableCode(id, reason));
    }
}

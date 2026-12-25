package org.dromara.quiz.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.RedeemCodeBatchBo;
import org.dromara.quiz.domain.vo.RedeemCodeBatchVo;
import org.dromara.quiz.domain.vo.RedeemCodePlainVo;
import org.dromara.quiz.service.IRedeemService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 兑换码批次管理（管理端）
 * <p>
 * 生成接口一次性返回明文码列表（明文不落库不可补查，前端需提示导出保存）。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/redeem/batch")
public class RedeemBatchController extends BaseController {

    private final IRedeemService redeemService;

    /**
     * 批次分页查询
     */
    @SaCheckPermission("quiz:redeem:list")
    @GetMapping("/list")
    public R<PageResult<RedeemCodeBatchVo>> list(RedeemCodeBatchBo bo, PageQuery pageQuery) {
        return R.ok(redeemService.queryBatchPage(bo, pageQuery));
    }

    /**
     * 批次详情
     */
    @SaCheckPermission("quiz:redeem:query")
    @GetMapping("/{id}")
    public R<RedeemCodeBatchVo> detail(@PathVariable Long id) {
        return R.ok(redeemService.queryBatch(id));
    }

    /**
     * 创建批次并生成兑换码（返回明文码，仅此一次）
     */
    @SaCheckPermission("quiz:redeem:add")
    @Log(title = "兑换码批次", businessType = BusinessType.INSERT)
    @PostMapping
    public R<List<RedeemCodePlainVo>> create(@Validated @RequestBody RedeemCodeBatchBo bo) {
        return R.ok(redeemService.createBatch(bo));
    }

    /**
     * 停用批次（未使用码同步作废）
     */
    @SaCheckPermission("quiz:redeem:disable")
    @Log(title = "兑换码批次", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/disable")
    public R<Void> disable(@PathVariable Long id) {
        return toAjax(redeemService.disableBatch(id));
    }
}

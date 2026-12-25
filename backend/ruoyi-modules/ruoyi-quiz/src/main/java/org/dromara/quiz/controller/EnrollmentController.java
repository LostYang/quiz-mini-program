package org.dromara.quiz.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.EnrollmentBo;
import org.dromara.quiz.domain.vo.EnrollmentVo;
import org.dromara.quiz.service.IEnrollmentService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 课程授权管理（管理端：手动开通/回收/查询）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/enrollment")
public class EnrollmentController extends BaseController {

    private final IEnrollmentService enrollmentService;

    /**
     * 授权分页查询
     */
    @SaCheckPermission("quiz:enrollment:list")
    @GetMapping("/list")
    public R<PageResult<EnrollmentVo>> list(EnrollmentBo bo, PageQuery pageQuery) {
        return R.ok(enrollmentService.queryPageList(bo, pageQuery));
    }

    /**
     * 手动开通（免费/线下/赠课/人工调整；幂等：已拥有不重复开通）
     */
    @SaCheckPermission("quiz:enrollment:add")
    @Log(title = "课程授权", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> grant(@Validated @RequestBody EnrollmentBo bo) {
        return toAjax(enrollmentService.manualGrant(bo));
    }

    /**
     * 回收授权（原因必填，ACTIVE -> REVOKED）
     */
    @SaCheckPermission("quiz:enrollment:revoke")
    @Log(title = "课程授权回收", businessType = BusinessType.UPDATE)
    @PutMapping("/revoke")
    public R<Void> revoke(@Validated @RequestBody EnrollmentBo bo) {
        return toAjax(enrollmentService.revoke(bo));
    }
}

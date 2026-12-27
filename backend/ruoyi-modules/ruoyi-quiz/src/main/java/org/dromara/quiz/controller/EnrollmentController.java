package org.dromara.quiz.controller;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.BatchGrantBo;
import org.dromara.quiz.domain.bo.EnrollmentBo;
import org.dromara.quiz.domain.vo.BatchGrantResultVo;
import org.dromara.quiz.domain.vo.EnrollmentVo;
import org.dromara.quiz.domain.vo.PhoneImportVo;
import org.dromara.quiz.service.IEnrollmentService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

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

    /**
     * 批量开通（FR-AU05）：粘贴手机号名单（换行/逗号分隔由前端解析为数组），
     * 逐条独立处理，失败条不阻断整批，返回逐条结果
     */
    @SaCheckPermission("quiz:enrollment:add")
    @Log(title = "批量开通学员", businessType = BusinessType.INSERT)
    @PostMapping("/batch")
    public R<BatchGrantResultVo> batchGrant(@Validated @RequestBody BatchGrantBo bo) {
        return R.ok(enrollmentService.batchGrant(bo));
    }

    /**
     * 批量开通 Excel 导入：第一列手机号（表头「手机号」，模板见 /batch/template）
     */
    @SaCheckPermission("quiz:enrollment:add")
    @Log(title = "批量开通学员导入", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/batch/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<BatchGrantResultVo> batchImport(@RequestPart("file") MultipartFile file, BatchGrantBo bo) throws Exception {
        List<PhoneImportVo> rows = ExcelBuilder.read(file.getInputStream(), PhoneImportVo.class)
            .ignoreEmptyRow(true)
            .autoTrim(true)
            .doRead()
            .getList();
        bo.setPhones(rows.stream().map(PhoneImportVo::getPhone).toList());
        return R.ok(enrollmentService.batchGrant(bo));
    }

    /**
     * 批量开通导入模板下载（单列「手机号」）
     */
    @SaCheckPermission("quiz:enrollment:add")
    @PostMapping("/batch/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(List.of(), PhoneImportVo.class).sheetName("批量开通模板").toResponse(response);
    }
}

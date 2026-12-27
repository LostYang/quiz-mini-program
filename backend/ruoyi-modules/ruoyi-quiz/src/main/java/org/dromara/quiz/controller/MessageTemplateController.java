package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.MessageTemplateBo;
import org.dromara.quiz.domain.bo.MessageTemplateEditBo;
import org.dromara.quiz.domain.vo.MessageTemplateVo;
import org.dromara.quiz.service.IMessageTemplateService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订阅消息模板管理（管理端，FR-K03）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/msgTemplate")
public class MessageTemplateController extends BaseController {

    private final IMessageTemplateService templateService;

    /**
     * 模板分页查询（含有效订阅人数）
     */
    @SaCheckPermission("quiz:msgTemplate:list")
    @GetMapping("/list")
    public R<PageResult<MessageTemplateVo>> list(MessageTemplateBo bo, PageQuery pageQuery) {
        return R.ok(templateService.adminList(bo, pageQuery));
    }

    /**
     * 编辑模板（回填模板 id、启停、备注）
     */
    @SaCheckPermission("quiz:msgTemplate:edit")
    @Log(title = "订阅消息模板", businessType = BusinessType.UPDATE)
    @PutMapping("/edit")
    public R<Void> edit(@Validated @RequestBody MessageTemplateEditBo bo) {
        templateService.edit(bo);
        return R.ok();
    }
}

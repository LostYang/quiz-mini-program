package org.dromara.quiz.controller.app;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.AppSubscribeReportBo;
import org.dromara.quiz.domain.vo.AppSubscribeVo;
import org.dromara.quiz.service.IMessageTemplateService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端-订阅消息（FR-K03：学习提醒/考试提醒/新课上线，用户主动订阅）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/subscribe")
public class AppSubscribeController extends BaseController {

    private final IMessageTemplateService templateService;

    /**
     * 可订阅场景列表（设置页「消息订阅」，含模板 id 与剩余额度）
     */
    @GetMapping("/templates")
    public R<List<AppSubscribeVo>> templates() {
        return R.ok(templateService.appTemplates(AppUserContext.getUserId()));
    }

    /**
     * 上报订阅授权结果（accept 时一次性订阅额度 +1）
     */
    @RepeatSubmit
    @PostMapping("/report")
    public R<Void> report(@Valid @RequestBody AppSubscribeReportBo bo) {
        templateService.report(AppUserContext.getUserId(), bo);
        return R.ok("订阅成功");
    }
}

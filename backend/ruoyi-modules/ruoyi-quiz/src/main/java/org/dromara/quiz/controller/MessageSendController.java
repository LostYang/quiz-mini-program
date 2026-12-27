package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.MessageSendLogBo;
import org.dromara.quiz.domain.bo.MsgSendBo;
import org.dromara.quiz.domain.vo.MessageSendLogVo;
import org.dromara.quiz.domain.vo.MsgSendResultVo;
import org.dromara.quiz.service.IMessageSendService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订阅消息下发（管理端，FR-K03：学习提醒/考试提醒/新课上线手动下发与日志）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/msgSend")
public class MessageSendController extends BaseController {

    private final IMessageSendService sendService;

    /**
     * 批量下发订阅消息（仅向已订阅且有剩余额度的学员下发）
     */
    @SaCheckPermission("quiz:msgSend:send")
    @Log(title = "订阅消息下发", businessType = BusinessType.OTHER)
    @PostMapping("/send")
    public R<MsgSendResultVo> send(@Validated @RequestBody MsgSendBo bo) {
        return R.ok(sendService.send(bo));
    }

    /**
     * 下发日志分页查询
     */
    @SaCheckPermission("quiz:msgSend:query")
    @GetMapping("/logs")
    public R<PageResult<MessageSendLogVo>> logs(MessageSendLogBo bo, PageQuery pageQuery) {
        return R.ok(sendService.logs(bo, pageQuery));
    }
}

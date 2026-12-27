package org.dromara.quiz.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.bo.MessageSendLogBo;
import org.dromara.quiz.domain.bo.MsgSendBo;
import org.dromara.quiz.domain.vo.MessageSendLogVo;
import org.dromara.quiz.domain.vo.MsgSendResultVo;

/**
 * 订阅消息下发服务接口（管理端手动下发 + 日志查询）
 *
 * @author quiz
 */
public interface IMessageSendService {

    /**
     * 批量下发订阅消息（新课上线带课程，学习/考试提醒带文案）
     */
    MsgSendResultVo send(MsgSendBo bo);

    /**
     * 下发日志分页查询
     */
    PageResult<MessageSendLogVo> logs(MessageSendLogBo bo, PageQuery pageQuery);
}

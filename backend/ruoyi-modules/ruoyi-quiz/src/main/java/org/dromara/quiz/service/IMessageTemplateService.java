package org.dromara.quiz.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.bo.AppSubscribeReportBo;
import org.dromara.quiz.domain.bo.MessageTemplateBo;
import org.dromara.quiz.domain.bo.MessageTemplateEditBo;
import org.dromara.quiz.domain.vo.AppSubscribeVo;
import org.dromara.quiz.domain.vo.MessageTemplateVo;

import java.util.List;

/**
 * 订阅消息模板服务接口（管理端模板配置 + 学员端订阅授权）
 *
 * @author quiz
 */
public interface IMessageTemplateService {

    /**
     * 模板分页查询（管理端，含有效订阅人数）
     */
    PageResult<MessageTemplateVo> adminList(MessageTemplateBo bo, PageQuery pageQuery);

    /**
     * 编辑模板（回填模板 id、启停、备注）
     */
    void edit(MessageTemplateEditBo bo);

    /**
     * 学员端可订阅场景列表（含当前学员剩余额度）
     */
    List<AppSubscribeVo> appTemplates(Long userId);

    /**
     * 上报订阅授权结果（accept 时一次性订阅额度 +1）
     */
    void report(Long userId, AppSubscribeReportBo bo);
}

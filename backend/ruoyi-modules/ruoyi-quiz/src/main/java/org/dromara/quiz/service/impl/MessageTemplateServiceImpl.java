package org.dromara.quiz.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.MessageTemplate;
import org.dromara.quiz.domain.UserSubscribe;
import org.dromara.quiz.domain.bo.AppSubscribeReportBo;
import org.dromara.quiz.domain.bo.MessageTemplateBo;
import org.dromara.quiz.domain.bo.MessageTemplateEditBo;
import org.dromara.quiz.domain.vo.AppSubscribeVo;
import org.dromara.quiz.domain.vo.MessageTemplateVo;
import org.dromara.quiz.mapper.MessageTemplateMapper;
import org.dromara.quiz.mapper.UserSubscribeMapper;
import org.dromara.quiz.service.IMessageTemplateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订阅消息模板服务实现
 *
 * @author quiz
 */
@RequiredArgsConstructor
@Service
public class MessageTemplateServiceImpl implements IMessageTemplateService {

    private final MessageTemplateMapper templateMapper;
    private final UserSubscribeMapper subscribeMapper;

    @Override
    public PageResult<MessageTemplateVo> adminList(MessageTemplateBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<MessageTemplate> lqw = Wrappers.lambdaQuery(MessageTemplate.class)
            .eq(StrUtil.isNotBlank(bo.getScene()), MessageTemplate::getScene, bo.getScene())
            .eq(StrUtil.isNotBlank(bo.getStatus()), MessageTemplate::getStatus, bo.getStatus())
            .orderByAsc(MessageTemplate::getId);
        Page<MessageTemplate> page = templateMapper.selectPage(pageQuery.build(), lqw);
        List<MessageTemplateVo> rows = page.getRecords().stream().map(t -> {
            MessageTemplateVo vo = MapstructUtils.convert(t, MessageTemplateVo.class);
            if (vo == null) {
                vo = new MessageTemplateVo();
            }
            Long count = subscribeMapper.selectCount(Wrappers.lambdaQuery(UserSubscribe.class)
                .eq(UserSubscribe::getScene, t.getScene())
                .gt(UserSubscribe::getTimes, 0));
            vo.setSubscribeCount(count == null ? 0L : count);
            return vo;
        }).toList();
        return PageResult.build(rows, page.getTotal());
    }

    @Override
    public void edit(MessageTemplateEditBo bo) {
        MessageTemplate template = templateMapper.selectById(bo.getId());
        if (template == null) {
            throw new ServiceException("模板配置不存在");
        }
        if (!"ON".equals(bo.getStatus()) && !"OFF".equals(bo.getStatus())) {
            throw new ServiceException("状态仅支持 ON/OFF");
        }
        MessageTemplate update = new MessageTemplate();
        update.setId(bo.getId());
        update.setTemplateId(StrUtil.isBlank(bo.getTemplateId()) ? null : bo.getTemplateId().trim());
        update.setStatus(bo.getStatus());
        update.setRemark(bo.getRemark());
        templateMapper.updateById(update);
    }

    @Override
    public List<AppSubscribeVo> appTemplates(Long userId) {
        List<MessageTemplate> templates = templateMapper.selectList(Wrappers.lambdaQuery(MessageTemplate.class)
            .eq(MessageTemplate::getStatus, "ON")
            .orderByAsc(MessageTemplate::getId));
        Map<String, Integer> timesMap = new HashMap<>();
        if (userId != null) {
            subscribeMapper.selectList(Wrappers.lambdaQuery(UserSubscribe.class)
                    .eq(UserSubscribe::getUserId, userId))
                .forEach(s -> timesMap.put(s.getScene(), s.getTimes()));
        }
        return templates.stream().map(t -> {
            AppSubscribeVo vo = new AppSubscribeVo();
            vo.setScene(t.getScene());
            vo.setName(t.getName());
            vo.setTemplateId(t.getTemplateId());
            vo.setTimes(timesMap.getOrDefault(t.getScene(), 0));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void report(Long userId, AppSubscribeReportBo bo) {
        MessageTemplate template = templateMapper.selectOne(Wrappers.lambdaQuery(MessageTemplate.class)
            .eq(MessageTemplate::getScene, bo.getScene()));
        if (template == null || !"ON".equals(template.getStatus())) {
            throw new ServiceException("订阅场景不存在或已停用");
        }
        if (!Boolean.TRUE.equals(bo.getAccept())) {
            // 用户拒绝（reject）或被禁止（ban）：不发放额度
            return;
        }
        UserSubscribe sub = subscribeMapper.selectOne(Wrappers.lambdaQuery(UserSubscribe.class)
            .eq(UserSubscribe::getUserId, userId)
            .eq(UserSubscribe::getScene, bo.getScene()));
        if (sub == null) {
            UserSubscribe insert = new UserSubscribe();
            insert.setUserId(userId);
            insert.setScene(bo.getScene());
            insert.setTimes(1);
            insert.setDeleted(0);
            subscribeMapper.insert(insert);
        } else {
            UserSubscribe update = new UserSubscribe();
            update.setId(sub.getId());
            update.setTimes(sub.getTimes() + 1);
            subscribeMapper.updateById(update);
        }
    }
}

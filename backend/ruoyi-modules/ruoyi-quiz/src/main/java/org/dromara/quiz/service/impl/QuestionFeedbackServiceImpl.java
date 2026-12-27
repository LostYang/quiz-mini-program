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
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.QuestionBank;
import org.dromara.quiz.domain.QuestionFeedback;
import org.dromara.quiz.domain.bo.AppFeedbackSubmitBo;
import org.dromara.quiz.domain.bo.QuestionFeedbackBo;
import org.dromara.quiz.domain.bo.QuestionFeedbackHandleBo;
import org.dromara.quiz.domain.vo.QuestionFeedbackVo;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.QuestionBankMapper;
import org.dromara.quiz.mapper.QuestionFeedbackMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.service.IQuestionFeedbackService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 题目纠错工单服务实现
 *
 * @author quiz
 */
@RequiredArgsConstructor
@Service
public class QuestionFeedbackServiceImpl implements IQuestionFeedbackService {

    private final QuestionFeedbackMapper feedbackMapper;
    private final QuestionMapper questionMapper;
    private final QuestionBankMapper questionBankMapper;
    private final AppUserMapper appUserMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long userId, AppFeedbackSubmitBo bo) {
        Question question = questionMapper.selectById(bo.getQuestionId());
        if (question == null) {
            throw new ServiceException("题目不存在");
        }
        Long pending = feedbackMapper.selectCount(Wrappers.lambdaQuery(QuestionFeedback.class)
            .eq(QuestionFeedback::getUserId, userId)
            .eq(QuestionFeedback::getQuestionId, bo.getQuestionId())
            .eq(QuestionFeedback::getStatus, "PENDING"));
        if (pending != null && pending > 0) {
            throw new ServiceException("该题目已有纠错工单处理中，请耐心等待处理结果");
        }
        QuestionFeedback feedback = new QuestionFeedback();
        feedback.setUserId(userId);
        feedback.setQuestionId(bo.getQuestionId());
        feedback.setBankId(question.getBankId());
        feedback.setType(bo.getType());
        feedback.setContent(bo.getContent());
        feedback.setStatus("PENDING");
        feedback.setDeleted(0);
        feedbackMapper.insert(feedback);
    }

    @Override
    public PageResult<QuestionFeedbackVo> mine(Long userId, PageQuery pageQuery) {
        Page<QuestionFeedback> page = feedbackMapper.selectPage(pageQuery.build(),
            Wrappers.lambdaQuery(QuestionFeedback.class)
                .eq(QuestionFeedback::getUserId, userId)
                .orderByDesc(QuestionFeedback::getCreatedAt));
        return PageResult.build(page.convert(f -> buildVo(f, null)).getRecords(), page.getTotal());
    }

    @Override
    public PageResult<QuestionFeedbackVo> adminList(QuestionFeedbackBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<QuestionFeedback> lqw = Wrappers.lambdaQuery(QuestionFeedback.class)
            .eq(StrUtil.isNotBlank(bo.getStatus()), QuestionFeedback::getStatus, bo.getStatus())
            .eq(StrUtil.isNotBlank(bo.getType()), QuestionFeedback::getType, bo.getType())
            .eq(bo.getBankId() != null, QuestionFeedback::getBankId, bo.getBankId())
            .eq(bo.getUserId() != null, QuestionFeedback::getUserId, bo.getUserId())
            .orderByAsc(QuestionFeedback::getStatus)
            .orderByDesc(QuestionFeedback::getCreatedAt);
        Page<QuestionFeedback> page = feedbackMapper.selectPage(pageQuery.build(), lqw);
        return PageResult.build(page.convert(f -> buildVo(f, true)).getRecords(), page.getTotal());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(QuestionFeedbackHandleBo bo) {
        QuestionFeedback feedback = feedbackMapper.selectById(bo.getId());
        if (feedback == null) {
            throw new ServiceException("工单不存在");
        }
        QuestionFeedback update = new QuestionFeedback();
        update.setId(bo.getId());
        update.setStatus(bo.getStatus());
        update.setReply(bo.getReply());
        update.setHandledBy(LoginHelper.getUserId());
        update.setHandledAt(LocalDateTime.now());
        feedbackMapper.updateById(update);
    }

    /**
     * 工单视图组装：adminFill 时补题库名与学员昵称
     */
    private QuestionFeedbackVo buildVo(QuestionFeedback feedback, Boolean adminFill) {
        QuestionFeedbackVo vo = MapstructUtils.convert(feedback, QuestionFeedbackVo.class);
        if (vo == null) {
            vo = new QuestionFeedbackVo();
        }
        Question question = questionMapper.selectById(feedback.getQuestionId());
        if (question != null) {
            vo.setQuestionStem(StrUtil.brief(question.getStem(), 60));
            vo.setBankId(question.getBankId());
        }
        if (Boolean.TRUE.equals(adminFill)) {
            if (vo.getBankId() != null) {
                QuestionBank bank = questionBankMapper.selectById(vo.getBankId());
                vo.setBankName(bank == null ? null : bank.getName());
            }
            AppUser user = appUserMapper.selectById(feedback.getUserId());
            vo.setUserNickname(user == null ? null : user.getNickname());
        }
        return vo;
    }
}

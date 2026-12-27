package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.WrongBook;
import org.dromara.quiz.domain.vo.AppQuestionVo;
import org.dromara.quiz.domain.vo.AppWrongBookVo;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.mapper.WrongBookMapper;
import org.dromara.quiz.service.IAppWrongBookService;
import org.dromara.quiz.utils.QuestionJsonUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 小程序端错题本Service实现（答错自动收录、掌握标记、错题筛选）
 */
@RequiredArgsConstructor
@Service
public class AppWrongBookServiceImpl implements IAppWrongBookService {

    private final WrongBookMapper wrongBookMapper;
    private final QuestionMapper questionMapper;

    @Override
    public PageResult<AppWrongBookVo> page(Long userId, Long courseId, boolean onlyUnmastered, PageQuery pageQuery) {
        Page<WrongBook> page = wrongBookMapper.selectPage(pageQuery.build(),
            Wrappers.lambdaQuery(WrongBook.class)
                .eq(WrongBook::getUserId, userId)
                .eq(courseId != null, WrongBook::getCourseId, courseId)
                .eq(onlyUnmastered, WrongBook::getMastered, 0)
                .orderByDesc(WrongBook::getLastWrongAt));
        List<WrongBook> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.build(List.of(), page.getTotal());
        }
        // 批量取题目（已删除/下架的题目仍展示，便于复习）
        Map<Long, Question> questionMap = questionMapper.selectBatchIds(
                records.stream().map(WrongBook::getQuestionId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(Question::getId, Function.identity()));
        List<AppWrongBookVo> vos = records.stream().map(w -> {
            AppWrongBookVo vo = new AppWrongBookVo();
            vo.setId(w.getId());
            vo.setCourseId(w.getCourseId());
            vo.setQuestionId(w.getQuestionId());
            vo.setWrongCount(w.getWrongCount());
            vo.setLastWrongAt(w.getLastWrongAt());
            vo.setMastered(Integer.valueOf(1).equals(w.getMastered()));
            Question question = questionMap.get(w.getQuestionId());
            if (question != null) {
                vo.setQuestion(toQuestionVo(question));
            }
            return vo;
        }).filter(v -> v.getQuestion() != null).toList();
        return PageResult.build(vos, page.getTotal());
    }

    @Override
    public boolean markMastered(Long userId, Long questionId) {
        int rows = wrongBookMapper.update(null, Wrappers.lambdaUpdate(WrongBook.class)
            .set(WrongBook::getMastered, 1)
            .eq(WrongBook::getUserId, userId)
            .eq(WrongBook::getQuestionId, questionId));
        return rows > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordWrong(Long userId, Long courseId, Long questionId) {
        WrongBook book = wrongBookMapper.selectOne(Wrappers.lambdaQuery(WrongBook.class)
            .eq(WrongBook::getUserId, userId)
            .eq(WrongBook::getCourseId, courseId)
            .eq(WrongBook::getQuestionId, questionId));
        if (book == null) {
            WrongBook insert = new WrongBook();
            insert.setUserId(userId);
            insert.setCourseId(courseId);
            insert.setQuestionId(questionId);
            insert.setWrongCount(1);
            insert.setLastWrongAt(LocalDateTime.now());
            insert.setMastered(0);
            insert.setRemoved(0);
            wrongBookMapper.insert(insert);
        } else {
            wrongBookMapper.update(null, Wrappers.lambdaUpdate(WrongBook.class)
                .setSql("wrong_count = wrong_count + 1")
                .set(WrongBook::getLastWrongAt, LocalDateTime.now())
                .set(WrongBook::getMastered, 0)
                .set(WrongBook::getRemoved, 0)
                .eq(WrongBook::getId, book.getId()));
        }
    }

    @Override
    public void markMastered(Long userId, Long courseId, Long questionId) {
        wrongBookMapper.update(null, Wrappers.lambdaUpdate(WrongBook.class)
            .set(WrongBook::getMastered, 1)
            .eq(WrongBook::getUserId, userId)
            .eq(WrongBook::getCourseId, courseId)
            .eq(WrongBook::getQuestionId, questionId));
    }

    /**
     * 题目视图转换（学员端不下发答案）
     */
    private AppQuestionVo toQuestionVo(Question question) {
        AppQuestionVo vo = new AppQuestionVo();
        vo.setId(question.getId());
        vo.setBankId(question.getBankId());
        vo.setChapterId(question.getChapterId());
        vo.setType(question.getType());
        vo.setStem(question.getStem());
        vo.setStemImages(QuestionJsonUtils.parseImages(question.getStemImages()));
        vo.setDifficulty(question.getDifficulty());
        vo.setOptions(QuestionJsonUtils.parseOptions(question.getOptionsJson()));
        return vo;
    }
}

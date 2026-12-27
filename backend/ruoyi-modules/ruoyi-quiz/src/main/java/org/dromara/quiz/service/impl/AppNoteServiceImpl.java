package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseBank;
import org.dromara.quiz.domain.Note;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.bo.NoteSaveBo;
import org.dromara.quiz.domain.vo.AppNoteVo;
import org.dromara.quiz.mapper.CourseBankMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.NoteMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.service.IAppNoteService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学员端题目笔记：note 表读写 + 笔记本组装（题目在架过滤、课程归属、内存分页）
 */
@RequiredArgsConstructor
@Service
public class AppNoteServiceImpl implements IAppNoteService {

    private final NoteMapper noteMapper;
    private final QuestionMapper questionMapper;
    private final CourseBankMapper courseBankMapper;
    private final CourseMapper courseMapper;

    @Override
    public void save(Long userId, NoteSaveBo bo) {
        Question question = questionMapper.selectById(bo.getQuestionId());
        if (question == null || !"PUBLISHED".equals(question.getStatus())) {
            throw new ServiceException("题目不存在或已下架");
        }
        Note existing = noteMapper.selectOne(Wrappers.lambdaQuery(Note.class)
            .eq(Note::getUserId, userId)
            .eq(Note::getQuestionId, bo.getQuestionId())
            .last("limit 1"));
        if (existing != null) {
            // 覆盖更新（updated_at 由数据库维护）
            noteMapper.update(Wrappers.lambdaUpdate(Note.class)
                .set(Note::getContent, bo.getContent())
                .eq(Note::getId, existing.getId()));
            return;
        }
        // 无有效笔记：user_id+question_id 唯一键下可能存在已删除残留行，先复活再更新内容
        int restored = noteMapper.restore(userId, bo.getQuestionId());
        if (restored > 0) {
            noteMapper.update(Wrappers.lambdaUpdate(Note.class)
                .set(Note::getContent, bo.getContent())
                .eq(Note::getUserId, userId)
                .eq(Note::getQuestionId, bo.getQuestionId()));
            return;
        }
        Note note = new Note();
        note.setUserId(userId);
        note.setQuestionId(bo.getQuestionId());
        note.setContent(bo.getContent());
        noteMapper.insert(note);
    }

    @Override
    public List<AppNoteVo> status(Long userId, List<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return List.of();
        }
        List<Note> notes = noteMapper.selectList(Wrappers.lambdaQuery(Note.class)
            .select(Note::getQuestionId, Note::getContent, Note::getUpdatedAt)
            .eq(Note::getUserId, userId)
            .in(Note::getQuestionId, questionIds));
        return notes.stream().map(n -> {
            AppNoteVo vo = new AppNoteVo();
            vo.setQuestionId(n.getQuestionId());
            vo.setContent(n.getContent());
            vo.setUpdatedAt(n.getUpdatedAt() != null ? n.getUpdatedAt() : n.getCreatedAt());
            return vo;
        }).toList();
    }

    @Override
    public PageResult<AppNoteVo> list(Long userId, Long courseId, PageQuery pageQuery) {
        // 学员笔记量级小，全量取回后组装过滤（与收藏夹口径一致：仅展示在架题目）
        List<Note> notes = noteMapper.selectList(Wrappers.lambdaQuery(Note.class)
            .eq(Note::getUserId, userId)
            .orderByDesc(Note::getUpdatedAt));
        if (notes.isEmpty()) {
            return PageResult.build(List.of(), 0);
        }

        List<Long> questionIds = notes.stream().map(Note::getQuestionId).distinct().toList();
        Map<Long, Question> questionMap = questionMapper.selectBatchIds(questionIds).stream()
            .collect(Collectors.toMap(Question::getId, Function.identity()));
        if (questionMap.isEmpty()) {
            return PageResult.build(List.of(), 0);
        }

        // 题库 -> 绑定课程（题目归属课程取该题库绑定的第一个课程）
        List<Long> bankIds = questionMap.values().stream().map(Question::getBankId).distinct().toList();
        Map<Long, List<Long>> bankCourses = courseBankMapper.selectList(Wrappers.lambdaQuery(CourseBank.class)
                .select(CourseBank::getBankId, CourseBank::getCourseId)
                .in(CourseBank::getBankId, bankIds))
            .stream().collect(Collectors.groupingBy(CourseBank::getBankId,
                Collectors.mapping(CourseBank::getCourseId, Collectors.toList())));
        Set<Long> courseIds = bankCourses.values().stream().flatMap(List::stream).collect(Collectors.toSet());
        Map<Long, String> courseNames = courseIds.isEmpty() ? Map.of()
            : courseMapper.selectBatchIds(courseIds).stream()
                .collect(Collectors.toMap(Course::getId, Course::getName));

        List<AppNoteVo> all = new ArrayList<>();
        for (Note note : notes) {
            Question question = questionMap.get(note.getQuestionId());
            // 题目已删除或已下架的笔记不展示
            if (question == null || !"PUBLISHED".equals(question.getStatus())) {
                continue;
            }
            List<Long> courses = bankCourses.getOrDefault(question.getBankId(), List.of());
            if (courses.isEmpty()) {
                continue;
            }
            if (courseId != null && !courses.contains(courseId)) {
                continue;
            }
            AppNoteVo vo = new AppNoteVo();
            vo.setQuestionId(question.getId());
            vo.setQuestionType(question.getType());
            vo.setStem(question.getStem());
            vo.setDifficulty(question.getDifficulty());
            vo.setCourseId(courses.get(0));
            vo.setCourseName(courseNames.getOrDefault(courses.get(0), ""));
            vo.setContent(note.getContent());
            vo.setUpdatedAt(note.getUpdatedAt() != null ? note.getUpdatedAt() : note.getCreatedAt());
            all.add(vo);
        }

        // 内存分页（全量过滤后切页）
        int total = all.size();
        int pageNum = Math.max(pageQuery.getPageNum(), 1);
        int pageSize = Math.max(pageQuery.getPageSize(), 1);
        int from = (pageNum - 1) * pageSize;
        List<AppNoteVo> rows = from >= total ? List.of()
            : all.subList(from, Math.min(from + pageSize, total));
        return PageResult.build(rows, total);
    }

    @Override
    public void remove(Long userId, Long questionId) {
        noteMapper.delete(Wrappers.lambdaQuery(Note.class)
            .eq(Note::getUserId, userId)
            .eq(Note::getQuestionId, questionId));
    }

}

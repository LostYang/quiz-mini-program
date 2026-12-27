package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseBank;
import org.dromara.quiz.domain.Favorite;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.vo.AppFavoriteVo;
import org.dromara.quiz.mapper.CourseBankMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.FavoriteMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.service.IAppFavoriteService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学员端题目收藏：favorite 表读写 + 收藏夹组装（题目在架过滤、课程归属、内存分页）
 */
@RequiredArgsConstructor
@Service
public class AppFavoriteServiceImpl implements IAppFavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final QuestionMapper questionMapper;
    private final CourseBankMapper courseBankMapper;
    private final CourseMapper courseMapper;

    @Override
    public boolean toggle(Long userId, Long questionId) {
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new ServiceException("题目不存在或已删除");
        }
        Favorite existing = favoriteMapper.selectOne(Wrappers.lambdaQuery(Favorite.class)
            .eq(Favorite::getUserId, userId)
            .eq(Favorite::getQuestionId, questionId)
            .last("limit 1"));
        if (existing != null) {
            favoriteMapper.deleteById(existing.getId());
            return false;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setQuestionId(questionId);
        favorite.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(favorite);
        return true;
    }

    @Override
    public List<Long> status(Long userId, List<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return List.of();
        }
        return favoriteMapper.selectList(Wrappers.lambdaQuery(Favorite.class)
                .select(Favorite::getQuestionId)
                .eq(Favorite::getUserId, userId)
                .in(Favorite::getQuestionId, questionIds))
            .stream().map(Favorite::getQuestionId).distinct().toList();
    }

    @Override
    public PageResult<AppFavoriteVo> list(Long userId, Long courseId, PageQuery pageQuery) {
        // 学员收藏量级小，全量取回后组装过滤（与收藏练习的 filterAvailable 口径一致：仅展示在架题目）
        List<Favorite> favorites = favoriteMapper.selectList(Wrappers.lambdaQuery(Favorite.class)
            .eq(Favorite::getUserId, userId)
            .orderByDesc(Favorite::getCreatedAt));
        if (favorites.isEmpty()) {
            return PageResult.build(List.of(), 0);
        }

        List<Long> questionIds = favorites.stream().map(Favorite::getQuestionId).distinct().toList();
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

        List<AppFavoriteVo> all = new ArrayList<>();
        for (Favorite favorite : favorites) {
            Question question = questionMap.get(favorite.getQuestionId());
            // 题目已删除或已下架的收藏不展示（生成练习时同样会被过滤）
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
            AppFavoriteVo vo = new AppFavoriteVo();
            vo.setQuestionId(question.getId());
            vo.setQuestionType(question.getType());
            vo.setStem(question.getStem());
            vo.setDifficulty(question.getDifficulty());
            vo.setCourseId(courses.get(0));
            vo.setCourseName(courseNames.getOrDefault(courses.get(0), ""));
            vo.setFavoritedAt(favorite.getCreatedAt());
            all.add(vo);
        }

        // 内存分页（全量过滤后切页）
        int total = all.size();
        int pageNum = Math.max(pageQuery.getPageNum(), 1);
        int pageSize = Math.max(pageQuery.getPageSize(), 1);
        int from = (pageNum - 1) * pageSize;
        List<AppFavoriteVo> rows = from >= total ? List.of()
            : all.subList(from, Math.min(from + pageSize, total));
        return PageResult.build(rows, total);
    }
}

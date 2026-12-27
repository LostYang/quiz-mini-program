package org.dromara.quiz.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseVideo;
import org.dromara.quiz.domain.CourseVideoChapter;
import org.dromara.quiz.domain.ExamAttempt;
import org.dromara.quiz.domain.LearningProgress;
import org.dromara.quiz.domain.PracticeAnswer;
import org.dromara.quiz.domain.PracticeSession;
import org.dromara.quiz.domain.VideoTask;
import org.dromara.quiz.domain.vo.ChapterTaskVo;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.CourseVideoChapterMapper;
import org.dromara.quiz.mapper.CourseVideoMapper;
import org.dromara.quiz.mapper.ExamAttemptMapper;
import org.dromara.quiz.mapper.LearningProgressMapper;
import org.dromara.quiz.mapper.PracticeAnswerMapper;
import org.dromara.quiz.mapper.PracticeSessionMapper;
import org.dromara.quiz.mapper.VideoTaskMapper;
import org.dromara.quiz.service.IChapterTaskService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 章节任务点进度与解锁Service实现（FR-V10/V11）
 *
 * @author quiz
 */
@RequiredArgsConstructor
@Service
public class ChapterTaskServiceImpl implements IChapterTaskService {

    private final CourseMapper courseMapper;
    private final CourseVideoChapterMapper chapterMapper;
    private final CourseVideoMapper videoMapper;
    private final VideoTaskMapper taskMapper;
    private final LearningProgressMapper progressMapper;
    private final PracticeSessionMapper sessionMapper;
    private final PracticeAnswerMapper answerMapper;
    private final ExamAttemptMapper attemptMapper;

    @Override
    public Map<Long, ChapterProgress> chapterProgress(Long courseId, Long userIdOrNull) {
        List<CourseVideoChapter> chapters = chapterMapper.selectList(Wrappers.lambdaQuery(CourseVideoChapter.class)
            .eq(CourseVideoChapter::getCourseId, courseId)
            .orderByAsc(CourseVideoChapter::getSort));
        if (chapters.isEmpty()) {
            return Map.of();
        }
        List<Long> chapterIds = chapters.stream().map(CourseVideoChapter::getId).toList();
        Map<Long, List<VideoTask>> taskMap = taskMapper.selectList(Wrappers.lambdaQuery(VideoTask.class)
                .in(VideoTask::getChapterId, chapterIds)
                .orderByAsc(VideoTask::getSort))
            .stream()
            .collect(Collectors.groupingBy(VideoTask::getChapterId));

        // VIDEO：各章上架课时与学员已完成课时集合（完成判定=每课时观看≥90% 的 completed 标记）
        Map<Long, List<CourseVideo>> videosByChapter = videoMapper.selectList(Wrappers.lambdaQuery(CourseVideo.class)
                .in(CourseVideo::getChapterId, chapterIds)
                .eq(CourseVideo::getStatus, "ON"))
            .stream()
            .collect(Collectors.groupingBy(CourseVideo::getChapterId));
        Set<Long> completedVideoIds = userIdOrNull == null ? Set.of()
            : progressMapper.selectList(Wrappers.lambdaQuery(LearningProgress.class)
                    .eq(LearningProgress::getUserId, userIdOrNull)
                    .eq(LearningProgress::getCourseId, courseId)
                    .eq(LearningProgress::getCompleted, 1))
                .stream()
                .map(LearningProgress::getVideoId)
                .collect(Collectors.toSet());

        // PRACTICE：课程练习会话去重做题数（只取 question_id 列内存去重，单用户数据量可控）
        int practicedQuestions = 0;
        if (userIdOrNull != null) {
            List<Long> sessionIds = sessionMapper.selectList(Wrappers.lambdaQuery(PracticeSession.class)
                    .eq(PracticeSession::getUserId, userIdOrNull)
                    .eq(PracticeSession::getCourseId, courseId))
                .stream()
                .map(PracticeSession::getId)
                .toList();
            if (!sessionIds.isEmpty()) {
                practicedQuestions = (int) answerMapper.selectList(Wrappers.lambdaQuery(PracticeAnswer.class)
                        .select(PracticeAnswer::getQuestionId)
                        .in(PracticeAnswer::getSessionId, sessionIds)
                        .isNotNull(PracticeAnswer::getQuestionId))
                    .stream()
                    .map(PracticeAnswer::getQuestionId)
                    .distinct()
                    .count();
            }
        }

        // EXAM：课程模拟考试及格次数
        int passedExams = userIdOrNull == null ? 0 : Math.toIntExact(attemptMapper.selectCount(
            Wrappers.lambdaQuery(ExamAttempt.class)
                .eq(ExamAttempt::getUserId, userIdOrNull)
                .eq(ExamAttempt::getCourseId, courseId)
                .eq(ExamAttempt::getPassed, 1)));

        Map<Long, ChapterProgress> result = new HashMap<>(chapters.size());
        for (CourseVideoChapter chapter : chapters) {
            List<VideoTask> tasks = taskMap.getOrDefault(chapter.getId(), List.of());
            List<CourseVideo> chapterVideos = videosByChapter.getOrDefault(chapter.getId(), List.of());
            List<ChapterTaskVo> vos = new ArrayList<>(tasks.size());
            boolean allDone = true;
            for (VideoTask task : tasks) {
                ChapterTaskVo vo = new ChapterTaskVo();
                vo.setId(task.getId());
                vo.setType(task.getType());
                int current;
                boolean done;
                switch (StrUtil.emptyToDefault(task.getType(), "")) {
                    case "VIDEO" -> {
                        // 目标值转下发为上架课时数，currentValue=完成课时数（完成判定=每课时观看≥90%）
                        current = (int) chapterVideos.stream()
                            .filter(v -> completedVideoIds.contains(v.getId()))
                            .count();
                        vo.setTargetValue(chapterVideos.size());
                        done = current >= chapterVideos.size();
                    }
                    case "PRACTICE" -> {
                        current = practicedQuestions;
                        vo.setTargetValue(task.getTargetValue());
                        done = current >= task.getTargetValue();
                    }
                    case "EXAM" -> {
                        current = passedExams;
                        vo.setTargetValue(task.getTargetValue());
                        done = current >= task.getTargetValue();
                    }
                    default -> {
                        // 兼容未知类型：视为完成，不阻塞章节
                        current = 0;
                        vo.setTargetValue(task.getTargetValue());
                        done = true;
                    }
                }
                vo.setCurrentValue(current);
                vo.setDone(done);
                allDone = allDone && done;
                vos.add(vo);
            }
            result.put(chapter.getId(), new ChapterProgress(vos, allDone));
        }
        return result;
    }

    @Override
    public boolean isChapterUnlocked(Long courseId, Long chapterId, Long userIdOrNull) {
        Course course = courseMapper.selectById(courseId);
        if (course == null || !"SEQUENTIAL".equals(course.getLearnMode())) {
            // 自由模式恒解锁
            return true;
        }
        if (userIdOrNull == null) {
            // 未登录不做章节锁（试看引流单独控制）
            return true;
        }
        List<CourseVideoChapter> chapters = chapterMapper.selectList(Wrappers.lambdaQuery(CourseVideoChapter.class)
            .eq(CourseVideoChapter::getCourseId, courseId)
            .orderByAsc(CourseVideoChapter::getSort));
        Map<Long, ChapterProgress> progress = chapterProgress(courseId, userIdOrNull);
        boolean beforeTarget = true;
        for (CourseVideoChapter chapter : chapters) {
            if (chapter.getId().equals(chapterId)) {
                return beforeTarget;
            }
            // 无任务点配置的章节视为完成（progress 缺省 finished=true），不阻塞解锁链
            beforeTarget = beforeTarget && progress.getOrDefault(chapter.getId(),
                new ChapterProgress(List.of(), true)).finished();
        }
        // 目标章节不在列表中（已删除等），不锁
        return true;
    }
}

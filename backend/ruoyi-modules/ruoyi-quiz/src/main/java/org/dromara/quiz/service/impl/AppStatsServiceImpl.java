package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseBank;
import org.dromara.quiz.domain.CourseEnrollment;
import org.dromara.quiz.domain.CourseVideo;
import org.dromara.quiz.domain.ExamAttempt;
import org.dromara.quiz.domain.ExamBlueprint;
import org.dromara.quiz.domain.Favorite;
import org.dromara.quiz.domain.LearningProgress;
import org.dromara.quiz.domain.PracticeAnswer;
import org.dromara.quiz.domain.PracticeSession;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.WrongBook;
import org.dromara.quiz.domain.vo.AppContinueVo;
import org.dromara.quiz.domain.vo.AppStatsCourseVo;
import org.dromara.quiz.domain.vo.AppStatsSummaryVo;
import org.dromara.quiz.domain.vo.AppStatsTodayVo;
import org.dromara.quiz.enums.EnrollmentStatus;
import org.dromara.quiz.mapper.CourseBankMapper;
import org.dromara.quiz.mapper.CourseEnrollmentMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.CourseVideoMapper;
import org.dromara.quiz.mapper.ExamAttemptMapper;
import org.dromara.quiz.mapper.ExamBlueprintMapper;
import org.dromara.quiz.mapper.FavoriteMapper;
import org.dromara.quiz.mapper.LearningProgressMapper;
import org.dromara.quiz.mapper.PracticeAnswerMapper;
import org.dromara.quiz.mapper.PracticeSessionMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.mapper.WrongBookMapper;
import org.dromara.quiz.service.IAppStatsService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 小程序端学习统计Service实现（FR-H01/H02/H03 + FR-B03 继续学习）
 * <p>
 * 统计口径（需求 §6.10）：
 * 1. 正确率 = 答对题数 ÷ 已判分客观题数（练习即时判分、考试交卷判分，本题库全客观题）；
 * 2. 同一题重复作答按次数累计（practice_answer 以会话+题目 upsert，跨会话重复计入）；
 * 3. 考试与练习分开统计：今日/累计答题只含练习；考试仅计次数与及格次数；
 * 4. 学习时长 = 练习作答用时累计 + 当日交卷考试用时（开始→交卷，封顶蓝图时长）；
 * 5. 练习题目快照 30 天有效，作答必落在会话开始后 30 天内，故今日作答只需回看近 30 天的会话。
 */
@RequiredArgsConstructor
@Service
public class AppStatsServiceImpl implements IAppStatsService {

    /**
     * 连续天数回看窗口（天）
     */
    private static final int STREAK_WINDOW_DAYS = 60;

    /**
     * 练习作答回看窗口（天）：题目快照 30 天有效，作答不会晚于会话开始 30 天
     */
    private static final int ANSWER_WINDOW_DAYS = 30;

    private final PracticeSessionMapper sessionMapper;
    private final PracticeAnswerMapper answerMapper;
    private final ExamAttemptMapper attemptMapper;
    private final ExamBlueprintMapper blueprintMapper;
    private final CourseEnrollmentMapper enrollmentMapper;
    private final CourseMapper courseMapper;
    private final CourseBankMapper courseBankMapper;
    private final QuestionMapper questionMapper;
    private final WrongBookMapper wrongBookMapper;
    private final FavoriteMapper favoriteMapper;
    private final LearningProgressMapper progressMapper;
    private final CourseVideoMapper videoMapper;

    @Override
    public AppStatsTodayVo today(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        AppStatsTodayVo vo = new AppStatsTodayVo();

        // 近 30 天会话：覆盖今日可能发生的全部作答
        List<Long> sessionIds = loadRecentSessionIds(userId, ANSWER_WINDOW_DAYS);
        List<PracticeAnswer> todayAnswers = sessionIds.isEmpty() ? List.of()
            : answerMapper.selectList(Wrappers.lambdaQuery(PracticeAnswer.class)
                .select(PracticeAnswer::getIsCorrect, PracticeAnswer::getDurationMs)
                .in(PracticeAnswer::getSessionId, sessionIds)
                .ge(PracticeAnswer::getAnsweredAt, dayStart));
        int answered = todayAnswers.size();
        int correct = (int) todayAnswers.stream().filter(a -> Integer.valueOf(1).equals(a.getIsCorrect())).count();
        vo.setAnswered(answered);
        vo.setCorrect(correct);
        vo.setAccuracy(accuracy(correct, answered));
        long practiceMs = todayAnswers.stream()
            .mapToLong(a -> a.getDurationMs() == null ? 0 : a.getDurationMs()).sum();

        // 当日交卷考试用时（封顶蓝图时长）
        long examSeconds = submittedAttempts(userId, dayStart).stream()
            .mapToLong(this::examDurationSeconds).sum();
        vo.setStudySeconds(practiceMs / 1000 + examSeconds);

        // 连续天数：近 60 天内练习会话开始日 + 考试开始日
        Set<LocalDate> activeDays = new HashSet<>();
        sessionMapper.selectList(Wrappers.lambdaQuery(PracticeSession.class)
                .select(PracticeSession::getStartedAt)
                .eq(PracticeSession::getUserId, userId)
                .ge(PracticeSession::getStartedAt, today.minusDays(STREAK_WINDOW_DAYS).atStartOfDay()))
            .forEach(s -> activeDays.add(s.getStartedAt().toLocalDate()));
        attemptMapper.selectList(Wrappers.lambdaQuery(ExamAttempt.class)
                .select(ExamAttempt::getStartedAt)
                .eq(ExamAttempt::getUserId, userId)
                .ge(ExamAttempt::getStartedAt, today.minusDays(STREAK_WINDOW_DAYS).atStartOfDay()))
            .forEach(a -> activeDays.add(a.getStartedAt().toLocalDate()));
        vo.setStreakDays(calcStreakDays(activeDays, today));
        return vo;
    }

    @Override
    public AppStatsSummaryVo summary(Long userId) {
        AppStatsSummaryVo vo = new AppStatsSummaryVo();
        List<Long> sessionIds = loadAllSessionIds(userId);
        if (sessionIds.isEmpty()) {
            vo.setTotalAnswered(0L);
            vo.setTotalCorrect(0L);
        } else {
            Long answered = answerMapper.selectCount(Wrappers.lambdaQuery(PracticeAnswer.class)
                .in(PracticeAnswer::getSessionId, sessionIds));
            Long correct = answerMapper.selectCount(Wrappers.lambdaQuery(PracticeAnswer.class)
                .in(PracticeAnswer::getSessionId, sessionIds)
                .eq(PracticeAnswer::getIsCorrect, 1));
            vo.setTotalAnswered(answered);
            vo.setTotalCorrect(correct);
            vo.setAccuracy(accuracy(correct == null ? 0 : correct.intValue(), answered == null ? 0 : answered.intValue()));
        }
        if (vo.getAccuracy() == null) {
            vo.setAccuracy(0);
        }
        vo.setWrongCount(wrongBookMapper.selectCount(Wrappers.lambdaQuery(WrongBook.class)
            .eq(WrongBook::getUserId, userId)
            .eq(WrongBook::getMastered, 0)
            .eq(WrongBook::getRemoved, 0)));
        vo.setFavoriteCount(favoriteMapper.selectCount(Wrappers.lambdaQuery(Favorite.class)
            .eq(Favorite::getUserId, userId)));
        List<ExamAttempt> exams = submittedAttempts(userId, null);
        vo.setExamCount((long) exams.size());
        vo.setExamPassedCount(exams.stream().filter(e -> Integer.valueOf(1).equals(e.getPassed())).count());
        return vo;
    }

    @Override
    public List<AppStatsCourseVo> courses(Long userId) {
        List<CourseEnrollment> enrollments = enrollmentMapper.selectList(
            Wrappers.lambdaQuery(CourseEnrollment.class)
                .select(CourseEnrollment::getCourseId)
                .eq(CourseEnrollment::getUserId, userId)
                .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode()));
        if (enrollments.isEmpty()) {
            return List.of();
        }
        List<Long> courseIds = enrollments.stream().map(CourseEnrollment::getCourseId).distinct().toList();
        Map<Long, Course> courseMap = courseMapper.selectBatchIds(courseIds).stream()
            .collect(Collectors.toMap(Course::getId, Function.identity()));

        // 课程 → 绑定题库 → 在架总题数
        List<CourseBank> bindings = courseBankMapper.selectList(Wrappers.lambdaQuery(CourseBank.class)
            .select(CourseBank::getCourseId, CourseBank::getBankId)
            .in(CourseBank::getCourseId, courseIds));
        Map<Long, List<Long>> courseBankIds = bindings.stream()
            .collect(Collectors.groupingBy(CourseBank::getCourseId,
                Collectors.mapping(CourseBank::getBankId, Collectors.toList())));
        List<Long> allBankIds = bindings.stream().map(CourseBank::getBankId).distinct().toList();
        Map<Long, Long> bankQuestionCount = allBankIds.isEmpty() ? Map.of()
            : questionMapper.selectList(Wrappers.lambdaQuery(Question.class)
                .select(Question::getBankId)
                .eq(Question::getStatus, "PUBLISHED")
                .in(Question::getBankId, allBankIds))
            .stream().collect(Collectors.groupingBy(Question::getBankId, Collectors.counting()));

        // 课程 → 练习会话 → 作答明细（已做/答对/最近作答时间）
        List<PracticeSession> sessions = sessionMapper.selectList(Wrappers.lambdaQuery(PracticeSession.class)
            .select(PracticeSession::getId, PracticeSession::getCourseId)
            .eq(PracticeSession::getUserId, userId));
        Map<Long, List<Long>> courseSessionIds = sessions.stream()
            .collect(Collectors.groupingBy(PracticeSession::getCourseId,
                Collectors.mapping(PracticeSession::getId, Collectors.toList())));
        List<Long> allSessionIds = sessions.stream().map(PracticeSession::getId).toList();
        List<PracticeAnswer> allAnswers = allSessionIds.isEmpty() ? List.of()
            : answerMapper.selectList(Wrappers.lambdaQuery(PracticeAnswer.class)
                .select(PracticeAnswer::getSessionId, PracticeAnswer::getIsCorrect, PracticeAnswer::getAnsweredAt)
                .in(PracticeAnswer::getSessionId, allSessionIds));
        Map<Long, List<PracticeAnswer>> answersBySession = allAnswers.stream()
            .collect(Collectors.groupingBy(PracticeAnswer::getSessionId));

        // 课程 → 考试次数/及格次数
        List<ExamAttempt> exams = submittedAttempts(userId, null).stream()
            .filter(e -> e.getCourseId() != null).toList();
        Map<Long, List<ExamAttempt>> examsByCourse = exams.stream()
            .collect(Collectors.groupingBy(ExamAttempt::getCourseId));

        List<AppStatsCourseVo> vos = new ArrayList<>();
        for (Long courseId : courseIds) {
            Course course = courseMap.get(courseId);
            if (course == null) {
                continue;
            }
            AppStatsCourseVo vo = new AppStatsCourseVo();
            vo.setCourseId(courseId);
            vo.setCourseName(course.getName());
            vo.setCover(course.getCover());
            vo.setChargeType(course.getChargeType());
            vo.setPrice(course.getPrice());
            int questionTotal = courseBankIds.getOrDefault(courseId, List.of()).stream()
                .mapToInt(b -> bankQuestionCount.getOrDefault(b, 0L).intValue()).sum();
            vo.setQuestionTotal(questionTotal);

            List<PracticeAnswer> courseAnswers = courseSessionIds.getOrDefault(courseId, List.of()).stream()
                .flatMap(sid -> answersBySession.getOrDefault(sid, List.of()).stream()).toList();
            int answered = courseAnswers.size();
            int correct = (int) courseAnswers.stream().filter(a -> Integer.valueOf(1).equals(a.getIsCorrect())).count();
            vo.setAnswered(answered);
            vo.setCorrect(correct);
            vo.setAccuracy(accuracy(correct, answered));

            List<ExamAttempt> courseExams = examsByCourse.getOrDefault(courseId, List.of());
            vo.setExamCount(courseExams.size());
            vo.setExamPassedCount((int) courseExams.stream().filter(e -> Integer.valueOf(1).equals(e.getPassed())).count());

            LocalDateTime last = courseAnswers.stream().map(PracticeAnswer::getAnsweredAt)
                .filter(a -> a != null).max(Comparator.naturalOrder()).orElse(null);
            LocalDateTime lastExam = courseExams.stream().map(ExamAttempt::getStartedAt)
                .filter(a -> a != null).max(Comparator.naturalOrder()).orElse(null);
            vo.setLastStudyAt(maxOf(last, lastExam));
            vos.add(vo);
        }
        vos.sort(Comparator.comparing(AppStatsCourseVo::getLastStudyAt,
            Comparator.nullsLast(Comparator.reverseOrder())));
        return vos;
    }

    /**
     * 继续学习（FR-B03/D09）：
     * 1. 已开通课程中取最近有学习活动的一门（视频进度更新/最近作答/最近开考的最大值）；
     * 2. 视频断点 = 该课程最近观看的未完成且仍在上架的课时；
     * 3. 题库进度口径与 courses() 一致（跨会话累计作答次数）；
     * 4. 一键继续落点：视频断点 > 进行中的练习会话 > 课程详情。
     */
    @Override
    public AppContinueVo continueStudy(Long userId) {
        List<Long> courseIds = enrollmentMapper.selectList(Wrappers.lambdaQuery(CourseEnrollment.class)
                .select(CourseEnrollment::getCourseId)
                .eq(CourseEnrollment::getUserId, userId)
                .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode()))
            .stream().map(CourseEnrollment::getCourseId).distinct().toList();
        if (courseIds.isEmpty()) {
            return null;
        }

        // 视频学习进度：断点与最近观看时间
        List<LearningProgress> progresses = progressMapper.selectList(Wrappers.lambdaQuery(LearningProgress.class)
            .select(LearningProgress::getCourseId, LearningProgress::getVideoId,
                LearningProgress::getLastPositionSeconds, LearningProgress::getWatchedSeconds,
                LearningProgress::getCompleted, LearningProgress::getUpdatedAt)
            .eq(LearningProgress::getUserId, userId)
            .in(LearningProgress::getCourseId, courseIds));
        Map<Long, LocalDateTime> lastVideoAt = progresses.stream()
            .filter(p -> p.getUpdatedAt() != null)
            .collect(Collectors.toMap(LearningProgress::getCourseId, LearningProgress::getUpdatedAt,
                (a, b) -> a.isAfter(b) ? a : b));

        // 练习作答：题库进度与最近作答时间
        List<PracticeSession> sessions = sessionMapper.selectList(Wrappers.lambdaQuery(PracticeSession.class)
            .select(PracticeSession::getId, PracticeSession::getCourseId, PracticeSession::getStatus)
            .eq(PracticeSession::getUserId, userId)
            .in(PracticeSession::getCourseId, courseIds));
        List<Long> allSessionIds = sessions.stream().map(PracticeSession::getId).toList();
        List<PracticeAnswer> allAnswers = allSessionIds.isEmpty() ? List.of()
            : answerMapper.selectList(Wrappers.lambdaQuery(PracticeAnswer.class)
                .select(PracticeAnswer::getSessionId, PracticeAnswer::getIsCorrect, PracticeAnswer::getAnsweredAt)
                .in(PracticeAnswer::getSessionId, allSessionIds));
        Map<Long, List<PracticeAnswer>> answersBySession = allAnswers.stream()
            .collect(Collectors.groupingBy(PracticeAnswer::getSessionId));
        Map<Long, List<PracticeAnswer>> answersByCourse = sessions.stream()
            .collect(Collectors.groupingBy(PracticeSession::getCourseId,
                Collectors.flatMapping(s -> answersBySession.getOrDefault(s.getId(), List.of()).stream(),
                    Collectors.toList())));

        // 最近开考时间（已交卷口径，与 courses() 一致）
        Map<Long, LocalDateTime> lastExamAt = submittedAttempts(userId, null).stream()
            .filter(e -> e.getCourseId() != null && e.getStartedAt() != null)
            .collect(Collectors.toMap(ExamAttempt::getCourseId, ExamAttempt::getStartedAt,
                (a, b) -> a.isAfter(b) ? a : b));

        // 取最近有学习活动的课程；无任何记录则不展示卡片
        Long targetCourseId = null;
        LocalDateTime lastStudyAt = null;
        for (Long courseId : courseIds) {
            LocalDateTime t = maxOf(lastVideoAt.get(courseId),
                maxOf(latestAnswerAt(answersByCourse.getOrDefault(courseId, List.of())), lastExamAt.get(courseId)));
            if (t != null && (lastStudyAt == null || t.isAfter(lastStudyAt))) {
                lastStudyAt = t;
                targetCourseId = courseId;
            }
        }
        if (targetCourseId == null) {
            return null;
        }
        final Long activeCourseId = targetCourseId;
        Course course = courseMapper.selectById(activeCourseId);
        if (course == null) {
            return null;
        }

        AppContinueVo vo = new AppContinueVo();
        vo.setCourseId(activeCourseId);
        vo.setCourseName(course.getName());
        vo.setCover(course.getCover());
        vo.setLastStudyAt(lastStudyAt);

        // 题库进度
        List<PracticeAnswer> courseAnswers = answersByCourse.getOrDefault(activeCourseId, List.of());
        int answered = courseAnswers.size();
        int correct = (int) courseAnswers.stream().filter(a -> Integer.valueOf(1).equals(a.getIsCorrect())).count();
        vo.setAnswered(answered);
        vo.setQuestionTotal(courseQuestionTotal(activeCourseId));
        vo.setAccuracy(accuracy(correct, answered));

        // 视频断点：最近观看的未完成课时（课时需仍在上架）
        LearningProgress bp = progresses.stream()
            .filter(p -> activeCourseId.equals(p.getCourseId()) && !Integer.valueOf(1).equals(p.getCompleted()))
            .max(Comparator.comparing(LearningProgress::getUpdatedAt,
                Comparator.nullsFirst(Comparator.naturalOrder())))
            .orElse(null);
        if (bp != null) {
            CourseVideo video = videoMapper.selectById(bp.getVideoId());
            if (video != null && "ON".equals(video.getStatus())) {
                vo.setVideoId(video.getId());
                vo.setVideoTitle(video.getTitle());
                vo.setVideoDuration(video.getDuration());
                vo.setLastPositionSeconds(bp.getLastPositionSeconds());
                vo.setWatchedSeconds(bp.getWatchedSeconds());
            }
        }

        // 一键继续落点
        if (vo.getVideoId() != null) {
            vo.setResumeType("VIDEO");
        } else {
            PracticeSession resume = sessions.stream()
                .filter(s -> activeCourseId.equals(s.getCourseId()) && "IN_PROGRESS".equals(s.getStatus()))
                .max(Comparator.comparing(PracticeSession::getId))
                .orElse(null);
            if (resume != null) {
                vo.setResumeType("PRACTICE");
                vo.setSessionId(resume.getId());
            } else {
                vo.setResumeType("COURSE");
            }
        }
        return vo;
    }

    /**
     * 作答列表中最近作答时间
     */
    private LocalDateTime latestAnswerAt(List<PracticeAnswer> answers) {
        return answers.stream().map(PracticeAnswer::getAnsweredAt)
            .filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
    }

    /**
     * 课程在架总题数（绑定题库合计）
     */
    private int courseQuestionTotal(Long courseId) {
        List<Long> bankIds = courseBankMapper.selectList(Wrappers.lambdaQuery(CourseBank.class)
                .select(CourseBank::getBankId)
                .eq(CourseBank::getCourseId, courseId))
            .stream().map(CourseBank::getBankId).toList();
        if (bankIds.isEmpty()) {
            return 0;
        }
        Long count = questionMapper.selectCount(Wrappers.lambdaQuery(Question.class)
            .eq(Question::getStatus, "PUBLISHED")
            .in(Question::getBankId, bankIds));
        return count == null ? 0 : count.intValue();
    }

    /**
     * 近 N 天内开始的练习会话 id
     */
    private List<Long> loadRecentSessionIds(Long userId, int days) {
        return sessionMapper.selectList(Wrappers.lambdaQuery(PracticeSession.class)
                .select(PracticeSession::getId)
                .eq(PracticeSession::getUserId, userId)
                .ge(PracticeSession::getStartedAt, LocalDate.now().minusDays(days).atStartOfDay()))
            .stream().map(PracticeSession::getId).toList();
    }

    /**
     * 学员全部练习会话 id
     */
    private List<Long> loadAllSessionIds(Long userId) {
        return sessionMapper.selectList(Wrappers.lambdaQuery(PracticeSession.class)
                .select(PracticeSession::getId)
                .eq(PracticeSession::getUserId, userId))
            .stream().map(PracticeSession::getId).toList();
    }

    /**
     * 已交卷考试（SUBMITTED/AUTO_SUBMITTED），可选提交时间下限
     */
    private List<ExamAttempt> submittedAttempts(Long userId, LocalDateTime submittedAfter) {
        return attemptMapper.selectList(Wrappers.lambdaQuery(ExamAttempt.class)
            .select(ExamAttempt::getBlueprintId, ExamAttempt::getStartedAt, ExamAttempt::getSubmittedAt,
                ExamAttempt::getCourseId, ExamAttempt::getPassed)
            .eq(ExamAttempt::getUserId, userId)
            .in(ExamAttempt::getStatus, List.of("SUBMITTED", "AUTO_SUBMITTED"))
            .ge(submittedAfter != null, ExamAttempt::getSubmittedAt, submittedAfter));
    }

    /**
     * 单场考试用时（秒）：开始→交卷，封顶蓝图时长
     */
    private long examDurationSeconds(ExamAttempt attempt) {
        if (attempt.getSubmittedAt() == null || attempt.getStartedAt() == null) {
            return 0;
        }
        long seconds = Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).getSeconds();
        ExamBlueprint blueprint = attempt.getBlueprintId() == null ? null
            : blueprintMapper.selectById(attempt.getBlueprintId());
        long capSeconds = blueprint == null || blueprint.getDuration() == null
            ? 20 * 60L : blueprint.getDuration() * 60L;
        return Math.max(0, Math.min(seconds, capSeconds));
    }

    /**
     * 连续天数：今日有记录从今日起算，否则从昨日起算，向前逐日递减
     */
    private int calcStreakDays(Set<LocalDate> activeDays, LocalDate today) {
        LocalDate cursor = today;
        if (!activeDays.contains(cursor)) {
            cursor = cursor.minusDays(1);
        }
        int streak = 0;
        while (activeDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    /**
     * 正确率（百分比取整）
     */
    private int accuracy(int correct, int answered) {
        return answered == 0 ? 0 : (int) Math.round(correct * 100.0 / answered);
    }

    /**
     * 两个可空时间的较大者
     */
    private LocalDateTime maxOf(LocalDateTime a, LocalDateTime b) {
        if (a == null) {
            return b;
        }
        return b == null || a.isAfter(b) ? a : b;
    }
}

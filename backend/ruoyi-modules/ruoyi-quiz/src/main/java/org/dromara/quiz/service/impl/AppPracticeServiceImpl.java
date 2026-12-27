package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseBank;
import org.dromara.quiz.domain.DailyChallenge;
import org.dromara.quiz.domain.Favorite;
import org.dromara.quiz.domain.PracticeAnswer;
import org.dromara.quiz.domain.PracticeSession;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.Chapter;
import org.dromara.quiz.domain.WrongBook;
import org.dromara.quiz.domain.bo.AppPracticeAnswerBo;
import org.dromara.quiz.domain.bo.AppPracticeStartBo;
import org.dromara.quiz.domain.vo.AppAnsweredVo;
import org.dromara.quiz.domain.vo.AppChapterVo;
import org.dromara.quiz.domain.vo.AppPracticeAnswerVo;
import org.dromara.quiz.domain.vo.AppPracticeFinishedVo;
import org.dromara.quiz.domain.vo.AppPracticeSessionVo;
import org.dromara.quiz.domain.vo.AppQuestionVo;
import org.dromara.quiz.mapper.CourseBankMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.ChapterMapper;
import org.dromara.quiz.mapper.DailyChallengeMapper;
import org.dromara.quiz.mapper.FavoriteMapper;
import org.dromara.quiz.mapper.PracticeAnswerMapper;
import org.dromara.quiz.mapper.PracticeSessionMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.mapper.WrongBookMapper;
import org.dromara.quiz.service.IAppPracticeService;
import org.dromara.quiz.service.IAppWrongBookService;
import org.dromara.quiz.service.IEnrollmentService;
import org.dromara.quiz.utils.QuestionJsonUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 小程序端练习Service实现
 * <p>
 * 会话题目集合存 Redis（30 天），支持断点续答（FR-D11）；
 * 作答即时判分（FR-F04），答错自动入错题本（FR-G01），错题重练答对自动标记掌握（FR-G04）。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppPracticeServiceImpl implements IAppPracticeService {

    /**
     * 练习会话题目快照 Redis key 前缀：quiz:app:practice:qs:{sessionId} -> 题目 id 列表
     */
    public static final String QUESTION_KEY_PREFIX = "quiz:app:practice:qs:";

    /**
     * 题目快照有效期
     */
    private static final Duration QUESTION_TTL = Duration.ofDays(30);

    /**
     * 随机练习默认抽题数
     */
    private static final int DEFAULT_RANDOM_COUNT = 20;

    private final CourseMapper courseMapper;
    private final CourseBankMapper courseBankMapper;
    private final DailyChallengeMapper dailyChallengeMapper;
    private final QuestionMapper questionMapper;
    private final ChapterMapper chapterMapper;
    private final PracticeSessionMapper sessionMapper;
    private final PracticeAnswerMapper answerMapper;
    private final WrongBookMapper wrongBookMapper;
    private final FavoriteMapper favoriteMapper;
    private final IEnrollmentService enrollmentService;
    private final IAppWrongBookService wrongBookService;

    @Override
    public List<AppChapterVo> chapters(Long courseId) {
        List<Long> bankIds = courseBankMapper.selectList(
                Wrappers.lambdaQuery(CourseBank.class).eq(CourseBank::getCourseId, courseId))
            .stream().map(CourseBank::getBankId).distinct().toList();
        if (bankIds.isEmpty()) {
            return List.of();
        }
        // 课程绑定题库的章节
        List<Chapter> chapters = chapterMapper.selectList(Wrappers.lambdaQuery(Chapter.class)
            .in(Chapter::getBankId, bankIds)
            .orderByAsc(Chapter::getSort));
        if (chapters.isEmpty()) {
            return List.of();
        }
        // 各章节在架题目数（仅统计有题的章节）
        List<Question> questions = questionMapper.selectList(Wrappers.lambdaQuery(Question.class)
            .select(Question::getChapterId)
            .eq(Question::getStatus, "PUBLISHED")
            .in(Question::getBankId, bankIds)
            .isNotNull(Question::getChapterId));
        Map<Long, Long> countByChapter = questions.stream()
            .collect(Collectors.groupingBy(Question::getChapterId, Collectors.counting()));
        return chapters.stream()
            .filter(ch -> countByChapter.containsKey(ch.getId()))
            .map(ch -> {
                AppChapterVo vo = new AppChapterVo();
                vo.setId(ch.getId());
                vo.setBankId(ch.getBankId());
                vo.setName(ch.getName());
                vo.setSort(ch.getSort());
                vo.setQuestionCount(countByChapter.get(ch.getId()));
                return vo;
            }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppPracticeSessionVo start(Long userId, AppPracticeStartBo bo) {
        Course course = courseMapper.selectById(bo.getCourseId());
        if (course == null || !"ON".equals(course.getStatus())) {
            throw new ServiceException("课程不存在或已下架");
        }
        // 授权校验：未开通仅允许试做 trial_question_count 题（每日一练为免费引流，题组不截断）
        if (!"DAILY".equals(bo.getMode()) && !enrollmentService.isActive(userId, bo.getCourseId())) {
            int trial = course.getTrialQuestionCount() == null ? 0 : course.getTrialQuestionCount();
            if (trial <= 0) {
                throw new ServiceException("请先开通课程后再练习");
            }
            bo.setCount(Math.min(bo.getCount() == null ? trial : bo.getCount(), trial));
        }
        // 课程绑定题库范围（防止越权练习未绑定题库）
        List<Long> bankIds = courseBankMapper.selectList(
                Wrappers.lambdaQuery(CourseBank.class).eq(CourseBank::getCourseId, bo.getCourseId()))
            .stream().map(CourseBank::getBankId).distinct().toList();
        if (bankIds.isEmpty()) {
            throw new ServiceException("课程未绑定题库");
        }
        if (bo.getBankId() != null && !bankIds.contains(bo.getBankId())) {
            throw new ServiceException("题库与课程不匹配");
        }
        if ("CHAPTER".equals(bo.getMode()) && bo.getChapterId() == null) {
            throw new ServiceException("章节练习需指定章节");
        }

        List<Long> questionIds = resolveQuestionIds(userId, bo, bankIds);
        if (questionIds.isEmpty()) {
            throw new ServiceException("暂无可练习的题目");
        }

        PracticeSession session = new PracticeSession();
        session.setUserId(userId);
        session.setCourseId(bo.getCourseId());
        session.setBankId(bo.getBankId());
        session.setChapterId(bo.getChapterId());
        session.setMode(bo.getMode());
        session.setStatus("IN_PROGRESS");
        session.setTotal(questionIds.size());
        session.setCorrect(0);
        session.setStartedAt(LocalDateTime.now());
        sessionMapper.insert(session);

        // 题目快照入 Redis（断点续答）。
        // 注意：List.of()/stream().toList() 产生的是 final 的 ImmutableCollections$ListN，
        // Redisson 的 DefaultTyping.NON_FINAL 策略对 final 类型不写外层类型 id，读取时会反序列化失败；
        // 必须换成非 final 的 ArrayList 保证类型 id 读写对称。
        RedisUtils.setCacheObject(QUESTION_KEY_PREFIX + session.getId(), new ArrayList<>(questionIds), QUESTION_TTL);
        log.info("练习会话创建：user={}, session={}, course={}, mode={}, size={}",
            userId, session.getId(), bo.getCourseId(), bo.getMode(), questionIds.size());
        return detail(userId, session.getId());
    }

    @Override
    public AppPracticeSessionVo detail(Long userId, Long sessionId) {
        PracticeSession session = getSession(userId, sessionId);
        List<AppAnsweredVo> answers = loadAnswers(sessionId);
        List<Long> questionIds = RedisUtils.getCacheObject(QUESTION_KEY_PREFIX + sessionId);
        if (questionIds == null || questionIds.isEmpty()) {
            // 快照过期：会话进度可看，题目无法回放，需重新开始
            return buildSessionVo(session, List.of(), answers);
        }
        Map<Long, Question> questionMap = questionMapper.selectBatchIds(questionIds).stream()
            .collect(Collectors.toMap(Question::getId, Function.identity()));
        List<Question> questions = questionIds.stream().map(questionMap::get).filter(Objects::nonNull).toList();
        return buildSessionVo(session, questions, answers);
    }

    @Override
    public AppPracticeSessionVo last(Long userId, Long courseId) {
        PracticeSession session = sessionMapper.selectOne(Wrappers.lambdaQuery(PracticeSession.class)
            .eq(PracticeSession::getUserId, userId)
            .eq(PracticeSession::getCourseId, courseId)
            .eq(PracticeSession::getStatus, "IN_PROGRESS")
            .orderByDesc(PracticeSession::getId)
            .last("limit 1"));
        return session == null ? null : detail(userId, session.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppPracticeAnswerVo answer(Long userId, Long sessionId, AppPracticeAnswerBo bo) {
        PracticeSession session = getSession(userId, sessionId);
        if (!"IN_PROGRESS".equals(session.getStatus())) {
            throw new ServiceException("练习已结束，无法继续作答");
        }
        List<Long> questionIds = RedisUtils.getCacheObject(QUESTION_KEY_PREFIX + sessionId);
        if (questionIds == null || !questionIds.contains(bo.getQuestionId())) {
            throw new ServiceException("题目不在本次练习范围内");
        }
        Question question = questionMapper.selectById(bo.getQuestionId());
        if (question == null || !"PUBLISHED".equals(question.getStatus())) {
            throw new ServiceException("题目不存在或已下架");
        }

        // 判分（多选全对才得分）
        List<String> userAnswer = bo.getUserAnswer() == null ? List.of() : bo.getUserAnswer();
        List<String> correctAnswer = QuestionJsonUtils.parseAnswer(question.getAnswerJson());
        boolean correct = QuestionJsonUtils.judge(correctAnswer, userAnswer);

        // 作答明细 upsert（uk_session_question，重答覆盖）
        PracticeAnswer existing = answerMapper.selectOne(Wrappers.lambdaQuery(PracticeAnswer.class)
            .eq(PracticeAnswer::getSessionId, sessionId)
            .eq(PracticeAnswer::getQuestionId, bo.getQuestionId()));
        if (existing == null) {
            PracticeAnswer answer = new PracticeAnswer();
            answer.setSessionId(sessionId);
            answer.setQuestionId(bo.getQuestionId());
            answer.setUserAnswer(JsonUtils.toJsonString(userAnswer));
            answer.setIsCorrect(correct ? 1 : 0);
            answer.setDurationMs(bo.getDurationMs() == null ? 0 : bo.getDurationMs());
            answer.setAnsweredAt(LocalDateTime.now());
            answerMapper.insert(answer);
        } else {
            answerMapper.update(null, Wrappers.lambdaUpdate(PracticeAnswer.class)
                .set(PracticeAnswer::getUserAnswer, JsonUtils.toJsonString(userAnswer))
                .set(PracticeAnswer::getIsCorrect, correct ? 1 : 0)
                .set(PracticeAnswer::getDurationMs, bo.getDurationMs() == null ? 0 : bo.getDurationMs())
                .set(PracticeAnswer::getAnsweredAt, LocalDateTime.now())
                .eq(PracticeAnswer::getId, existing.getId()));
        }

        // 错题本联动：答错收录；错题重练答对自动标记掌握
        if (!correct) {
            wrongBookService.recordWrong(userId, session.getCourseId(), bo.getQuestionId());
        } else if ("WRONG".equals(session.getMode())) {
            wrongBookService.markMastered(userId, session.getCourseId(), bo.getQuestionId());
        }

        // 会话进度回写
        int answeredCount = Math.toIntExact(answerMapper.selectCount(
            Wrappers.lambdaQuery(PracticeAnswer.class).eq(PracticeAnswer::getSessionId, sessionId)));
        int correctCount = Math.toIntExact(answerMapper.selectCount(
            Wrappers.lambdaQuery(PracticeAnswer.class)
                .eq(PracticeAnswer::getSessionId, sessionId)
                .eq(PracticeAnswer::getIsCorrect, 1)));
        sessionMapper.update(null, Wrappers.lambdaUpdate(PracticeSession.class)
            .set(PracticeSession::getCorrect, correctCount)
            .eq(PracticeSession::getId, sessionId));

        AppPracticeAnswerVo vo = new AppPracticeAnswerVo();
        vo.setQuestionId(bo.getQuestionId());
        vo.setUserAnswer(userAnswer);
        vo.setCorrectAnswer(correctAnswer);
        vo.setCorrect(correct);
        vo.setAnalysis(question.getAnalysis());
        vo.setAnalysisImages(QuestionJsonUtils.parseImages(question.getAnalysisImages()));
        vo.setTotal(session.getTotal());
        vo.setAnsweredCount(answeredCount);
        vo.setCorrectCount(correctCount);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppPracticeFinishedVo finish(Long userId, Long sessionId) {
        PracticeSession session = getSession(userId, sessionId);
        int answeredCount = Math.toIntExact(answerMapper.selectCount(
            Wrappers.lambdaQuery(PracticeAnswer.class).eq(PracticeAnswer::getSessionId, sessionId)));
        int correctCount = Math.toIntExact(answerMapper.selectCount(
            Wrappers.lambdaQuery(PracticeAnswer.class)
                .eq(PracticeAnswer::getSessionId, sessionId)
                .eq(PracticeAnswer::getIsCorrect, 1)));
        if ("IN_PROGRESS".equals(session.getStatus())) {
            sessionMapper.update(null, Wrappers.lambdaUpdate(PracticeSession.class)
                .set(PracticeSession::getStatus, "FINISHED")
                .set(PracticeSession::getFinishedAt, LocalDateTime.now())
                .set(PracticeSession::getCorrect, correctCount)
                .eq(PracticeSession::getId, sessionId));
        }
        AppPracticeFinishedVo vo = new AppPracticeFinishedVo();
        vo.setSessionId(sessionId);
        vo.setStatus("FINISHED");
        vo.setTotal(session.getTotal());
        vo.setAnsweredCount(answeredCount);
        vo.setCorrectCount(correctCount);
        vo.setWrongCount(Math.max(answeredCount - correctCount, 0));
        vo.setAccuracy(answeredCount == 0 ? 0 : (int) Math.round(correctCount * 100.0 / answeredCount));
        vo.setDurationSeconds(Duration.between(session.getStartedAt(), LocalDateTime.now()).getSeconds());
        return vo;
    }

    /**
     * 按模式选题（全部限定在课程绑定题库内的 PUBLISHED 题）
     */
    private List<Long> resolveQuestionIds(Long userId, AppPracticeStartBo bo, List<Long> bankIds) {
        return switch (bo.getMode()) {
            case "SEQUENCE", "CHAPTER" -> resolveByOrder(bo, bankIds);
            case "RANDOM" -> resolveRandom(bo, bankIds);
            case "WRONG" -> resolveFromWrongBook(userId, bo, bankIds);
            case "FAVORITE" -> resolveFromFavorite(userId, bo, bankIds);
            case "DAILY" -> resolveFromDailyChallenge(bo, bankIds);
            default -> throw new ServiceException("不支持的练习模式：" + bo.getMode());
        };
    }

    /**
     * 顺序/章节练习：按题目 id 升序（记录进度、下次继续）
     */
    private List<Long> resolveByOrder(AppPracticeStartBo bo, List<Long> bankIds) {
        LambdaQueryWrapper<Question> lqw = Wrappers.lambdaQuery(Question.class)
            .select(Question::getId)
            .eq(Question::getStatus, "PUBLISHED")
            .in(Question::getBankId, bankIds)
            .eq(bo.getBankId() != null, Question::getBankId, bo.getBankId())
            .eq(bo.getChapterId() != null, Question::getChapterId, bo.getChapterId())
            .orderByAsc(Question::getId);
        if (bo.getCount() != null && bo.getCount() > 0) {
            lqw.last("limit " + bo.getCount());
        }
        return questionMapper.selectObjs(lqw).stream().map(o -> (Long) o).toList();
    }

    /**
     * 随机练习：全量取 id 后乱序截取
     */
    private List<Long> resolveRandom(AppPracticeStartBo bo, List<Long> bankIds) {
        List<Long> allIds = questionMapper.selectObjs(Wrappers.lambdaQuery(Question.class)
                .select(Question::getId)
                .eq(Question::getStatus, "PUBLISHED")
                .in(Question::getBankId, bankIds)
                .eq(bo.getBankId() != null, Question::getBankId, bo.getBankId())
                .eq(bo.getChapterId() != null, Question::getChapterId, bo.getChapterId()))
            .stream().map(o -> (Long) o).toList();
        Collections.shuffle(allIds);
        int count = bo.getCount() == null ? DEFAULT_RANDOM_COUNT : bo.getCount();
        return allIds.subList(0, Math.min(count, allIds.size()));
    }

    /**
     * 错题重练：未掌握的错题（最近答错优先）
     */
    private List<Long> resolveFromWrongBook(Long userId, AppPracticeStartBo bo, List<Long> bankIds) {
        List<WrongBook> books = wrongBookMapper.selectList(Wrappers.lambdaQuery(WrongBook.class)
            .eq(WrongBook::getUserId, userId)
            .eq(WrongBook::getCourseId, bo.getCourseId())
            .eq(WrongBook::getMastered, 0)
            .eq(WrongBook::getRemoved, 0)
            .orderByDesc(WrongBook::getLastWrongAt));
        return filterAvailable(books.stream().map(WrongBook::getQuestionId).toList(), bankIds, bo.getCount());
    }

    /**
     * 收藏练习：收藏的题目
     */
    private List<Long> resolveFromFavorite(Long userId, AppPracticeStartBo bo, List<Long> bankIds) {
        List<Favorite> favorites = favoriteMapper.selectList(Wrappers.lambdaQuery(Favorite.class)
            .eq(Favorite::getUserId, userId)
            .orderByDesc(Favorite::getCreatedAt));
        return filterAvailable(favorites.stream().map(Favorite::getQuestionId).toList(), bankIds, bo.getCount());
    }

    /**
     * 每日一练：运营配置的当日固定题组（引流功能，不做授权截断）
     */
    private List<Long> resolveFromDailyChallenge(AppPracticeStartBo bo, List<Long> bankIds) {
        DailyChallenge challenge = dailyChallengeMapper.selectOne(Wrappers.lambdaQuery(DailyChallenge.class)
            .eq(DailyChallenge::getChallengeDate, LocalDate.now())
            .eq(DailyChallenge::getCourseId, bo.getCourseId())
            .last("limit 1"));
        if (challenge == null) {
            throw new ServiceException("今日暂无该课程的每日一练");
        }
        List<Long> ids = JsonUtils.parseArray(challenge.getQuestionIds(), Long.class);
        // 题目仍须在课程绑定题库内在架（运营改绑题库/下架题目后自动过滤）
        return filterAvailable(ids, bankIds, null);
    }

    /**
     * 过滤出课程题库内仍在架的题目（可选数量截断）
     */
    private List<Long> filterAvailable(List<Long> questionIds, List<Long> bankIds, Integer count) {
        if (questionIds.isEmpty()) {
            return List.of();
        }
        List<Long> available = questionMapper.selectObjs(Wrappers.lambdaQuery(Question.class)
                .select(Question::getId)
                .in(Question::getId, questionIds)
                .eq(Question::getStatus, "PUBLISHED")
                .in(Question::getBankId, bankIds))
            .stream().map(o -> (Long) o).toList();
        List<Long> ordered = questionIds.stream().filter(available::contains).toList();
        return (count != null && count > 0) ? ordered.subList(0, Math.min(count, ordered.size())) : ordered;
    }

    /**
     * 归属校验并读取会话
     */
    private PracticeSession getSession(Long userId, Long sessionId) {
        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new ServiceException("练习会话不存在");
        }
        return session;
    }

    /**
     * 会话视图组装（题目 + 已答）
     */
    private AppPracticeSessionVo buildSessionVo(PracticeSession session, List<Question> questions,
                                                List<AppAnsweredVo> answers) {
        AppPracticeSessionVo vo = new AppPracticeSessionVo();
        vo.setId(session.getId());
        vo.setCourseId(session.getCourseId());
        vo.setBankId(session.getBankId());
        vo.setChapterId(session.getChapterId());
        vo.setMode(session.getMode());
        vo.setStatus(session.getStatus());
        vo.setTotal(session.getTotal());
        vo.setAnsweredCount(answers.size());
        vo.setCorrectCount((int) answers.stream().filter(AppAnsweredVo::getCorrect).count());
        vo.setStartedAt(session.getStartedAt());
        vo.setQuestions(questions.stream().map(this::toQuestionVo).toList());
        vo.setAnswers(answers);
        return vo;
    }

    /**
     * 已作答记录（断点回显）
     */
    private List<AppAnsweredVo> loadAnswers(Long sessionId) {
        return answerMapper.selectList(Wrappers.lambdaQuery(PracticeAnswer.class)
                .eq(PracticeAnswer::getSessionId, sessionId)
                .orderByAsc(PracticeAnswer::getId))
            .stream()
            .map(a -> {
                AppAnsweredVo vo = new AppAnsweredVo();
                vo.setQuestionId(a.getQuestionId());
                vo.setUserAnswer(QuestionJsonUtils.parseAnswer(a.getUserAnswer()));
                vo.setCorrect(Integer.valueOf(1).equals(a.getIsCorrect()));
                return vo;
            }).toList();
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

package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseBank;
import org.dromara.quiz.domain.ExamAnswer;
import org.dromara.quiz.domain.ExamAttempt;
import org.dromara.quiz.domain.ExamBlueprint;
import org.dromara.quiz.domain.ExamPaper;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.bo.AppExamAnswerBo;
import org.dromara.quiz.domain.model.ExamPaperSnapshot;
import org.dromara.quiz.domain.model.ExamRule;
import org.dromara.quiz.domain.vo.AppAnsweredVo;
import org.dromara.quiz.domain.vo.AppExamAttemptVo;
import org.dromara.quiz.domain.vo.AppExamBlueprintVo;
import org.dromara.quiz.domain.vo.AppExamReportVo;
import org.dromara.quiz.domain.vo.AppQuestionVo;
import org.dromara.quiz.mapper.CourseBankMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.ExamAnswerMapper;
import org.dromara.quiz.mapper.ExamAttemptMapper;
import org.dromara.quiz.mapper.ExamBlueprintMapper;
import org.dromara.quiz.mapper.ExamPaperMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.service.IAppExamService;
import org.dromara.quiz.service.IAppWrongBookService;
import org.dromara.quiz.service.IEnrollmentService;
import org.dromara.quiz.utils.QuestionJsonUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 小程序端模拟考试Service实现
 * <p>
 * 开考时按蓝图随机组卷并把题目（含答案/解析/分值）冻结进 exam_paper.snapshot_json（FR-E05）；
 * 限时以服务器时间为准（FR-E06），进入考试页发现超时自动交卷（FR-E15 断线恢复）；
 * 交卷统一判分（FR-E09，多选全对才得分），错题入本（FR-E12）。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppExamServiceImpl implements IAppExamService {

    private final CourseMapper courseMapper;
    private final CourseBankMapper courseBankMapper;
    private final QuestionMapper questionMapper;
    private final ExamBlueprintMapper blueprintMapper;
    private final ExamPaperMapper paperMapper;
    private final ExamAttemptMapper attemptMapper;
    private final ExamAnswerMapper examAnswerMapper;
    private final IEnrollmentService enrollmentService;
    private final IAppWrongBookService wrongBookService;

    @Override
    public List<AppExamBlueprintVo> blueprints(Long userId, Long courseId) {
        List<ExamBlueprint> blueprints = blueprintMapper.selectList(Wrappers.lambdaQuery(ExamBlueprint.class)
            .eq(ExamBlueprint::getCourseId, courseId)
            .eq(ExamBlueprint::getStatus, "ON")
            .orderByAsc(ExamBlueprint::getId));
        if (blueprints.isEmpty()) {
            return List.of();
        }
        // 当前学员的考试统计（次数/最好/最近）
        Map<Long, List<ExamAttempt>> attemptsByBlueprint = attemptMapper.selectList(
                Wrappers.lambdaQuery(ExamAttempt.class)
                    .eq(ExamAttempt::getUserId, userId)
                    .eq(ExamAttempt::getCourseId, courseId))
            .stream()
            .filter(a -> !"IN_PROGRESS".equals(a.getStatus()))
            .collect(Collectors.groupingBy(ExamAttempt::getBlueprintId));
        return blueprints.stream().map(bp -> {
            AppExamBlueprintVo vo = new AppExamBlueprintVo();
            vo.setId(bp.getId());
            vo.setCourseId(bp.getCourseId());
            vo.setName(bp.getName());
            vo.setDuration(bp.getDuration());
            vo.setTotalScore(bp.getTotalScore());
            vo.setPassScore(bp.getPassScore());
            List<ExamRule> rules = parseRules(bp.getRulesJson());
            vo.setRules(rules.stream().map(r -> {
                AppExamBlueprintVo.RuleVo ruleVo = new AppExamBlueprintVo.RuleVo();
                ruleVo.setType(r.getType());
                ruleVo.setQuestionCount(r.getQuestionCount());
                ruleVo.setScorePerQuestion(r.getScorePerQuestion());
                return ruleVo;
            }).toList());
            List<ExamAttempt> attempts = attemptsByBlueprint.getOrDefault(bp.getId(), List.of());
            vo.setAttemptCount(attempts.size());
            vo.setBestScore(attempts.stream().map(ExamAttempt::getScore)
                .filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null));
            attempts.stream()
                .filter(a -> a.getSubmittedAt() != null)
                .max(Comparator.comparing(ExamAttempt::getSubmittedAt))
                .ifPresent(last -> {
                    vo.setLastScore(last.getScore());
                    vo.setLastAttemptAt(last.getSubmittedAt());
                });
            return vo;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppExamAttemptVo start(Long userId, Long blueprintId) {
        ExamBlueprint blueprint = blueprintMapper.selectById(blueprintId);
        if (blueprint == null || !"ON".equals(blueprint.getStatus())) {
            throw new ServiceException("考试不存在或已停用");
        }
        Course course = courseMapper.selectById(blueprint.getCourseId());
        if (course == null || !"ON".equals(course.getStatus())) {
            throw new ServiceException("课程不存在或已下架");
        }
        if (!enrollmentService.isActive(userId, blueprint.getCourseId())) {
            throw new ServiceException("请先开通课程后再参加考试");
        }
        // 断线恢复：已有进行中的考试直接返回
        ExamAttempt existing = attemptMapper.selectOne(Wrappers.lambdaQuery(ExamAttempt.class)
            .eq(ExamAttempt::getUserId, userId)
            .eq(ExamAttempt::getBlueprintId, blueprintId)
            .eq(ExamAttempt::getStatus, "IN_PROGRESS")
            .orderByDesc(ExamAttempt::getId)
            .last("limit 1"));
        if (existing != null) {
            return attemptDetail(userId, existing.getId());
        }

        // 随机组卷并冻结题目快照
        ExamPaperSnapshot snapshot = assemblePaper(blueprint);
        int totalScore = snapshot.getQuestions().stream()
            .mapToInt(ExamPaperSnapshot.ExamPaperQuestionSnapshot::getScore).sum();

        ExamPaper paper = new ExamPaper();
        paper.setBlueprintId(blueprint.getId());
        paper.setCourseId(blueprint.getCourseId());
        paper.setTitle(blueprint.getName());
        paper.setPaperType("RANDOM");
        paper.setSnapshotJson(JsonUtils.toJsonString(snapshot));
        paperMapper.insert(paper);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setPaperId(paper.getId());
        attempt.setBlueprintId(blueprint.getId());
        attempt.setCourseId(blueprint.getCourseId());
        attempt.setUserId(userId);
        attempt.setStatus("IN_PROGRESS");
        attempt.setTotalScore(totalScore);
        attempt.setStartedAt(LocalDateTime.now());
        attempt.setDeadlineAt(LocalDateTime.now().plusMinutes(blueprint.getDuration()));
        attemptMapper.insert(attempt);

        log.info("考试开考：user={}, attempt={}, blueprint={}, paper={}, score={}",
            userId, attempt.getId(), blueprint.getId(), paper.getId(), totalScore);
        return attemptDetail(userId, attempt.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppExamAttemptVo attemptDetail(Long userId, Long attemptId) {
        ExamAttempt attempt = getAttempt(userId, attemptId);
        ExamPaperSnapshot snapshot = loadSnapshot(attempt);
        if ("IN_PROGRESS".equals(attempt.getStatus())) {
            // 超时自动交卷（FR-E15：断线后回来仍以服务器时间为准）
            if (LocalDateTime.now().isAfter(attempt.getDeadlineAt())) {
                log.info("考试超时自动交卷：user={}, attempt={}", userId, attemptId);
                submitAttempt(userId, attempt, snapshot);
            }
        }
        return buildAttemptVo(attempt, snapshot);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAnswer(Long userId, Long attemptId, AppExamAnswerBo bo) {
        ExamAttempt attempt = getAttempt(userId, attemptId);
        if (!"IN_PROGRESS".equals(attempt.getStatus())) {
            throw new ServiceException("考试已交卷，无法继续作答");
        }
        if (LocalDateTime.now().isAfter(attempt.getDeadlineAt())) {
            throw new ServiceException("考试时间已到");
        }
        ExamPaperSnapshot snapshot = loadSnapshot(attempt);
        if (snapshot.getQuestions().stream().noneMatch(q -> q.getId().equals(bo.getQuestionId()))) {
            throw new ServiceException("题目不在本次试卷范围内");
        }
        List<String> userAnswer = bo.getUserAnswer() == null ? List.of() : bo.getUserAnswer();
        ExamAnswer existing = examAnswerMapper.selectOne(Wrappers.lambdaQuery(ExamAnswer.class)
            .eq(ExamAnswer::getAttemptId, attemptId)
            .eq(ExamAnswer::getQuestionId, bo.getQuestionId()));
        if (existing == null) {
            ExamAnswer answer = new ExamAnswer();
            answer.setAttemptId(attemptId);
            answer.setQuestionId(bo.getQuestionId());
            answer.setUserAnswer(JsonUtils.toJsonString(userAnswer));
            answer.setScore(0);
            answer.setIsCorrect(0);
            answer.setAnsweredAt(LocalDateTime.now());
            examAnswerMapper.insert(answer);
        } else {
            examAnswerMapper.update(null, Wrappers.lambdaUpdate(ExamAnswer.class)
                .set(ExamAnswer::getUserAnswer, JsonUtils.toJsonString(userAnswer))
                .set(ExamAnswer::getAnsweredAt, LocalDateTime.now())
                .eq(ExamAnswer::getId, existing.getId()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppExamReportVo submit(Long userId, Long attemptId) {
        ExamAttempt attempt = getAttempt(userId, attemptId);
        ExamPaperSnapshot snapshot = loadSnapshot(attempt);
        if (!"IN_PROGRESS".equals(attempt.getStatus())) {
            // 幂等：已交卷直接返回报告
            return buildReport(attempt, snapshot);
        }
        return submitAttempt(userId, attempt, snapshot);
    }

    @Override
    public AppExamReportVo report(Long userId, Long attemptId) {
        ExamAttempt attempt = getAttempt(userId, attemptId);
        if ("IN_PROGRESS".equals(attempt.getStatus())) {
            throw new ServiceException("考试尚未交卷，暂不能查看成绩报告");
        }
        return buildReport(attempt, loadSnapshot(attempt));
    }

    @Override
    public List<AppExamAttemptVo> attempts(Long userId, Long courseId) {
        List<ExamAttempt> attempts = attemptMapper.selectList(Wrappers.lambdaQuery(ExamAttempt.class)
            .eq(ExamAttempt::getUserId, userId)
            .eq(courseId != null, ExamAttempt::getCourseId, courseId)
            .orderByDesc(ExamAttempt::getId));
        if (attempts.isEmpty()) {
            return List.of();
        }
        Map<Long, String> blueprintNames = blueprintMapper.selectBatchIds(
                attempts.stream().map(ExamAttempt::getBlueprintId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(ExamBlueprint::getId, ExamBlueprint::getName, (a, b) -> a));
        return attempts.stream()
            .map(a -> buildAttemptVo(a, null))
            .peek(vo -> vo.setBlueprintName(blueprintNames.get(vo.getBlueprintId())))
            .toList();
    }

    /**
     * 交卷核心逻辑：统一判分、错题入本、成绩落库（多选全对才得分）
     */
    private AppExamReportVo submitAttempt(Long userId, ExamAttempt attempt, ExamPaperSnapshot snapshot) {
        List<ExamAnswer> answers = examAnswerMapper.selectList(Wrappers.lambdaQuery(ExamAnswer.class)
            .eq(ExamAnswer::getAttemptId, attempt.getId()));
        Map<Long, ExamAnswer> answerMap = answers.stream()
            .collect(Collectors.toMap(ExamAnswer::getQuestionId, Function.identity()));

        int score = 0;
        int correctCount = 0;
        int answeredCount = 0;
        for (ExamPaperSnapshot.ExamPaperQuestionSnapshot q : snapshot.getQuestions()) {
            ExamAnswer answer = answerMap.get(q.getId());
            List<String> userAnswer = answer == null || answer.getUserAnswer() == null
                ? null : QuestionJsonUtils.parseAnswer(answer.getUserAnswer());
            boolean correct = QuestionJsonUtils.judge(q.getAnswer(), userAnswer);
            int questionScore = correct ? q.getScore() : 0;
            if (userAnswer != null) {
                answeredCount++;
            }
            if (correct) {
                correctCount++;
                score += questionScore;
            } else {
                // 答错/未答均入错题本（FR-E12）
                wrongBookService.recordWrong(userId, attempt.getCourseId(), q.getId());
            }
            // 逐题写回判分结果与答案快照
            if (answer == null) {
                ExamAnswer insert = new ExamAnswer();
                insert.setAttemptId(attempt.getId());
                insert.setQuestionId(q.getId());
                insert.setUserAnswer(null);
                insert.setAnswerSnapshot(JsonUtils.toJsonString(q.getAnswer()));
                insert.setScore(questionScore);
                insert.setIsCorrect(correct ? 1 : 0);
                insert.setAnsweredAt(LocalDateTime.now());
                examAnswerMapper.insert(insert);
            } else {
                examAnswerMapper.update(null, Wrappers.lambdaUpdate(ExamAnswer.class)
                    .set(ExamAnswer::getAnswerSnapshot, JsonUtils.toJsonString(q.getAnswer()))
                    .set(ExamAnswer::getScore, questionScore)
                    .set(ExamAnswer::getIsCorrect, correct ? 1 : 0)
                    .eq(ExamAnswer::getId, answer.getId()));
            }
        }

        ExamBlueprint blueprint = blueprintMapper.selectById(attempt.getBlueprintId());
        int passScore = blueprint == null ? 0 : blueprint.getPassScore();
        boolean overtime = LocalDateTime.now().isAfter(attempt.getDeadlineAt());
        String status = overtime ? "AUTO_SUBMITTED" : "SUBMITTED";
        int passedFlag = score >= passScore ? 1 : 0;

        attemptMapper.update(null, Wrappers.lambdaUpdate(ExamAttempt.class)
            .set(ExamAttempt::getStatus, status)
            .set(ExamAttempt::getScore, score)
            .set(ExamAttempt::getPassed, passedFlag)
            .set(ExamAttempt::getSubmittedAt, LocalDateTime.now())
            .eq(ExamAttempt::getId, attempt.getId()));
        attempt.setStatus(status);
        attempt.setScore(score);
        attempt.setPassed(passedFlag);
        attempt.setSubmittedAt(LocalDateTime.now());

        log.info("考试交卷：user={}, attempt={}, score={}, pass={}, answered={}/{}",
            userId, attempt.getId(), score, passedFlag == 1, answeredCount, snapshot.getQuestions().size());
        return buildReport(attempt, snapshot);
    }

    /**
     * 按蓝图规则随机组卷（校验题量充足）并生成题目快照
     */
    private ExamPaperSnapshot assemblePaper(ExamBlueprint blueprint) {
        List<Long> bankIds = courseBankMapper.selectList(
                Wrappers.lambdaQuery(CourseBank.class).eq(CourseBank::getCourseId, blueprint.getCourseId()))
            .stream().map(CourseBank::getBankId).distinct().toList();
        if (bankIds.isEmpty()) {
            throw new ServiceException("课程未绑定题库，无法组卷");
        }
        List<ExamRule> rules = parseRules(blueprint.getRulesJson());
        if (rules.isEmpty()) {
            throw new ServiceException("考试蓝图未配置组卷规则");
        }
        List<ExamPaperSnapshot.ExamPaperQuestionSnapshot> questions = new ArrayList<>();
        for (ExamRule rule : rules) {
            List<Question> pool = questionMapper.selectList(Wrappers.lambdaQuery(Question.class)
                .eq(Question::getStatus, "PUBLISHED")
                .in(Question::getBankId, bankIds)
                .eq(Question::getType, rule.getType()));
            if (pool.size() < rule.getQuestionCount()) {
                throw new ServiceException("题库题量不足，无法组卷：题型 " + rule.getType()
                    + " 需要 " + rule.getQuestionCount() + " 题，实际仅 " + pool.size() + " 题");
            }
            Collections.shuffle(pool);
            for (Question question : pool.subList(0, rule.getQuestionCount())) {
                ExamPaperSnapshot.ExamPaperQuestionSnapshot snapshot = new ExamPaperSnapshot.ExamPaperQuestionSnapshot();
                snapshot.setId(question.getId());
                snapshot.setType(question.getType());
                snapshot.setStem(question.getStem());
                snapshot.setStemImages(QuestionJsonUtils.parseImages(question.getStemImages()));
                snapshot.setOptions(QuestionJsonUtils.parseOptions(question.getOptionsJson()));
                snapshot.setAnswer(QuestionJsonUtils.parseAnswer(question.getAnswerJson()));
                snapshot.setAnalysis(question.getAnalysis());
                snapshot.setAnalysisImages(QuestionJsonUtils.parseImages(question.getAnalysisImages()));
                snapshot.setScore(rule.getScorePerQuestion());
                snapshot.setDifficulty(question.getDifficulty());
                questions.add(snapshot);
            }
        }
        ExamPaperSnapshot paperSnapshot = new ExamPaperSnapshot();
        paperSnapshot.setQuestions(questions);
        return paperSnapshot;
    }

    /**
     * 读取试卷快照（快照丢失则无法判分，提示重考）
     */
    private ExamPaperSnapshot loadSnapshot(ExamAttempt attempt) {
        ExamPaper paper = paperMapper.selectById(attempt.getPaperId());
        if (paper == null || paper.getSnapshotJson() == null) {
            throw new ServiceException("试卷快照不存在");
        }
        ExamPaperSnapshot snapshot = JsonUtils.parseObject(paper.getSnapshotJson(), ExamPaperSnapshot.class);
        if (snapshot == null || snapshot.getQuestions() == null || snapshot.getQuestions().isEmpty()) {
            throw new ServiceException("试卷快照异常");
        }
        return snapshot;
    }

    /**
     * 归属校验并读取考试记录
     */
    private ExamAttempt getAttempt(Long userId, Long attemptId) {
        ExamAttempt attempt = attemptMapper.selectById(attemptId);
        if (attempt == null || !attempt.getUserId().equals(userId)) {
            throw new ServiceException("考试记录不存在");
        }
        return attempt;
    }

    /**
     * 考试记录视图（进行中含题目/已答/剩余时间）
     */
    private AppExamAttemptVo buildAttemptVo(ExamAttempt attempt, ExamPaperSnapshot snapshot) {
        ExamBlueprint blueprint = blueprintMapper.selectById(attempt.getBlueprintId());
        AppExamAttemptVo vo = new AppExamAttemptVo();
        vo.setId(attempt.getId());
        vo.setBlueprintId(attempt.getBlueprintId());
        vo.setPaperId(attempt.getPaperId());
        vo.setCourseId(attempt.getCourseId());
        vo.setBlueprintName(blueprint == null ? null : blueprint.getName());
        vo.setStatus(attempt.getStatus());
        vo.setTotalScore(attempt.getTotalScore());
        vo.setPassScore(blueprint == null ? null : blueprint.getPassScore());
        vo.setDurationMinutes(blueprint == null ? null : blueprint.getDuration());
        vo.setScore(attempt.getScore());
        vo.setPassed(Integer.valueOf(1).equals(attempt.getPassed()));
        vo.setStartedAt(attempt.getStartedAt());
        vo.setDeadlineAt(attempt.getDeadlineAt());
        vo.setSubmittedAt(attempt.getSubmittedAt());
        vo.setSwitchCount(attempt.getSwitchCount() == null ? 0 : attempt.getSwitchCount());
        if ("IN_PROGRESS".equals(attempt.getStatus()) && snapshot != null) {
            vo.setRemainingSeconds(Math.max(
                Duration.between(LocalDateTime.now(), attempt.getDeadlineAt()).getSeconds(), 0));
            vo.setQuestions(snapshot.getQuestions().stream().map(this::toQuestionVo).toList());
            vo.setAnswers(loadAnswers(attempt.getId()));
        }
        return vo;
    }

    /**
     * 成绩报告视图（含逐题解析）
     */
    private AppExamReportVo buildReport(ExamAttempt attempt, ExamPaperSnapshot snapshot) {
        ExamBlueprint blueprint = blueprintMapper.selectById(attempt.getBlueprintId());
        Map<Long, ExamAnswer> answerMap = examAnswerMapper.selectList(
                Wrappers.lambdaQuery(ExamAnswer.class).eq(ExamAnswer::getAttemptId, attempt.getId()))
            .stream()
            .collect(Collectors.toMap(ExamAnswer::getQuestionId, Function.identity()));

        AppExamReportVo vo = new AppExamReportVo();
        vo.setAttemptId(attempt.getId());
        vo.setBlueprintId(attempt.getBlueprintId());
        vo.setBlueprintName(blueprint == null ? null : blueprint.getName());
        vo.setStatus(attempt.getStatus());
        vo.setTotalScore(attempt.getTotalScore());
        vo.setScore(attempt.getScore());
        vo.setPassScore(blueprint == null ? null : blueprint.getPassScore());
        vo.setPassed(Integer.valueOf(1).equals(attempt.getPassed()));

        int total = snapshot.getQuestions().size();
        int correct = 0;
        int answered = 0;
        List<AppExamReportVo.QuestionReportVo> questionReports = new ArrayList<>(total);
        for (ExamPaperSnapshot.ExamPaperQuestionSnapshot q : snapshot.getQuestions()) {
            ExamAnswer answer = answerMap.get(q.getId());
            List<String> userAnswer = answer == null || answer.getUserAnswer() == null
                ? null : QuestionJsonUtils.parseAnswer(answer.getUserAnswer());
            boolean isCorrect = Integer.valueOf(1).equals(answer == null ? null : answer.getIsCorrect());
            if (userAnswer != null) {
                answered++;
            }
            if (isCorrect) {
                correct++;
            }
            AppExamReportVo.QuestionReportVo report = new AppExamReportVo.QuestionReportVo();
            report.setQuestionId(q.getId());
            report.setType(q.getType());
            report.setStem(q.getStem());
            report.setStemImages(q.getStemImages() == null ? List.of() : q.getStemImages());
            report.setOptions(q.getOptions());
            report.setUserAnswer(userAnswer);
            report.setCorrectAnswer(q.getAnswer());
            report.setCorrect(isCorrect);
            report.setScore(answer == null ? 0 : answer.getScore());
            report.setFullScore(q.getScore());
            report.setAnalysis(q.getAnalysis());
            report.setAnalysisImages(q.getAnalysisImages() == null ? List.of() : q.getAnalysisImages());
            questionReports.add(report);
        }
        vo.setQuestionCount(total);
        vo.setAnsweredCount(answered);
        vo.setCorrectCount(correct);
        vo.setWrongCount(total - correct);
        vo.setAccuracy(total == 0 ? 0 : (int) Math.round(correct * 100.0 / total));
        vo.setDurationSeconds(attempt.getSubmittedAt() == null
            ? null : Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).getSeconds());
        vo.setSwitchCount(attempt.getSwitchCount() == null ? 0 : attempt.getSwitchCount());
        vo.setQuestions(questionReports);
        return vo;
    }

    /**
     * 切屏上报（FR-E16 防作弊：仅提示与记录）：进行中才累计，交卷后不再变化
     */
    @Override
    public int reportSwitch(Long userId, Long attemptId) {
        ExamAttempt attempt = attemptMapper.selectById(attemptId);
        if (attempt == null || !userId.equals(attempt.getUserId())) {
            throw new ServiceException("考试记录不存在");
        }
        if (!"IN_PROGRESS".equals(attempt.getStatus())) {
            return attempt.getSwitchCount() == null ? 0 : attempt.getSwitchCount();
        }
        int next = (attempt.getSwitchCount() == null ? 0 : attempt.getSwitchCount()) + 1;
        ExamAttempt update = new ExamAttempt();
        update.setId(attempt.getId());
        update.setSwitchCount(next);
        attemptMapper.updateById(update);
        return next;
    }

    /**
     * 考试已作答记录（回显用户答案，不判分）
     */
    private List<AppAnsweredVo> loadAnswers(Long attemptId) {
        return examAnswerMapper.selectList(Wrappers.lambdaQuery(ExamAnswer.class)
                .eq(ExamAnswer::getAttemptId, attemptId))
            .stream()
            .map(a -> {
                AppAnsweredVo vo = new AppAnsweredVo();
                vo.setQuestionId(a.getQuestionId());
                vo.setUserAnswer(QuestionJsonUtils.parseAnswer(a.getUserAnswer()));
                vo.setCorrect(false);
                return vo;
            }).toList();
    }

    /**
     * 快照题目转学员端视图（不含答案）
     */
    private AppQuestionVo toQuestionVo(ExamPaperSnapshot.ExamPaperQuestionSnapshot q) {
        AppQuestionVo vo = new AppQuestionVo();
        vo.setId(q.getId());
        vo.setBankId(null);
        vo.setChapterId(null);
        vo.setType(q.getType());
        vo.setStem(q.getStem());
        vo.setStemImages(q.getStemImages() == null ? List.of() : q.getStemImages());
        vo.setDifficulty(q.getDifficulty());
        vo.setOptions(q.getOptions() == null ? List.of() : q.getOptions());
        return vo;
    }

    /**
     * 解析蓝图规则
     */
    private List<ExamRule> parseRules(String rulesJson) {
        List<ExamRule> rules = JsonUtils.parseArray(rulesJson, ExamRule.class);
        return rules == null ? List.of() : rules;
    }
}

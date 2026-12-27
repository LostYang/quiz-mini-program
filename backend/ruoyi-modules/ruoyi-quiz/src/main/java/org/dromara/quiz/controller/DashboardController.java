package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.AfterSalesTicket;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseEnrollment;
import org.dromara.quiz.domain.ExamAnswer;
import org.dromara.quiz.domain.ExamAttempt;
import org.dromara.quiz.domain.LearningProgress;
import org.dromara.quiz.domain.Order;
import org.dromara.quiz.domain.PracticeAnswer;
import org.dromara.quiz.domain.PracticeSession;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.StudyRecord;
import org.dromara.quiz.domain.vo.DashboardAlertsVo;
import org.dromara.quiz.domain.vo.DashboardSummaryVo;
import org.dromara.quiz.domain.vo.DashboardTodayVo;
import org.dromara.quiz.domain.vo.DashboardTrendVo;
import org.dromara.quiz.enums.EnrollmentStatus;
import org.dromara.quiz.enums.OrderStatus;
import org.dromara.quiz.mapper.AfterSalesTicketMapper;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.CourseEnrollmentMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.ExamAnswerMapper;
import org.dromara.quiz.mapper.ExamAttemptMapper;
import org.dromara.quiz.mapper.LearningProgressMapper;
import org.dromara.quiz.mapper.OrderMapper;
import org.dromara.quiz.mapper.PracticeAnswerMapper;
import org.dromara.quiz.mapper.PracticeSessionMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.mapper.StudyRecordMapper;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 数据看板统计（管理端：今日数据/累计概览/近 N 天趋势）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/dashboard")
public class DashboardController extends BaseController {

    private final AppUserMapper appUserMapper;
    private final CourseMapper courseMapper;
    private final QuestionMapper questionMapper;
    private final CourseEnrollmentMapper enrollmentMapper;
    private final OrderMapper orderMapper;
    private final AfterSalesTicketMapper ticketMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final PracticeSessionMapper practiceSessionMapper;
    private final ExamAttemptMapper examAttemptMapper;
    private final PracticeAnswerMapper practiceAnswerMapper;
    private final ExamAnswerMapper examAnswerMapper;
    private final LearningProgressMapper learningProgressMapper;

    /** 掉单判定：PENDING 待支付超过 24 小时（FR-AD06） */
    private static final int DROP_ORDER_HOURS = 24;

    /**
     * 今日数据（新增学员/活跃学员/答题数/开通授权/订单数/GMV）
     */
    @SaCheckPermission("quiz:dashboard:view")
    @GetMapping("/today")
    public R<DashboardTodayVo> today() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        DashboardTodayVo vo = new DashboardTodayVo();
        vo.setTodayNewUsers(count(appUserMapper.selectCount(
            Wrappers.lambdaQuery(AppUser.class).ge(AppUser::getCreatedAt, todayStart))));
        vo.setTodayActiveUsers(countTodayActiveUsers(todayStart));
        vo.setTodayAnswers(countAnswersFrom(todayStart));
        vo.setTodayEnrollments(count(enrollmentMapper.selectCount(
            Wrappers.lambdaQuery(CourseEnrollment.class).ge(CourseEnrollment::getStartAt, todayStart))));
        vo.setTodayOrders(count(orderMapper.selectCount(
            Wrappers.lambdaQuery(Order.class).ge(Order::getCreatedAt, todayStart))));
        List<Order> todayPaid = orderMapper.selectList(Wrappers.lambdaQuery(Order.class)
            .select(Order::getUserId, Order::getAmount)
            .eq(Order::getStatus, OrderStatus.PAID.getCode())
            .ge(Order::getPaidAt, todayStart));
        vo.setTodayGmv(sumAmount(todayPaid));
        vo.setTodayPaidUsers(todayPaid.stream().map(Order::getUserId).distinct().count());
        return R.ok(vo);
    }

    /**
     * 累计概览（学员/上架课程/已发布题目/生效授权/GMV/待处理工单）
     */
    @SaCheckPermission("quiz:dashboard:view")
    @GetMapping("/summary")
    public R<DashboardSummaryVo> summary() {
        DashboardSummaryVo vo = new DashboardSummaryVo();
        vo.setTotalUsers(count(appUserMapper.selectCount(Wrappers.lambdaQuery(AppUser.class))));
        vo.setTotalCoursesOn(count(courseMapper.selectCount(
            Wrappers.lambdaQuery(Course.class).eq(Course::getStatus, "ON"))));
        vo.setTotalQuestionsPublished(count(questionMapper.selectCount(
            Wrappers.lambdaQuery(Question.class).eq(Question::getStatus, "PUBLISHED"))));
        vo.setTotalEnrollmentsActive(count(enrollmentMapper.selectCount(
            Wrappers.lambdaQuery(CourseEnrollment.class)
                .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode()))));
        vo.setTotalGmv(sumAmount(orderMapper.selectList(Wrappers.lambdaQuery(Order.class)
            .select(Order::getAmount)
            .eq(Order::getStatus, OrderStatus.PAID.getCode()))));
        vo.setPendingTickets(count(ticketMapper.selectCount(
            Wrappers.lambdaQuery(AfterSalesTicket.class)
                .eq(AfterSalesTicket::getStatus, "OPEN"))));
        // 学习/考试/视频累计表现（AS03/AS04/AS06、FR-AD08）
        vo.setTotalAnswers(totalAnswers());
        long answerCorrect = count(practiceAnswerMapper.selectCount(
                Wrappers.lambdaQuery(PracticeAnswer.class).eq(PracticeAnswer::getIsCorrect, 1)))
            + count(examAnswerMapper.selectCount(
                Wrappers.lambdaQuery(ExamAnswer.class).eq(ExamAnswer::getIsCorrect, 1)));
        vo.setAnswerCorrectRate(rate(answerCorrect, vo.getTotalAnswers()));
        vo.setExamAttempts(count(examAttemptMapper.selectCount(
            Wrappers.lambdaQuery(ExamAttempt.class)
                .in(ExamAttempt::getStatus, List.of("SUBMITTED", "AUTO_SUBMITTED")))));
        long examPassed = count(examAttemptMapper.selectCount(
            Wrappers.lambdaQuery(ExamAttempt.class)
                .in(ExamAttempt::getStatus, List.of("SUBMITTED", "AUTO_SUBMITTED"))
                .eq(ExamAttempt::getPassed, 1)));
        vo.setExamPassRate(rate(examPassed, vo.getExamAttempts()));
        List<LearningProgress> progresses = learningProgressMapper.selectList(
            Wrappers.lambdaQuery(LearningProgress.class)
                .select(LearningProgress::getUserId, LearningProgress::getWatchedSeconds,
                    LearningProgress::getCompleted));
        vo.setVideoLearners(progresses.stream().map(LearningProgress::getUserId).distinct().count());
        vo.setVideoCompletedCount(progresses.stream()
            .filter(p -> Integer.valueOf(1).equals(p.getCompleted())).count());
        vo.setVideoCompletedRate(rate(vo.getVideoCompletedCount(), progresses.size()));
        long watchTotal = progresses.stream()
            .mapToLong(p -> ObjectUtil.defaultIfNull(p.getWatchedSeconds(), 0)).sum();
        vo.setAvgWatchSeconds(progresses.isEmpty() ? 0 : watchTotal / progresses.size());
        return R.ok(vo);
    }

    /**
     * 运营告警（FR-AD06：支付失败/掉单/售后工单）
     */
    @SaCheckPermission("quiz:dashboard:view")
    @GetMapping("/alerts")
    public R<DashboardAlertsVo> alerts() {
        DashboardAlertsVo vo = new DashboardAlertsVo();
        vo.setFailedOrders(count(orderMapper.selectCount(
            Wrappers.lambdaQuery(Order.class).eq(Order::getStatus, OrderStatus.FAILED.getCode()))));
        vo.setDroppedOrders(count(orderMapper.selectCount(
            Wrappers.lambdaQuery(Order.class)
                .eq(Order::getStatus, OrderStatus.PENDING.getCode())
                .lt(Order::getCreatedAt, LocalDateTime.now().minusHours(DROP_ORDER_HOURS)))));
        vo.setOpenTickets(count(ticketMapper.selectCount(
            Wrappers.lambdaQuery(AfterSalesTicket.class)
                .eq(AfterSalesTicket::getStatus, "OPEN"))));
        vo.setProcessingTickets(count(ticketMapper.selectCount(
            Wrappers.lambdaQuery(AfterSalesTicket.class)
                .eq(AfterSalesTicket::getStatus, "PROCESSING"))));
        return R.ok(vo);
    }

    /**
     * 近 N 天趋势（新增学员/答题数，按日期升序）
     *
     * @param days 天数，默认 7，上限 30
     */
    @SaCheckPermission("quiz:dashboard:view")
    @GetMapping("/trend")
    public R<List<DashboardTrendVo>> trend(@RequestParam(defaultValue = "7") Integer days) {
        if (days == null || days < 1) {
            days = 7;
        }
        days = Math.min(days, 30);
        List<DashboardTrendVo> list = new ArrayList<>(days);
        for (int i = days - 1; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            // 区间 [当日 0 点, 次日 0 点)
            LocalDateTime dayStart = day.atStartOfDay();
            LocalDateTime nextStart = day.plusDays(1).atStartOfDay();
            DashboardTrendVo vo = new DashboardTrendVo();
            vo.setDate(day.toString());
            vo.setNewUsers(count(appUserMapper.selectCount(
                Wrappers.lambdaQuery(AppUser.class)
                    .between(AppUser::getCreatedAt, dayStart, nextStart))));
            vo.setAnswers(countAnswersBetween(dayStart, nextStart));
            list.add(vo);
        }
        return R.ok(list);
    }

    /**
     * 自某时刻起答题数（练习作答 + 考试作答）
     */
    private long countAnswersFrom(LocalDateTime start) {
        long practice = count(practiceAnswerMapper.selectCount(
            Wrappers.lambdaQuery(PracticeAnswer.class).ge(PracticeAnswer::getAnsweredAt, start)));
        long exam = count(examAnswerMapper.selectCount(
            Wrappers.lambdaQuery(ExamAnswer.class).ge(ExamAnswer::getAnsweredAt, start)));
        return practice + exam;
    }

    /**
     * 区间答题数（练习作答 + 考试作答）
     */
    private long countAnswersBetween(LocalDateTime start, LocalDateTime end) {
        long practice = count(practiceAnswerMapper.selectCount(
            Wrappers.lambdaQuery(PracticeAnswer.class).between(PracticeAnswer::getAnsweredAt, start, end)));
        long exam = count(examAnswerMapper.selectCount(
            Wrappers.lambdaQuery(ExamAnswer.class).between(ExamAnswer::getAnsweredAt, start, end)));
        return practice + exam;
    }

    /**
     * 当日活跃学员：学时/练习/考试三张表当日记录的 user_id 去重并集大小
     * <p>
     * selectList 仅投影 user_id 列，单机构数据量级可控，内存去重。
     */
    private long countTodayActiveUsers(LocalDateTime todayStart) {
        Set<Long> userIds = new HashSet<>();
        // 学时统计按学习日期（LocalDate）过滤当日记录
        studyRecordMapper.selectList(Wrappers.lambdaQuery(StudyRecord.class)
                .select(StudyRecord::getUserId)
                .ge(StudyRecord::getStudyDate, LocalDate.now()))
            .forEach(r -> userIds.add(r.getUserId()));
        practiceSessionMapper.selectList(Wrappers.lambdaQuery(PracticeSession.class)
                .select(PracticeSession::getUserId)
                .ge(PracticeSession::getStartedAt, todayStart))
            .forEach(r -> userIds.add(r.getUserId()));
        examAttemptMapper.selectList(Wrappers.lambdaQuery(ExamAttempt.class)
                .select(ExamAttempt::getUserId)
                .ge(ExamAttempt::getStartedAt, todayStart))
            .forEach(r -> userIds.add(r.getUserId()));
        return userIds.size();
    }

    /**
     * 订单实付金额合计（分）
     */
    private long sumAmount(List<Order> orders) {
        return orders.stream()
            .mapToLong(o -> ObjectUtil.defaultIfNull(o.getAmount(), 0L))
            .sum();
    }

    /**
     * selectCount 计数判空转 long
     */
    private long count(Long value) {
        return ObjectUtil.defaultIfNull(value, 0L);
    }

    /**
     * 累计答题数（练习作答 + 考试作答）
     */
    private long totalAnswers() {
        return count(practiceAnswerMapper.selectCount(Wrappers.emptyWrapper()))
            + count(examAnswerMapper.selectCount(Wrappers.emptyWrapper()));
    }

    /**
     * 比率（百分比取整，分母 0 时为 0）
     */
    private int rate(long numerator, long denominator) {
        return denominator == 0 ? 0 : (int) Math.round(numerator * 100.0 / denominator);
    }
}

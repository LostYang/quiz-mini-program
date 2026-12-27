package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 看板累计概览视图对象（/quiz/dashboard/summary）
 */
@Data
public class DashboardSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 学员总数
     */
    private long totalUsers;

    /**
     * 上架课程数（status=ON）
     */
    private long totalCoursesOn;

    /**
     * 已发布题目数（status=PUBLISHED）
     */
    private long totalQuestionsPublished;

    /**
     * 生效中授权数（status=ACTIVE）
     */
    private long totalEnrollmentsActive;

    /**
     * 累计 GMV（分，PAID 订单实付金额合计）
     */
    private long totalGmv;

    /**
     * 待处理工单数（status=OPEN）
     */
    private long pendingTickets;

    /**
     * 累计答题数（练习作答 + 考试作答，AS04）
     */
    private long totalAnswers;

    /**
     * 累计答题正确率（百分比取整，AS04）
     */
    private int answerCorrectRate;

    /**
     * 累计考试次数（已交卷：SUBMITTED/AUTO_SUBMITTED，AS06）
     */
    private long examAttempts;

    /**
     * 考试通过率（passed=1 占已交卷次数的百分比取整，AS06）
     */
    private int examPassRate;

    /**
     * 观看过视频的学员数（learning_progress 去重 userId，FR-AD08/AS03）
     */
    private long videoLearners;

    /**
     * 已完课时数（completed=1，FR-AD08）
     */
    private long videoCompletedCount;

    /**
     * 课时完课率（completed 占学习进度总记录数的百分比取整，AS03）
     */
    private int videoCompletedRate;

    /**
     * 平均单课有效观看时长（秒，取整，AS03/FR-AD08）
     */
    private long avgWatchSeconds;
}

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
}

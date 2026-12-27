package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 看板今日数据视图对象（/quiz/dashboard/today）
 */
@Data
public class DashboardTodayVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 今日新增学员数
     */
    private long todayNewUsers;

    /**
     * 今日活跃学员数（学习/练习/考试三表 user_id 去重并集）
     */
    private long todayActiveUsers;

    /**
     * 今日答题数（练习作答 + 考试作答）
     */
    private long todayAnswers;

    /**
     * 今日开通授权数
     */
    private long todayEnrollments;

    /**
     * 今日订单数
     */
    private long todayOrders;

    /**
     * 今日 GMV（分，PAID 订单实付金额合计）
     */
    private long todayGmv;

    /**
     * 今日付费学员数（今日 PAID 订单去重学员数，FR-AD02）
     */
    private long todayPaidUsers;
}

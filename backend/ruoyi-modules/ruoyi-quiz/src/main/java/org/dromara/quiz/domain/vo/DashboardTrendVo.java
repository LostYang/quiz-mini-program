package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 看板趋势视图对象（/quiz/dashboard/trend，单日一个点）
 */
@Data
public class DashboardTrendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日期（yyyy-MM-dd）
     */
    private String date;

    /**
     * 当日新增学员数
     */
    private long newUsers;

    /**
     * 当日答题数（练习作答 + 考试作答）
     */
    private long answers;
}

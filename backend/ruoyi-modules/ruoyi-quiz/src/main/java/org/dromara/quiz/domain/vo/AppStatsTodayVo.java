package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序端-今日学习概览视图（FR-H01）
 */
@Data
public class AppStatsTodayVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 今日答题数
     */
    private Integer answered;

    /**
     * 今日答对题数
     */
    private Integer correct;

    /**
     * 今日正确率（百分比取整）
     */
    private Integer accuracy;

    /**
     * 今日学习时长（秒）：练习作答用时累计 + 当日交卷考试用时（封顶考试时长）
     */
    private Long studySeconds;

    /**
     * 连续学习天数（含今日；今日未学则从昨日往前连续计算）
     */
    private Integer streakDays;
}

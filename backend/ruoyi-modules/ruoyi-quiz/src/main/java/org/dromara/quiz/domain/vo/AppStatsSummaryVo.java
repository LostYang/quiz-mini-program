package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序端-累计学习统计视图（FR-H03）
 */
@Data
public class AppStatsSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 累计答题数（同一题重复作答按次数累计）
     */
    private Long totalAnswered;

    /**
     * 累计答对题数
     */
    private Long totalCorrect;

    /**
     * 总正确率（百分比取整）
     */
    private Integer accuracy;

    /**
     * 错题本未掌握题数
     */
    private Long wrongCount;

    /**
     * 收藏题目数
     */
    private Long favoriteCount;

    /**
     * 已完成模拟考试次数
     */
    private Long examCount;

    /**
     * 考试及格次数
     */
    private Long examPassedCount;
}

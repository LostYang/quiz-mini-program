package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序端-练习完成汇总视图
 */
@Data
public class AppPracticeFinishedVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 会话 id
     */
    private Long sessionId;

    /**
     * 状态：FINISHED
     */
    private String status;

    /**
     * 本次总题数
     */
    private Integer total;

    /**
     * 已作答题数
     */
    private Integer answeredCount;

    /**
     * 答对题数
     */
    private Integer correctCount;

    /**
     * 答错题数
     */
    private Integer wrongCount;

    /**
     * 正确率（百分比整数，0-100）
     */
    private Integer accuracy;

    /**
     * 用时（秒）
     */
    private Long durationSeconds;
}

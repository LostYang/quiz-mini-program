package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDate;

/**
 * 每日一练对象 daily_challenge
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("daily_challenge")
public class DailyChallenge extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 日期
     */
    private LocalDate challengeDate;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 题目 id 数组
     */
    private String questionIds;

}

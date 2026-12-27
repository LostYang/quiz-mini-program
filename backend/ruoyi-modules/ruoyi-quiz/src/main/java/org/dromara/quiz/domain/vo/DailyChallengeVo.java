package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.DailyChallenge;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日一练视图对象（daily_challenge）
 * <p>
 * courseName 为关联查询动态填充字段。
 */
@Data
@AutoMapper(target = DailyChallenge.class)
public class DailyChallengeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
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
     * 题目 id 数组（JSON 数组字符串）
     */
    private String questionIds;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 课程名称（关联查询填充）
     */
    private String courseName;

    /**
     * 题目数量（解析 questionIds 动态填充，学员端展示用）
     */
    private Integer questionCount;
}

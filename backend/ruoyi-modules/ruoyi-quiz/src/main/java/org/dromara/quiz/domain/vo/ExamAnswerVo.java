package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.ExamAnswer;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 考试作答明细视图对象（exam_answer，管理端只读）
 */
@Data
@AutoMapper(target = ExamAnswer.class)
public class ExamAnswerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 考试记录 id
     */
    private Long attemptId;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 用户答案
     */
    private String userAnswer;

    /**
     * 判分时的正确答案快照
     */
    private String answerSnapshot;

    /**
     * 得分
     */
    private Integer score;

    /**
     * 是否答对：0 否 / 1 是 / 2 主观题未判分
     */
    private Integer isCorrect;

    /**
     * 作答时间
     */
    private LocalDateTime answeredAt;

    /**
     * 题干摘要（去 HTML 标签后截前 50 字，关联查询填充）
     */
    private String stemBrief;

    /**
     * 题型：JUDGE 判断 / SINGLE 单选 / MULTI 多选 / CASE 案例 / SHORT_ANSWER 简答（关联查询填充）
     */
    private String type;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

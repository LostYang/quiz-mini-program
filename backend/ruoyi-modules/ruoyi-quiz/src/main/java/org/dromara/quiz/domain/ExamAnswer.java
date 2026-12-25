package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 考试作答明细对象 exam_answer
 */
@Data
@TableName("exam_answer")
public class ExamAnswer implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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
     * 创建时间
     */
    private LocalDateTime createdAt;

}

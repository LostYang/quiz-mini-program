package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 练习作答明细对象 practice_answer
 */
@Data
@TableName("practice_answer")
public class PracticeAnswer implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 练习会话 id
     */
    private Long sessionId;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 用户答案（选项 key 数组或文本）
     */
    private String userAnswer;

    /**
     * 是否答对：0 否 / 1 是
     */
    private Integer isCorrect;

    /**
     * 作答用时（毫秒）
     */
    private Integer durationMs;

    /**
     * 作答时间
     */
    private LocalDateTime answeredAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

}

package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 错题本对象 wrong_book
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wrong_book")
public class WrongBook extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 累计答错次数
     */
    private Integer wrongCount;

    /**
     * 最近答错时间
     */
    private LocalDateTime lastWrongAt;

    /**
     * 是否已掌握：0 否 / 1 是
     */
    private Integer mastered;

    /**
     * 是否已移出：0 否 / 1 是
     */
    private Integer removed;

}

package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 小程序端-错题本条目视图
 */
@Data
public class AppWrongBookVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 错题记录 id
     */
    private Long id;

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
     * 是否已掌握
     */
    private Boolean mastered;

    /**
     * 题目内容（不含答案）
     */
    private AppQuestionVo question;
}

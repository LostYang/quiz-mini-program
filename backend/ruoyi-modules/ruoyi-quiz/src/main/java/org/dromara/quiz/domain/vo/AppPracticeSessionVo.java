package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 小程序端-练习会话视图（含题目与已答，用于开始/恢复/继续上次）
 */
@Data
public class AppPracticeSessionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 会话 id
     */
    private Long id;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 题库 id
     */
    private Long bankId;

    /**
     * 章节 id
     */
    private Long chapterId;

    /**
     * 练习模式：SEQUENCE / RANDOM / CHAPTER / WRONG / FAVORITE
     */
    private String mode;

    /**
     * 状态：IN_PROGRESS 进行中 / FINISHED 已完成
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
     * 开始时间
     */
    private LocalDateTime startedAt;

    /**
     * 题目列表（不含答案）
     */
    private List<AppQuestionVo> questions;

    /**
     * 已作答记录（断点恢复时回显）
     */
    private List<AppAnsweredVo> answers;
}

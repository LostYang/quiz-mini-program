package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 练习会话对象 practice_session
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("practice_session")
public class PracticeSession extends QuizEntity {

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
     * 题库 id
     */
    private Long bankId;

    /**
     * 章节 id
     */
    private Long chapterId;

    /**
     * 练习模式：SEQUENCE 顺序 / RANDOM 随机 / CHAPTER 章节 / WRONG 错题重练 / FAVORITE 收藏练习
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
     * 答对题数
     */
    private Integer correct;

    /**
     * 开始时间
     */
    private LocalDateTime startedAt;

    /**
     * 完成时间
     */
    private LocalDateTime finishedAt;

}

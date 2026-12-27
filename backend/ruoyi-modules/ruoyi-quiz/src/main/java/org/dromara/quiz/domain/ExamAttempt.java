package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 考试记录（attempt）对象 exam_attempt
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_attempt")
public class ExamAttempt extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 试卷 id
     */
    private Long paperId;

    /**
     * 蓝图 id
     */
    private Long blueprintId;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 状态：IN_PROGRESS 进行中 / SUBMITTED 已交卷 / AUTO_SUBMITTED 超时自动交卷
     */
    private String status;

    /**
     * 卷面总分（快照）
     */
    private Integer totalScore;

    /**
     * 得分
     */
    private Integer score;

    /**
     * 是否及格：0 否 / 1 是
     */
    private Integer passed;

    /**
     * 开始时间
     */
    private LocalDateTime startedAt;

    /**
     * 截止时间（started_at+时长，服务器时间为准）
     */
    private LocalDateTime deadlineAt;

    /**
     * 交卷时间
     */
    private LocalDateTime submittedAt;

    /**
     * 切屏次数（防作弊记录，仅提示与记录）
     */
    private Integer switchCount;

}

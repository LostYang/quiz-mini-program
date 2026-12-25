package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.ExamAttempt;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 考试记录视图对象（exam_attempt，管理端只读）
 */
@Data
@AutoMapper(target = ExamAttempt.class)
public class ExamAttemptVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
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
     * 课程名称（关联查询填充）
     */
    private String courseName;

    /**
     * 蓝图名称（关联查询填充）
     */
    private String blueprintName;

    /**
     * 学员昵称（关联查询填充）
     */
    private String nickname;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

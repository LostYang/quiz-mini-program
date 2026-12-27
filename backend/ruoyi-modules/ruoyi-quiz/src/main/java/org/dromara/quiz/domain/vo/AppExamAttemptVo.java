package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 小程序端-考试记录视图（进行中含题目与已答，用于开考/断线恢复；交卷后仅返回概要）
 */
@Data
public class AppExamAttemptVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 考试记录 id
     */
    private Long id;

    /**
     * 蓝图 id
     */
    private Long blueprintId;

    /**
     * 试卷 id
     */
    private Long paperId;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 蓝图名称
     */
    private String blueprintName;

    /**
     * 状态：IN_PROGRESS 进行中 / SUBMITTED 已交卷 / AUTO_SUBMITTED 超时自动交卷
     */
    private String status;

    /**
     * 卷面总分（快照）
     */
    private Integer totalScore;

    /**
     * 及格线
     */
    private Integer passScore;

    /**
     * 考试时长（分钟）
     */
    private Integer durationMinutes;

    /**
     * 得分（交卷后返回）
     */
    private Integer score;

    /**
     * 是否及格（交卷后返回）
     */
    private Boolean passed;

    /**
     * 剩余秒数（进行中返回；超时为 0）
     */
    private Long remainingSeconds;

    /**
     * 开始时间
     */
    private LocalDateTime startedAt;

    /**
     * 截止时间
     */
    private LocalDateTime deadlineAt;

    /**
     * 交卷时间
     */
    private LocalDateTime submittedAt;

    /**
     * 切屏次数（防作弊记录；恢复考试时同步回前端继续累计）
     */
    private Integer switchCount;

    /**
     * 题目列表（不含答案；仅进行中返回）
     */
    private List<AppQuestionVo> questions;

    /**
     * 已作答记录（仅进行中返回）
     */
    private List<AppAnsweredVo> answers;
}

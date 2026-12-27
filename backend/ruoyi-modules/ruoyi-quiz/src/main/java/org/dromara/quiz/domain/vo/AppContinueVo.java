package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 小程序端-继续学习视图（FR-B03/D09）
 * <p>
 * 首页继续学习卡片：最近学习课程 + 视频断点 + 题库进度 + 上次时间 + 一键继续落点。
 */
@Data
public class AppContinueVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课程名称
     */
    private String courseName;

    /**
     * 课程封面
     */
    private String cover;

    /**
     * 上次学习时间（视频进度更新/最近作答/最近开考的最大值）
     */
    private LocalDateTime lastStudyAt;

    /**
     * 视频断点-课时 id（无未完成断点时为空）
     */
    private Long videoId;

    /**
     * 视频断点-课时标题
     */
    private String videoTitle;

    /**
     * 视频断点-课时总时长（秒）
     */
    private Integer videoDuration;

    /**
     * 视频断点-断点位置（秒）
     */
    private Integer lastPositionSeconds;

    /**
     * 视频断点-已观看有效时长（秒）
     */
    private Integer watchedSeconds;

    /**
     * 题库进度-已做题数（跨会话累计作答次数）
     */
    private Integer answered;

    /**
     * 题库进度-在架总题数（课程绑定题库合计）
     */
    private Integer questionTotal;

    /**
     * 题库进度-正确率（百分比取整）
     */
    private Integer accuracy;

    /**
     * 一键继续落点：VIDEO 续看视频 / PRACTICE 续答练习 / COURSE 课程详情
     */
    private String resumeType;

    /**
     * 练习落点：进行中的会话 id（resumeType=PRACTICE 时）
     */
    private Long sessionId;
}

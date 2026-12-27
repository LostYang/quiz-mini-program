package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学员端课时视图（GET /api/course/{id}/chapters 目录树叶子）
 * <p>
 * 与管理端 CourseVideoVo（完整字段、@AutoMapper 实体映射）隔离。
 * 播放地址不在目录下发：playable 仅表示当前学员可播放（已授权或试看），
 * 实际播放地址统一走 POST /api/videos/{id}/play-auth 签发短时签名 URL（FR-V15/V16）。
 * 进度字段用于目录展示观看百分比与已看完标记（FR-V08）。
 */
@Data
public class AppCourseVideoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课时 id
     */
    private Long id;

    /**
     * 所属章节 id
     */
    private Long chapterId;

    /**
     * 课时标题
     */
    private String title;

    /**
     * 时长（秒）
     */
    private Integer duration;

    /**
     * 是否试看课时：1 是 / 0 否
     */
    private Integer freeTrial;

    /**
     * 当前学员是否可播放（已授权或试看课时）
     */
    private Boolean playable;

    /**
     * 断点位置（秒，未登录或无记录为 0）
     */
    private Integer lastPositionSeconds;

    /**
     * 已观看有效时长（秒）
     */
    private Integer watchedSeconds;

    /**
     * 是否已看完（≥90%）：0 否 / 1 是
     */
    private Integer completed;
}

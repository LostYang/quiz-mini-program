package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学员端课时视图（GET /api/course/{id}/chapters 目录树叶子）
 * <p>
 * 与管理端 CourseVideoVo（完整字段、@AutoMapper 实体映射）隔离：
 * 本 VO 仅为学员端目录展示，播放地址按授权控制——已获授权（或试看课时）
 * playable=true 并下发地址，其余 playable=false 且不下发地址
 * （生产环境建议进一步替换为防盗链临时地址）。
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
     * 播放地址（不可播放时为 null；优先 HLS 转码地址，回退原始地址）
     */
    private String playUrl;
}

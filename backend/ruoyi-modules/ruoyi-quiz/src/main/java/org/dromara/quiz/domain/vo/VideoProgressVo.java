package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 课时学习进度视图（断点续看 / 进度上报回显）
 */
@Data
public class VideoProgressVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课时 id
     */
    private Long videoId;

    /**
     * 课时总时长（秒）
     */
    private Integer duration;

    /**
     * 断点位置（秒）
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

package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 课时学习进度上报入参（POST /api/videos/{id}/progress）
 * <p>
 * FR-V07：播放中每 15 秒、暂停、退出时上报；watchedDeltaSeconds 为本次新增有效观看秒数，
 * 服务端钳制单次增量 ≤60 秒（15s 间隔 + 容忍），防止刷学时。
 */
@Data
public class VideoProgressBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前播放位置（秒），用于断点续看
     */
    @NotNull(message = "播放位置不能为空")
    @Min(value = 0, message = "播放位置非法")
    private Integer positionSeconds;

    /**
     * 本次新增有效观看时长（秒），服务端累加进 watched_seconds；暂停/退出补报可为 0
     */
    @Min(value = 0, message = "观看增量非法")
    @Max(value = 60, message = "观看增量超过上限")
    private Integer watchedDeltaSeconds;
}

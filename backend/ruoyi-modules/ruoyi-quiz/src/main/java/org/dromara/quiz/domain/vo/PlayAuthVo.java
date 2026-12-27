package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 播放鉴权结果（POST /api/videos/{id}/play-auth）
 * <p>
 * FR-V15/V16：播放地址三类——转码完成为带短时 token 的 HLS 播放入口（分片再经
 * MinIO presigned 签名）；未转码的私有对象为 presigned 短时 URL；联调外链直出。
 * 过期即失效；同时返回断点位置，前端据此提示「继续上次观看」。
 */
@Data
public class PlayAuthVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课时 id
     */
    private Long videoId;

    /**
     * 课时标题
     */
    private String title;

    /**
     * 时长（秒）
     */
    private Integer duration;

    /**
     * 播放地址（签名 URL 或联调外链）
     */
    private String playUrl;

    /**
     * 签名有效期（秒）；外链为 0
     */
    private Integer expiresInSeconds;

    /**
     * 是否试看播放（未购买但试看课时），前端据此展示购买入口
     */
    private Boolean trial;

    /**
     * 断点位置（秒），0 表示从头播放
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

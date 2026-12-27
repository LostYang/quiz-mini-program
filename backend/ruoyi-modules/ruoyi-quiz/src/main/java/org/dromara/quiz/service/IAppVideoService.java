package org.dromara.quiz.service;

import org.dromara.quiz.domain.bo.VideoProgressBo;
import org.dromara.quiz.domain.vo.PlayAuthVo;
import org.dromara.quiz.domain.vo.VideoProgressVo;

/**
 * 小程序端视频播放与学习进度Service接口（FR-V06/V07/V14/V15）
 */
public interface IAppVideoService {

    /**
     * 播放鉴权（FR-V15）：已授权或试看课时才返回播放地址；
     * MinIO 私有对象签发 presigned 短时 URL，http 外链（联调种子）直出；
     * 转码完成的课时返回带短时 token 的 HLS 播放入口（playlist.m3u8）。
     *
     * @param userIdOrNull 学员 id（游客为 null，仅可播放试看课时）
     */
    PlayAuthVo playAuth(Long userIdOrNull, Long videoId);

    /**
     * 构建签名播放的 HLS 播放列表内容（GET /api/videos/{id}/playlist.m3u8）。
     * <p>
     * FR-V08/AV07 HLS 分片鉴权：验签通过后从 MinIO 拉取 m3u8 原文，
     * 将分片行重写为短时签名 URL（播放器无法携带 token，分片直接经 MinIO 签名防盗链）。
     *
     * @param videoId  课时 id
     * @param expireAt token 过期时间（epoch 秒，签发时由 play-auth 生成）
     * @param token    HMAC 签名（secret + videoId:expireAt）
     */
    String buildPlaylist(Long videoId, long expireAt, String token);

    /**
     * 进度上报（FR-V07/V12）：upsert learning_progress，累加有效观看时长，
     * watched ≥ 90% 标记课时完成；断点位置随报随更。
     */
    VideoProgressVo reportProgress(Long userId, Long videoId, VideoProgressBo bo);

    /**
     * 查询断点续看位置（FR-V06）
     */
    VideoProgressVo progress(Long userId, Long videoId);
}

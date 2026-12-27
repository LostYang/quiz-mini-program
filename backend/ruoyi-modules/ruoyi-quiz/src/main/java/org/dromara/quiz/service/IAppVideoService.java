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
     * MinIO 私有对象签发 presigned 短时 URL，http 外链（联调种子）直出。
     *
     * @param userIdOrNull 学员 id（游客为 null，仅可播放试看课时）
     */
    PlayAuthVo playAuth(Long userIdOrNull, Long videoId);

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

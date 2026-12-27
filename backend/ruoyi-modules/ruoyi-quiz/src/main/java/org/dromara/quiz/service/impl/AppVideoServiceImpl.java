package org.dromara.quiz.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.config.MinioProperties;
import org.dromara.quiz.config.VideoProperties;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseVideo;
import org.dromara.quiz.domain.LearningProgress;
import org.dromara.quiz.domain.bo.VideoProgressBo;
import org.dromara.quiz.domain.vo.PlayAuthVo;
import org.dromara.quiz.domain.vo.VideoProgressVo;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.CourseVideoMapper;
import org.dromara.quiz.mapper.LearningProgressMapper;
import org.dromara.quiz.service.IAppVideoService;
import org.dromara.quiz.service.IChapterTaskService;
import org.dromara.quiz.service.IEnrollmentService;
import org.dromara.quiz.service.VideoStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

/**
 * 小程序端视频播放与学习进度Service实现
 * <p>
 * 口径（§6.4）：
 * 1. 播放鉴权：已授权（enrollment ACTIVE）或课时标记试看；未授权不返回任何播放地址；
 * 2. 播放地址：MinIO 私有 objectKey 走 presigned 短时 URL；http(s) 外链为联调种子直出；
 * 3. 断点续看：learning_progress.uk_lp_user_video(user_id, video_id) 唯一，upsert；
 * 4. 完成判定：watched_seconds ≥ duration × 90%（有效观看时长口径，拖进度条不算完成）；
 * 5. 单次观看增量钳制 [0,60] 秒，position 钳制 [0,duration]。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppVideoServiceImpl implements IAppVideoService {

    private final CourseVideoMapper videoMapper;
    private final CourseMapper courseMapper;
    private final LearningProgressMapper progressMapper;
    private final IEnrollmentService enrollmentService;
    private final IChapterTaskService chapterTaskService;
    private final VideoStorageService storageService;
    private final MinioProperties minioProperties;
    private final VideoProperties videoProperties;

    @Override
    public PlayAuthVo playAuth(Long userIdOrNull, Long videoId) {
        CourseVideo video = loadPlayable(videoId);
        boolean authorized = userIdOrNull != null && enrollmentService.isActive(userIdOrNull, video.getCourseId());
        boolean trial = !authorized && Integer.valueOf(1).equals(video.getFreeTrial());
        if (!authorized && !trial) {
            throw new ServiceException("未开通该课程，暂无播放权限");
        }
        // 顺序解锁强校验（FR-V11）：已授权学员在 SEQUENTIAL 模式下未解锁章节不可播放（试看不锁）
        if (authorized && !chapterTaskService.isChapterUnlocked(video.getCourseId(), video.getChapterId(), userIdOrNull)) {
            throw new ServiceException("请先完成前面章节的任务点以解锁本章");
        }

        String source = StrUtil.blankToDefault(video.getHlsUrl(), video.getFileUrl());
        if (StrUtil.isBlank(source)) {
            throw new ServiceException("课时尚未上传视频，请稍后再试");
        }
        boolean external = source.startsWith("http://") || source.startsWith("https://");
        String playUrl;
        Integer expires;
        if (external) {
            playUrl = source;
            expires = 0;
        } else if (source.endsWith(".m3u8")) {
            // 转码完成的 HLS：返回后端播放入口（带短时 token），m3u8 动态重写分片签名 URL
            playUrl = hlsEntryUrl(video.getId());
            expires = videoProperties.getPlayTokenExpireMinutes() * 60;
        } else {
            playUrl = storageService.presignPlayUrl(source);
            expires = minioProperties.getPresignExpireMinutes() * 60;
        }

        PlayAuthVo vo = new PlayAuthVo();
        vo.setVideoId(video.getId());
        vo.setTitle(video.getTitle());
        vo.setDuration(video.getDuration());
        vo.setPlayUrl(playUrl);
        vo.setExpiresInSeconds(expires);
        vo.setTrial(trial);
        if (userIdOrNull != null) {
            LearningProgress lp = findProgress(userIdOrNull, videoId);
            if (lp != null) {
                vo.setLastPositionSeconds(lp.getLastPositionSeconds());
                vo.setWatchedSeconds(lp.getWatchedSeconds());
                vo.setCompleted(lp.getCompleted());
            }
        }
        return vo;
    }

    @Override
    public String buildPlaylist(Long videoId, long expireAt, String token) {
        // 验签（HMAC 恒时比较防时序侧信道）：token 是 play-auth 已完成授权/试看校验后的短时凭证
        String expected = signPlayToken(videoId, expireAt);
        if (StrUtil.isBlank(token) || !MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            throw new ServiceException("播放地址签名无效");
        }
        if (Instant.now().getEpochSecond() >= expireAt) {
            throw new ServiceException("播放地址已过期，请重新进入播放页");
        }
        // 播放地址仍需课时装态有效（下架/删除即刻失效）
        CourseVideo video = loadPlayable(videoId);
        String hlsUrl = video.getHlsUrl();
        if (StrUtil.isBlank(hlsUrl) || !hlsUrl.endsWith(".m3u8")) {
            throw new ServiceException("课时暂无 HLS 播放列表，请稍后再试");
        }
        String playlist = storageService.readText(hlsUrl);
        String segmentPrefix = hlsUrl.substring(0, hlsUrl.lastIndexOf('/') + 1);
        // 分片行（非 # 开头）重写为短时签名绝对 URL：播放器请求分片不携带任何凭证，
        // 分片鉴权完全依赖 MinIO presigned 签名（FR-V08 防盗链）
        StringBuilder rewritten = new StringBuilder(playlist.length() + 512);
        for (String line : playlist.split("\n", -1)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                rewritten.append(line).append('\n');
            } else {
                rewritten.append(storageService.presignPlayUrl(segmentPrefix + trimmed)).append('\n');
            }
        }
        return rewritten.toString();
    }

    /**
     * HLS 播放入口地址（相对路径，小程序端拼请求 BASE_URL、H5 同源代理）
     */
    private String hlsEntryUrl(Long videoId) {
        long expireAt = Instant.now().getEpochSecond() + videoProperties.getPlayTokenExpireMinutes() * 60L;
        return "/api/videos/" + videoId + "/playlist.m3u8?e=" + expireAt + "&t=" + signPlayToken(videoId, expireAt);
    }

    /**
     * 播放入口 token：HMAC-SHA256(secret, videoId:expireAt) 十六进制
     */
    private String signPlayToken(Long videoId, long expireAt) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                videoProperties.getPlayTokenSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal((videoId + ":" + expireAt).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new ServiceException("播放地址签发失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VideoProgressVo reportProgress(Long userId, Long videoId, VideoProgressBo bo) {        CourseVideo video = loadPlayable(videoId);
        // 仅可播放课时才允许上报（未授权课程不产生学习记录）
        if (!enrollmentService.isActive(userId, video.getCourseId())
            && !Integer.valueOf(1).equals(video.getFreeTrial())) {
            throw new ServiceException("未开通该课程，无法记录学习进度");
        }
        int duration = video.getDuration() == null ? 0 : video.getDuration();
        int position = clamp(bo.getPositionSeconds(), 0, duration > 0 ? duration : Integer.MAX_VALUE);
        int delta = clamp(bo.getWatchedDeltaSeconds() == null ? 0 : bo.getWatchedDeltaSeconds(), 0, 60);

        LearningProgress lp = findProgress(userId, videoId);
        if (lp == null) {
            lp = new LearningProgress();
            lp.setUserId(userId);
            lp.setCourseId(video.getCourseId());
            lp.setVideoId(videoId);
            lp.setLastPositionSeconds(position);
            lp.setWatchedSeconds(delta);
            lp.setCompleted(isCompleted(delta, duration) ? 1 : 0);
            progressMapper.insert(lp);
        } else {
            int watched = (lp.getWatchedSeconds() == null ? 0 : lp.getWatchedSeconds()) + delta;
            progressMapper.update(null, Wrappers.lambdaUpdate(LearningProgress.class)
                .set(LearningProgress::getLastPositionSeconds, position)
                .set(LearningProgress::getWatchedSeconds, watched)
                .set(LearningProgress::getCompleted, isCompleted(watched, duration) ? 1 : 0)
                .eq(LearningProgress::getId, lp.getId()));
            lp.setLastPositionSeconds(position);
            lp.setWatchedSeconds(watched);
        }
        return toProgressVo(video, lp);
    }

    @Override
    public VideoProgressVo progress(Long userId, Long videoId) {
        CourseVideo video = loadPlayable(videoId);
        LearningProgress lp = findProgress(userId, videoId);
        if (lp == null) {
            lp = new LearningProgress();
            lp.setLastPositionSeconds(0);
            lp.setWatchedSeconds(0);
            lp.setCompleted(0);
        }
        return toProgressVo(video, lp);
    }

    /**
     * 加载课时装态与课程状态校验（下架即不可播放/上报）
     */
    private CourseVideo loadPlayable(Long videoId) {
        CourseVideo video = videoMapper.selectById(videoId);
        if (video == null || !"ON".equals(video.getStatus())) {
            throw new ServiceException("课时不存在或已下架");
        }
        Course course = courseMapper.selectById(video.getCourseId());
        if (course == null || !"ON".equals(course.getStatus())) {
            throw new ServiceException("课程不存在或已下架");
        }
        return video;
    }

    private LearningProgress findProgress(Long userId, Long videoId) {
        return progressMapper.selectOne(Wrappers.lambdaQuery(LearningProgress.class)
            .eq(LearningProgress::getUserId, userId)
            .eq(LearningProgress::getVideoId, videoId)
            .last("limit 1"));
    }

    /**
     * 课时完成：有效观看时长 ≥ 90%（无时长信息的课时不自动判完成）
     */
    private boolean isCompleted(int watchedSeconds, int duration) {
        return duration > 0 && watchedSeconds >= duration * 0.9;
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private VideoProgressVo toProgressVo(CourseVideo video, LearningProgress lp) {
        VideoProgressVo vo = new VideoProgressVo();
        vo.setVideoId(video.getId());
        vo.setDuration(video.getDuration());
        vo.setLastPositionSeconds(lp.getLastPositionSeconds());
        vo.setWatchedSeconds(lp.getWatchedSeconds());
        vo.setCompleted(lp.getCompleted());
        return vo;
    }
}

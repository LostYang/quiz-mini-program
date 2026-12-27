package org.dromara.quiz.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.config.MinioProperties;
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
        String playUrl = external ? source : storageService.presignPlayUrl(source);

        PlayAuthVo vo = new PlayAuthVo();
        vo.setVideoId(video.getId());
        vo.setTitle(video.getTitle());
        vo.setDuration(video.getDuration());
        vo.setPlayUrl(playUrl);
        vo.setExpiresInSeconds(external ? 0 : minioProperties.getPresignExpireMinutes() * 60);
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
    @Transactional(rollbackFor = Exception.class)
    public VideoProgressVo reportProgress(Long userId, Long videoId, VideoProgressBo bo) {
        CourseVideo video = loadPlayable(videoId);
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

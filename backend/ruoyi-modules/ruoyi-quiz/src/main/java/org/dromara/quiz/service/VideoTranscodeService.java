package org.dromara.quiz.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.config.VideoProperties;
import org.dromara.quiz.domain.CourseVideo;
import org.dromara.quiz.mapper.CourseVideoMapper;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * 视频转码执行服务（FR-AV02/AV13）
 * <p>
 * 流程：MinIO 下载源视频 → ffmpeg 转码 720P HLS（10 秒分片）→ 产物回传 MinIO
 * （objectKey 前缀 video/hls/{videoId}/v{version}/）→ 回写 hls_url + SUCCESS。
 * <p>
 * 状态机（course_video.transcode_status）：
 * 1. PENDING --CAS 抢占--> PROCESSING --转码--> SUCCESS / FAILED；
 * 2. FAILED 由管理端手动重试（重置 PENDING，FR-AV13）；
 * 3. PROCESSING 超时未更新（进程崩溃）由补偿任务重置 PENDING。
 * <p>
 * 失败区分（避免误杀）：
 * - MinIO 不可用（下载/上传抛异常）→ 回滚 PENDING 本轮跳过，不标 FAILED；
 * - ffmpeg 退出码非 0 / 超时 → FAILED，失败原因截断 500 字落库。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class VideoTranscodeService {

    private static final String M3U8 = "index.m3u8";

    private final CourseVideoMapper videoMapper;
    private final org.dromara.quiz.mapper.CourseMapper courseMapper;
    private final VideoStorageService storageService;
    private final VideoProperties videoProperties;

    /**
     * 扫描并转码一批 PENDING 课时（定时任务入口，串行小批量防打满机器）
     *
     * @return 本轮成功转码的课时数
     */
    public int processPending() {
        VideoProperties.Transcode cfg = videoProperties.getTranscode();
        List<CourseVideo> pendings = videoMapper.selectList(Wrappers.lambdaQuery(CourseVideo.class)
            .eq(CourseVideo::getTranscodeStatus, "PENDING")
            .isNotNull(CourseVideo::getFileUrl)
            .orderByAsc(CourseVideo::getUpdatedAt)
            .last("limit " + Math.max(1, cfg.getBatchSize())));
        int success = 0;
        for (CourseVideo video : pendings) {
            if (!claim(video)) {
                continue;
            }
            if (transcode(video)) {
                success++;
            }
        }
        return success;
    }

    /**
     * 崩溃补偿（L1713 转码状态同步）：PROCESSING 超时未更新则重置 PENDING 重新排队
     *
     * @return 恢复的课时数
     */
    public int recoverStuck() {
        VideoProperties.Transcode cfg = videoProperties.getTranscode();
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(Math.max(1, cfg.getProcessingTimeoutMinutes()));
        List<CourseVideo> stuck = videoMapper.selectList(Wrappers.lambdaQuery(CourseVideo.class)
            .eq(CourseVideo::getTranscodeStatus, "PROCESSING")
            .lt(CourseVideo::getUpdatedAt, threshold));
        for (CourseVideo video : stuck) {
            markPending(video.getId(), "转码超时未完成，已重新排队");
        }
        return stuck.size();
    }

    /**
     * 管理端重试（FR-AV13）：FAILED/PENDING 重新排队，PROCESSING 拒绝
     */
    public void retry(Long videoId) {
        CourseVideo video = videoMapper.selectById(videoId);
        if (video == null) {
            throw new ServiceException("课时不存在");
        }
        if ("PROCESSING".equals(video.getTranscodeStatus())) {
            throw new ServiceException("课时正在转码中，请稍候");
        }
        if (StrUtil.isBlank(video.getFileUrl())) {
            throw new ServiceException("课时尚未上传视频源文件，无法转码");
        }
        markPending(videoId, null);
        log.info("课时[{}]转码已手动重试（此前尝试 {} 次）", videoId, video.getTranscodeAttempts());
    }

    /**
     * CAS 抢占：PENDING → PROCESSING（多实例/重试并发时保证单实例处理）
     */
    private boolean claim(CourseVideo video) {
        int updated = videoMapper.update(null, Wrappers.lambdaUpdate(CourseVideo.class)
            .set(CourseVideo::getTranscodeStatus, "PROCESSING")
            .set(CourseVideo::getTranscodeError, null)
            .setSql("transcode_attempts = transcode_attempts + 1")
            .eq(CourseVideo::getId, video.getId())
            .eq(CourseVideo::getTranscodeStatus, "PENDING"));
        return updated == 1;
    }

    /**
     * 执行单个课时转码（已处于 PROCESSING）
     *
     * @return 是否成功
     */
    private boolean transcode(CourseVideo video) {
        Long videoId = video.getId();
        String source = video.getFileUrl();
        // 外链（联调种子）不经转码直接视为可用，不阻塞上架
        if (source.startsWith("http://") || source.startsWith("https://")) {
            markSuccess(videoId, null);
            log.info("课时[{}]源为外链，跳过转码直接标记成功", videoId);
            return true;
        }
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("quiz-transcode-" + videoId + "-");
            // 1. 下载源视频（MinIO 不可用抛 ServiceException → 回滚 PENDING）
            String suffix = source.contains(".") ? source.substring(source.lastIndexOf('.')) : ".mp4";
            Path sourceFile = workDir.resolve("source" + suffix);
            storageService.download(source, sourceFile);
            // 2. ffmpeg 转 720P HLS
            Path outDir = workDir.resolve("hls");
            Files.createDirectories(outDir);
            long durationSeconds = runFfmpeg(videoId, sourceFile, outDir);
            // 3. 产物回传 MinIO（版本化前缀，替换视频互不覆盖）
            String prefix = "video/hls/" + videoId + "/v" + (video.getVersion() == null ? 1 : video.getVersion()) + "/";
            uploadOutputs(outDir, prefix);
            // 4. 回写状态与播放地址（duration 为 0 时用 ffmpeg 探测时长回填）
            markSuccess(videoId, prefix + M3U8,
                (video.getDuration() == null || video.getDuration() <= 0) ? durationSeconds : null);
            log.info("课时[{}]转码完成：hlsUrl={}", videoId, prefix + M3U8);
            return true;
        } catch (ServiceException e) {
            // 基础设施暂不可用：回滚 PENDING，下一轮重试（不标 FAILED）
            markPending(videoId, "MinIO 暂不可用：" + e.getMessage());
            log.warn("课时[{}]转码依赖暂不可用，已回滚待转码：{}", videoId, e.getMessage());
            return false;
        } catch (Exception e) {
            markFailed(videoId, summarize(e));
            log.error("课时[{}]转码失败：{}", videoId, e.getMessage(), e);
            return false;
        } finally {
            cleanup(workDir);
        }
    }

    /**
     * 调用 ffmpeg 生成 720P HLS 分片（libx264 + aac，10 秒一片，全量列表）
     *
     * @return 源视频时长（秒，四舍五入）；解析失败返回 -1
     */
    private long runFfmpeg(Long videoId, Path sourceFile, Path outDir) throws Exception {
        VideoProperties.Transcode cfg = videoProperties.getTranscode();
        Path playlist = outDir.resolve(M3U8);
        ProcessBuilder builder = new ProcessBuilder(
            cfg.getFfmpegPath(), "-y",
            "-i", sourceFile.toString(),
            "-c:v", "libx264", "-preset", "veryfast", "-crf", "23",
            "-vf", "scale=-2:" + cfg.getHeight(),
            "-c:a", "aac", "-b:a", "128k",
            "-f", "hls",
            "-hls_time", String.valueOf(Math.max(2, cfg.getSegmentSeconds())),
            "-hls_list_size", "0",
            "-hls_segment_filename", outDir + File.separator + "seg_%05d.ts",
            playlist.toString()
        );
        builder.redirectErrorStream(true);
        Process process = builder.start();
        // 后台线程持续排空输出，避免缓冲写满导致 ffmpeg 阻塞（也保证 waitFor 超时可达）
        StringBuilder ffmpegLog = new StringBuilder();
        Thread logPump = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    ffmpegLog.append(line).append('\n');
                }
            } catch (Exception ignored) {
            }
        }, "ffmpeg-log-" + videoId);
        logPump.setDaemon(true);
        logPump.start();
        boolean finished = process.waitFor(Math.max(1, cfg.getFfmpegTimeoutMinutes()), TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            throw new IllegalStateException("ffmpeg 转码超时（" + cfg.getFfmpegTimeoutMinutes() + " 分钟）");
        }
        if (process.exitValue() != 0) {
            throw new IllegalStateException("ffmpeg 退出码 " + process.exitValue()
                + "：" + tail(ffmpegLog.toString(), 300));
        }
        if (!Files.exists(playlist)) {
            throw new IllegalStateException("ffmpeg 未产出播放列表 " + M3U8);
        }
        return parseDuration(ffmpegLog.toString());
    }

    /**
     * 从 ffmpeg 日志解析源视频时长（"Duration: HH:MM:SS.xx" 行）
     *
     * @return 秒（四舍五入），解析不到返回 -1
     */
    private long parseDuration(String ffmpegLog) {
        if (ffmpegLog == null) {
            return -1;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
            .compile("Duration:\\s*(\\d+):(\\d{2}):(\\d{2})(?:\\.(\\d+))?")
            .matcher(ffmpegLog);
        if (!matcher.find()) {
            return -1;
        }
        long seconds = Long.parseLong(matcher.group(1)) * 3600L
            + Long.parseLong(matcher.group(2)) * 60L
            + Long.parseLong(matcher.group(3));
        return seconds;
    }

    /**
     * 上传转码产物：m3u8 播放列表 + ts 分片
     */
    private void uploadOutputs(Path outDir, String prefix) throws Exception {
        List<Path> files;
        try (Stream<Path> stream = Files.list(outDir)) {
            files = stream.sorted(Comparator.comparing(Path::getFileName)).toList();
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            if (name.endsWith(".m3u8")) {
                storageService.putFile(prefix + name, file, "application/vnd.apple.mpegurl");
            } else if (name.endsWith(".ts")) {
                storageService.putFile(prefix + name, file, "video/mp2t");
            }
        }
    }

    private void markSuccess(Long videoId, String hlsUrl) {
        markSuccess(videoId, hlsUrl, null);
    }

    /**
     * 转码成功回写：播放地址 + 状态；durationSeconds 非空时回填课时时长（上传时未填的场景）
     */
    private void markSuccess(Long videoId, String hlsUrl, Long durationSeconds) {
        int updated = videoMapper.update(null, Wrappers.lambdaUpdate(CourseVideo.class)
            .set(CourseVideo::getTranscodeStatus, "SUCCESS")
            .set(CourseVideo::getHlsUrl, hlsUrl)
            .set(CourseVideo::getTranscodeError, null)
            .set(durationSeconds != null && durationSeconds > 0, CourseVideo::getDuration, durationSeconds)
            .eq(CourseVideo::getId, videoId));
        // 时长回填后同步课程总时长统计
        if (updated == 1 && durationSeconds != null && durationSeconds > 0) {
            CourseVideo video = videoMapper.selectById(videoId);
            if (video != null) {
                Long total = videoMapper.selectList(Wrappers.lambdaQuery(CourseVideo.class)
                        .eq(CourseVideo::getCourseId, video.getCourseId()))
                    .stream().mapToLong(v -> v.getDuration() == null ? 0 : v.getDuration()).sum();
                courseMapper.update(Wrappers.lambdaUpdate(org.dromara.quiz.domain.Course.class)
                    .set(org.dromara.quiz.domain.Course::getTotalDuration, total)
                    .eq(org.dromara.quiz.domain.Course::getId, video.getCourseId()));
            }
        }
    }

    private void markFailed(Long videoId, String reason) {
        videoMapper.update(null, Wrappers.lambdaUpdate(CourseVideo.class)
            .set(CourseVideo::getTranscodeStatus, "FAILED")
            .set(CourseVideo::getTranscodeError, StrUtil.subPre(StrUtil.nullToEmpty(reason).replaceAll("\\s+", " "), 500))
            .eq(CourseVideo::getId, videoId));
    }

    private void markPending(Long videoId, String reason) {
        videoMapper.update(null, Wrappers.lambdaUpdate(CourseVideo.class)
            .set(CourseVideo::getTranscodeStatus, "PENDING")
            .set(StrUtil.isNotBlank(reason), CourseVideo::getTranscodeError, reason)
            .eq(CourseVideo::getId, videoId));
    }

    /**
     * 异常信息摘要（失败原因落库用）
     */
    private String summarize(Exception e) {
        String message = e.getMessage();
        return StrUtil.blankToDefault(message, e.getClass().getSimpleName());
    }

    /**
     * 截取字符串尾部（ffmpeg 日志摘要用）
     */
    private String tail(String text, int length) {
        if (text == null || text.length() <= length) {
            return StrUtil.nullToEmpty(text);
        }
        return text.substring(text.length() - length);
    }

    private void cleanup(Path workDir) {
        if (workDir == null) {
            return;
        }
        try (Stream<Path> stream = Files.walk(workDir)) {
            stream.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        } catch (Exception e) {
            log.warn("转码临时目录清理失败 {}：{}", workDir, e.getMessage());
        }
    }
}

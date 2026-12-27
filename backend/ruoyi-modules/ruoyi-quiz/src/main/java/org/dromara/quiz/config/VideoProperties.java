package org.dromara.quiz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 视频模块配置（quiz.video 配置段）
 * <p>
 * 覆盖两块能力：
 * 1. 转码执行器（FR-AV02）：MinIO 源视频 → ffmpeg HLS 720P 的调度与参数；
 * 2. HLS 播放鉴权（FR-V08/AV07）：m3u8 入口短时 token 的密钥与有效期。
 */
@Data
@Component
@ConfigurationProperties(prefix = "quiz.video")
public class VideoProperties {

    /**
     * HLS 播放入口 token 签名密钥（play-auth 签发、playlist.m3u8 验签共用；
     * 生产环境必须替换为随机长串，泄露则防盗链失效）
     */
    private String playTokenSecret = "quiz-video-play-secret-dev";

    /**
     * HLS 播放入口 token 有效期（分钟）：m3u8 地址本身短时有效，
     * 分片为 MinIO presigned 短时 URL（quiz.minio.presign-expire-minutes）
     */
    private int playTokenExpireMinutes = 30;

    /**
     * 转码执行器配置
     */
    private final Transcode transcode = new Transcode();

    @Data
    public static class Transcode {

        /**
         * 是否启用转码定时任务（true 时按 cron 轮询 PENDING 队列）
         */
        private boolean enabled = true;

        /**
         * ffmpeg 可执行文件路径（默认 PATH 查找）
         */
        private String ffmpegPath = "ffmpeg";

        /**
         * 每轮最多处理的课时数（转码为 CPU 密集操作，串行小批量防打满机器）
         */
        private int batchSize = 2;

        /**
         * HLS 分片时长（秒）
         */
        private int segmentSeconds = 10;

        /**
         * 转码目标分辨率高度（px），MVP 固定 720P 单档
         */
        private int height = 720;

        /**
         * 单次转码 ffmpeg 超时（分钟）：超时按失败处理
         */
        private int ffmpegTimeoutMinutes = 90;

        /**
         * PROCESSING 卡死恢复阈值（分钟）：进程崩溃导致状态悬置，
         * 超过该时长未更新的 PROCESSING 由补偿任务重置回 PENDING
         */
        private int processingTimeoutMinutes = 30;
    }
}

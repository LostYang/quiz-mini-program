package org.dromara.quiz.task;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.quiz.service.VideoTranscodeService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 视频转码执行定时任务（FR-AV02/AV13）
 * <p>
 * 每轮先做 PROCESSING 卡死恢复（进程崩溃补偿，L1713 转码状态同步），
 * 再扫描 PENDING 队列按小批量转码（MinIO → ffmpeg 720P HLS → MinIO）。
 * <p>
 * 与虚拟支付对账任务一致采用 Spring @Scheduled 轻量实现（项目未启用 snail-job）；
 * 通过 quiz.video.transcode.enabled 开关与 quiz.video.transcode.cron 频率控制。
 *
 * @author quiz
 */
@Slf4j
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "quiz.video.transcode", name = "enabled", havingValue = "true", matchIfMissing = true)
@Component
public class VideoTranscodeTask {

    private final VideoTranscodeService videoTranscodeService;

    /**
     * 每分钟一轮：卡死恢复 + 转码一批（批量上限见 quiz.video.transcode.batch-size）
     */
    @Scheduled(cron = "${quiz.video.transcode.cron:0 */1 * * * ?}")
    public void transcodePending() {
        try {
            int recovered = videoTranscodeService.recoverStuck();
            if (recovered > 0) {
                log.warn("转码状态补偿：{} 个 PROCESSING 超时课时已重置为待转码", recovered);
            }
            int success = videoTranscodeService.processPending();
            if (success > 0) {
                log.info("视频转码本轮完成 {} 个课时", success);
            }
        } catch (Exception e) {
            log.error("视频转码任务执行异常：{}", e.getMessage(), e);
        }
    }
}

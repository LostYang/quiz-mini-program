package org.dromara.quiz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MinIO 视频存储配置（quiz.minio 配置段）
 * <p>
 * 视频存储方案（Q-03 已确认）：自建 MinIO 私有 bucket + 后端播放鉴权 + presigned 临时 URL。
 * 不直接复用 common-oss：该模块面向 sys_oss 系统配置表体系，学员端视频需要独立的
 * 私有桶与短时签名策略，故在 quiz 模块内用 MinIO 官方 SDK 轻量封装。
 */
@Data
@Component
@ConfigurationProperties(prefix = "quiz.minio")
public class MinioProperties {

    /**
     * MinIO 内网 endpoint（后端签名用），如 http://127.0.0.1:9100
     */
    private String endpoint = "http://127.0.0.1:9100";

    /**
     * 访问账号
     */
    private String accessKey = "minioadmin";

    /**
     * 访问密钥
     */
    private String secretKey = "minioadmin123";

    /**
     * 视频私有 bucket（禁止匿名读，播放必须走签名 URL）
     */
    private String bucket = "quiz-video";

    /**
     * 播放签名 URL 有效期（分钟），FR-V16 防盗链：过期即失效
     */
    private int presignExpireMinutes = 120;

    /**
     * 对外访问 endpoint（可选）：签名 URL 生成后替换为该 scheme://host[:port]，
     * 用于生产环境浏览器经 Nginx/域名访问 MinIO；不配置则与 endpoint 一致
     */
    private String publicEndpoint;

    /**
     * 头像公开 bucket（匿名只读）：头像需长期稳定可访问，不走签名 URL
     */
    private String avatarBucket = "quiz-avatar";

    /**
     * 头像对外访问前缀：纯路径（如 /minio-avatar，同源代理转发 MinIO）或完整域名；
     * 头像 URL 落库该前缀 + objectKey，小程序端展示时拼接请求 BASE_URL
     */
    private String avatarPublicEndpoint = "/minio-avatar";
}

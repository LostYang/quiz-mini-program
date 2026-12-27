package org.dromara.quiz.service;

import cn.hutool.core.util.IdUtil;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.config.MinioProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * 视频对象存储服务（MinIO）
 * <p>
 * 职责边界：只负责「私有桶读写 + 短时签名 URL」，不负责播放鉴权（在 AppVideoServiceImpl）。
 * <p>
 * 安全设计（FR-V15/V16）：
 * 1. bucket 私有，无匿名读；前端拿到的永远是带签名、会过期的 URL；
 * 2. file_url 落库只存 objectKey，不存可长期访问的裸地址；
 * 3. 生产环境通过 publicEndpoint 把签名 URL 换成对外域名（Nginx 反代 MinIO）。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class VideoStorageService {

    private final MinioProperties properties;
    private MinioClient client;

    @PostConstruct
    public void init() {
        client = MinioClient.builder()
            .endpoint(properties.getEndpoint())
            .credentials(properties.getAccessKey(), properties.getSecretKey())
            .build();
        try {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(properties.getBucket()).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(properties.getBucket()).build());
                log.info("MinIO 视频桶[{}]已创建（私有）", properties.getBucket());
            }
        } catch (Exception e) {
            // 启动期不阻断应用：MinIO 未就绪时仅上传/签名时报错
            log.warn("MinIO 初始化失败（{}）：{}", properties.getEndpoint(), e.getMessage());
        }
    }

    /**
     * 上传视频文件，返回 objectKey（调用方写入 course_video.file_url）
     */
    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("视频文件不能为空");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!original.endsWith(".mp4") && !original.endsWith(".m3u8") && !original.endsWith(".mov")) {
            throw new ServiceException("仅支持 mp4 / mov 视频文件");
        }
        String suffix = original.substring(original.lastIndexOf('.'));
        String objectKey = "video/" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
            + "/" + IdUtil.fastSimpleUUID() + suffix;
        try (InputStream in = file.getInputStream()) {
            client.putObject(PutObjectArgs.builder()
                .bucket(properties.getBucket())
                .object(objectKey)
                .stream(in, file.getSize(), -1)
                .contentType(file.getContentType() == null ? "video/mp4" : file.getContentType())
                .build());
            log.info("视频上传成功：bucket={}, key={}, size={}", properties.getBucket(), objectKey, file.getSize());
            return objectKey;
        } catch (Exception e) {
            log.error("视频上传失败：{}", e.getMessage(), e);
            throw new ServiceException("视频上传失败，请检查 MinIO 服务");
        }
    }

    /**
     * 下载对象到本地文件（转码执行器取源视频用）
     *
     * @param objectKey 对象键（course_video.file_url / hls_url）
     * @param target    本地目标路径（不存在则创建）
     */
    public void download(String objectKey, Path target) {
        try (InputStream in = client.getObject(GetObjectArgs.builder()
            .bucket(properties.getBucket())
            .object(objectKey)
            .build())) {
            Files.createDirectories(target.getParent());
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            log.error("MinIO 下载失败 key={}：{}", objectKey, e.getMessage());
            throw new ServiceException("视频源文件读取失败，请确认 MinIO 服务可用");
        }
    }

    /**
     * 上传本地文件（转码产物 m3u8/ts 入桶）
     *
     * @param objectKey   对象键
     * @param file        本地文件
     * @param contentType MIME 类型（m3u8 为 application/vnd.apple.mpegurl，ts 为 video/mp2t）
     */
    public void putFile(String objectKey, Path file, String contentType) {
        try (InputStream in = Files.newInputStream(file)) {
            client.putObject(PutObjectArgs.builder()
                .bucket(properties.getBucket())
                .object(objectKey)
                .stream(in, Files.size(file), -1)
                .contentType(contentType)
                .build());
        } catch (Exception e) {
            log.error("MinIO 上传失败 key={}：{}", objectKey, e.getMessage());
            throw new ServiceException("转码产物上传失败，请确认 MinIO 服务可用");
        }
    }

    /**
     * 读取对象文本内容（HLS 播放列表动态重写用，m3u8 为 UTF-8 文本）
     */
    public String readText(String objectKey) {
        try (InputStream in = client.getObject(GetObjectArgs.builder()
            .bucket(properties.getBucket())
            .object(objectKey)
            .build())) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("MinIO 读取失败 key={}：{}", objectKey, e.getMessage());
            throw new ServiceException("播放列表读取失败，请稍后重试");
        }
    }

    /**
     * 生成短时签名播放 URL（私有对象）
     *
     * @param objectKey course_video.file_url 中的对象键
     * @return 带签名与过期时间的播放地址
     */
    public String presignPlayUrl(String objectKey) {
        try {
            String url = client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(Method.GET)
                .bucket(properties.getBucket())
                .object(objectKey)
                .expiry(properties.getPresignExpireMinutes() * 60)
                .build());
            return replaceEndpoint(url);
        } catch (Exception e) {
            log.error("视频签名失败 key={}：{}", objectKey, e.getMessage(), e);
            throw new ServiceException("播放地址签发失败，请稍后重试");
        }
    }

    /**
     * 签名 URL 的 host 替换为对外 endpoint（生产 Nginx/CDN 反代场景）
     * <p>
     * publicEndpoint 支持两种形态：
     * 1. 完整域名（可带部署子路径），如 https://cdn.example.com/quiz-video —— 替换为该绝对地址；
     * 2. 纯路径（无 scheme），如 /minio-video —— 返回相对 URL，与页面任意 origin 同源，
     *    适配 H5 本地联调的 Vite 同源代理（见 miniprogram/vite.config.js）。
     * <p>
     * 注意：必须纯字符串拼接，不能用 URI 多参构造器——它会对 query 再编码一次，
     * 破坏 SigV4 签名参数（%2F 被编成 %252F 导致 Credential 校验失败）。
     */
    private String replaceEndpoint(String url) {
        if (properties.getPublicEndpoint() == null || properties.getPublicEndpoint().isBlank()) {
            return url;
        }
        try {
            URI origin = URI.create(url);
            String endpoint = properties.getPublicEndpoint().trim();
            String tail = origin.getRawPath()
                + (origin.getRawQuery() == null ? "" : "?" + origin.getRawQuery());
            if (!endpoint.startsWith("http://") && !endpoint.startsWith("https://")) {
                // 纯路径前缀：返回相对 URL（同源代理转发）
                String basePath = endpoint.replaceAll("/+$", "");
                return basePath + tail;
            }
            URI target = URI.create(endpoint);
            String basePath = target.getRawPath() == null ? "" : target.getRawPath().replaceAll("/+$", "");
            return new StringBuilder(target.getScheme()).append("://").append(target.getRawAuthority())
                .append(basePath).append(tail).toString();
        } catch (Exception e) {
            log.warn("publicEndpoint 替换失败，返回原签名 URL：{}", e.getMessage());
            return url;
        }
    }
}

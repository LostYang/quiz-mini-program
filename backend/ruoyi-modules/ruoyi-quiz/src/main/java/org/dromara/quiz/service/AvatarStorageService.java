package org.dromara.quiz.service;

import cn.hutool.core.util.IdUtil;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.config.MinioProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * 学员头像对象存储服务（MinIO 公开桶）
 * <p>
 * 职责边界：头像与视频不同——需要长期稳定可访问的 URL（小程序 image 直接加载），
 * 因此使用独立匿名只读桶，不走播放签名体系；上传仅限登录学员，容量与格式受限。
 * <p>
 * 落库约定：app_user.avatar 存「公开前缀 + objectKey」的完整路径（相对或绝对），
 * 小程序端展示时若为相对路径拼接请求 BASE_URL（同 /api 代理约定）。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AvatarStorageService {

    private static final long MAX_SIZE = 2 * 1024 * 1024;
    private static final List<String> ALLOWED_EXT = List.of("jpg", "jpeg", "png", "webp");

    private final MinioProperties properties;
    private MinioClient client;

    @PostConstruct
    public void init() {
        client = MinioClient.builder()
            .endpoint(properties.getEndpoint())
            .credentials(properties.getAccessKey(), properties.getSecretKey())
            .build();
        try {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(properties.getAvatarBucket()).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(properties.getAvatarBucket()).build());
            }
            // 匿名只读策略：头像 URL 无需签名即可长期访问
            String policy = """
                {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},\
                "Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}"""
                .formatted(properties.getAvatarBucket());
            client.setBucketPolicy(SetBucketPolicyArgs.builder()
                .bucket(properties.getAvatarBucket()).config(policy).build());
        } catch (Exception e) {
            // 启动期不阻断应用：MinIO 未就绪时仅头像上传报错
            log.warn("MinIO 头像桶初始化失败（{}）：{}", properties.getEndpoint(), e.getMessage());
        }
    }

    /**
     * 上传学员头像，返回可落库的公开访问 URL（公开前缀 + objectKey）
     */
    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("头像文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new ServiceException("头像不能超过 2MB");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        int dot = original.lastIndexOf('.');
        String ext = dot < 0 ? "" : original.substring(dot + 1);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new ServiceException("头像仅支持 jpg / png / webp 图片");
        }
        String objectKey = "avatar/" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
            + "/" + IdUtil.fastSimpleUUID() + "." + ext;
        try (InputStream in = file.getInputStream()) {
            client.putObject(PutObjectArgs.builder()
                .bucket(properties.getAvatarBucket())
                .object(objectKey)
                .stream(in, file.getSize(), -1)
                .contentType(file.getContentType() == null ? "image/jpeg" : file.getContentType())
                .build());
            log.info("头像上传成功：bucket={}, key={}, size={}", properties.getAvatarBucket(), objectKey, file.getSize());
            return publicUrl(objectKey);
        } catch (Exception e) {
            log.error("头像上传失败：{}", e.getMessage(), e);
            throw new ServiceException("头像上传失败，请稍后重试");
        }
    }

    /**
     * 生成公开访问 URL：代理前缀 + bucket + objectKey（与视频签名 URL 的
     * publicEndpoint 替换模式一致：同源代理仅去掉代理前缀、保留 bucket 段）
     */
    private String publicUrl(String objectKey) {
        String prefix = properties.getAvatarPublicEndpoint() == null
            || properties.getAvatarPublicEndpoint().isBlank()
            ? "/minio-avatar" : properties.getAvatarPublicEndpoint().trim();
        return prefix.replaceAll("/+$", "") + "/" + properties.getAvatarBucket() + "/" + objectKey;
    }
}

package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 课程视频课时对象 course_video
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_video")
public class CourseVideo extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 章节 id
     */
    private Long chapterId;

    /**
     * 课时标题
     */
    private String title;

    /**
     * 封面 URL
     */
    private String cover;

    /**
     * 时长（秒）
     */
    private Integer duration;

    /**
     * 原始视频地址（私有存储）
     */
    private String fileUrl;

    /**
     * HLS 播放地址（转码后）
     */
    private String hlsUrl;

    /**
     * 是否试看课时：0 否 / 1 是
     */
    private Integer freeTrial;

    /**
     * 转码状态：PENDING 待转码 / PROCESSING 转码中 / SUCCESS 成功 / FAILED 失败
     */
    private String transcodeStatus;

    /**
     * 最近一次转码失败原因（FR-AV13）
     */
    private String transcodeError;

    /**
     * 转码尝试次数（含管理端重试累计）
     */
    private Integer transcodeAttempts;

    /**
     * 视频版本（替换视频保留课时记录）
     */
    private Integer version;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ON 上架 / OFF 下架
     */
    private String status;

}

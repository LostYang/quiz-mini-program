package org.dromara.course.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 课程视频课时表 course_video
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_video")
public class CourseVideo extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 章节ID
     */
    private Long chapterId;

    /**
     * 课时标题
     */
    private String title;

    /**
     * 封面图URL
     */
    private String cover;

    /**
     * 视频时长（秒）
     */
    private Integer duration;

    /**
     * 原始文件地址
     */
    private String fileUrl;

    /**
     * HLS播放地址
     */
    private String hlsUrl;

    /**
     * 是否免费试看（0否 1是）
     */
    private Integer freeTrial;

    /**
     * 排序号
     */
    private Integer sortNum;

    /**
     * 转码状态（NONE/TRANSCODING/DONE/FAILED）
     */
    private String transcodeStatus;

    /**
     * 版本号（内容变更审计）
     */
    private Integer version;

    /**
     * 状态（0正常 1停用）
     */
    private String status;

    /**
     * 删除标志（0存在 1删除）
     */
    @TableLogic
    private String delFlag;

}
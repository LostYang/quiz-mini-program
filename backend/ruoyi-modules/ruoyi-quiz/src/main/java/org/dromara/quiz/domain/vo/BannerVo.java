package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Banner;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 首页 Banner 视图对象（banner）
 */
@Data
@AutoMapper(target = Banner.class)
public class BannerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 图片 URL
     */
    private String image;

    /**
     * 跳转类型：COURSE 课程 / ANNOUNCEMENT 公告 / NONE 无跳转
     */
    private String linkType;

    /**
     * 跳转目标（课程 id 或公告 id）
     */
    private String linkValue;

    /**
     * 标题
     */
    private String title;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ON 上线 / OFF 下线
     */
    private String status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

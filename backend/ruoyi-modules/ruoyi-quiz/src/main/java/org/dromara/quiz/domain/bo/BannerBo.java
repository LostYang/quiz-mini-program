package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.Banner;

import java.io.Serial;
import java.io.Serializable;

/**
 * 首页 Banner 业务对象（banner）
 */
@Data
@AutoMapper(target = Banner.class, reverseConvertGenerate = false)
public class BannerBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 图片 URL
     */
    @NotBlank(message = "图片地址不能为空")
    @Size(max = 500, message = "图片地址不能超过500个字符")
    private String image;

    /**
     * 跳转类型：COURSE 课程 / ANNOUNCEMENT 公告 / NONE 无跳转
     */
    @Pattern(regexp = "COURSE|ANNOUNCEMENT|NONE", message = "跳转类型仅支持 COURSE/ANNOUNCEMENT/NONE")
    private String linkType;

    /**
     * 跳转目标（课程 id 或公告 id）
     */
    @Size(max = 128, message = "跳转目标不能超过128个字符")
    private String linkValue;

    /**
     * 标题
     */
    @Size(max = 64, message = "标题不能超过64个字符")
    private String title;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ON 上线 / OFF 下线
     */
    private String status;
}

package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 首页 Banner 对象 banner
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("banner")
public class Banner extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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

}

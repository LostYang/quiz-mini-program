package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Announcement;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 公告视图对象（announcement）
 */
@Data
@AutoMapper(target = Announcement.class)
public class AnnouncementVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容（富文本）
     */
    private String content;

    /**
     * 开始展示时间
     */
    private LocalDateTime startAt;

    /**
     * 结束展示时间
     */
    private LocalDateTime endAt;

    /**
     * 状态：ON 上线 / OFF 下线
     */
    private String status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

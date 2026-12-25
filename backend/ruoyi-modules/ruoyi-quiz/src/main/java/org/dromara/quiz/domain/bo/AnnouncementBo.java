package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.Announcement;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 公告业务对象（announcement）
 */
@Data
@AutoMapper(target = Announcement.class, reverseConvertGenerate = false)
public class AnnouncementBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 标题
     */
    @NotBlank(message = "公告标题不能为空")
    @Size(max = 128, message = "公告标题不能超过128个字符")
    private String title;

    /**
     * 内容（富文本）
     */
    @NotBlank(message = "公告内容不能为空")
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
}

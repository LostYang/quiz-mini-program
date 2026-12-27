package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订阅消息模板视图（管理端，含有效订阅人数统计）
 *
 * @author quiz
 */
@Data
public class MessageTemplateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 订阅场景：LEARN_REMIND / EXAM_REMIND / NEW_COURSE
     */
    private String scene;

    /**
     * 场景名称
     */
    private String name;

    /**
     * 微信订阅消息模板 id（未回填时为 null）
     */
    private String templateId;

    /**
     * 状态：ON 启用 / OFF 停用
     */
    private String status;

    /**
     * 备注（模板字段说明等）
     */
    private String remark;

    /**
     * 有效订阅人数（该场景剩余额度 > 0 的学员数）
     */
    private Long subscribeCount;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

}

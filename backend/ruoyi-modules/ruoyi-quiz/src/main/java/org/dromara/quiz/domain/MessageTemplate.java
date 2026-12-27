package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.vo.MessageTemplateVo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订阅消息模板对象 message_template
 *
 * @author quiz
 */
@Data
@AutoMapper(target = MessageTemplateVo.class)
@TableName("message_template")
public class MessageTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订阅场景：LEARN_REMIND 学习提醒 / EXAM_REMIND 考试提醒 / NEW_COURSE 新课上线
     */
    private String scene;

    /**
     * 场景名称（展示用）
     */
    private String name;

    /**
     * 微信订阅消息模板 id（公众平台申请后回填）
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
     * 逻辑删除：0 否 / 1 是
     */
    private Integer deleted;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}

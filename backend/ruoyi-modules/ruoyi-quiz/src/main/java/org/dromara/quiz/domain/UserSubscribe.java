package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学员订阅关系对象 user_subscribe
 *
 * @author quiz
 */
@Data
@TableName("user_subscribe")
public class UserSubscribe implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 订阅场景（同 message_template.scene）
     */
    private String scene;

    /**
     * 剩余可下发次数（微信一次性订阅：前端授权一次 +1，下发成功 -1）
     */
    private Integer times;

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

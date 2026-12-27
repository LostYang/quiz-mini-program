package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订阅消息下发日志对象 message_send_log
 *
 * @author quiz
 */
@Data
@TableName("message_send_log")
public class MessageSendLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订阅场景
     */
    private String scene;

    /**
     * 下发使用的模板 id
     */
    private String templateId;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 接收者 openid
     */
    private String openid;

    /**
     * 消息内容摘要（thing1 文案，如课程名/提醒语）
     */
    private String content;

    /**
     * 微信返回 errcode（43101=用户未订阅或额度不足）
     */
    private Integer errcode;

    /**
     * 微信返回 errmsg（含本地失败原因）
     */
    private String errmsg;

    /**
     * 状态：SUCCESS 成功 / FAIL 失败 / SKIP 联调跳过（mock 模式）
     */
    private String status;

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

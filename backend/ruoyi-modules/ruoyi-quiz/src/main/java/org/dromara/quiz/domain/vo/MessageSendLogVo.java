package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订阅消息下发日志视图（管理端）
 *
 * @author quiz
 */
@Data
public class MessageSendLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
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
     * 学员昵称（关联填充）
     */
    private String userNickname;

    /**
     * 接收者 openid
     */
    private String openid;

    /**
     * 消息内容摘要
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
     * 状态：SUCCESS 成功 / FAIL 失败 / SKIP 联调跳过
     */
    private String status;

    /**
     * 下发时间
     */
    private LocalDateTime createdAt;

}

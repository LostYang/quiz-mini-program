package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 订阅消息批量下发结果（管理端）
 *
 * @author quiz
 */
@Data
public class MsgSendResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订阅场景
     */
    private String scene;

    /**
     * 本次下发人数（订阅且有额度的学员数）
     */
    private Integer total;

    /**
     * 成功数（微信 errcode=0，额度 -1）
     */
    private Integer success;

    /**
     * 失败数（含用户未订阅/额度不足）
     */
    private Integer fail;

    /**
     * 联调跳过数（mock 模式仅记日志）
     */
    private Integer skip;

}

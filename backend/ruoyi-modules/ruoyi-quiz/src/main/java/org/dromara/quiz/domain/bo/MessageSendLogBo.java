package org.dromara.quiz.domain.bo;

import lombok.Data;

/**
 * 订阅消息下发日志查询条件 bo
 *
 * @author quiz
 */
@Data
public class MessageSendLogBo {

    /**
     * 订阅场景：LEARN_REMIND / EXAM_REMIND / NEW_COURSE
     */
    private String scene;

    /**
     * 状态：SUCCESS 成功 / FAIL 失败 / SKIP 联调跳过
     */
    private String status;

    /**
     * 学员 id
     */
    private Long userId;

}

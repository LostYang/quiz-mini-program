package org.dromara.quiz.domain.bo;

import lombok.Data;

/**
 * 订阅消息模板查询条件 bo
 *
 * @author quiz
 */
@Data
public class MessageTemplateBo {

    /**
     * 订阅场景：LEARN_REMIND / EXAM_REMIND / NEW_COURSE
     */
    private String scene;

    /**
     * 状态：ON 启用 / OFF 停用
     */
    private String status;

}

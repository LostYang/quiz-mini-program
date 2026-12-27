package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序端订阅场景视图（设置页「消息订阅」列表）
 *
 * @author quiz
 */
@Data
public class AppSubscribeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订阅场景：LEARN_REMIND / EXAM_REMIND / NEW_COURSE
     */
    private String scene;

    /**
     * 场景名称（展示用）
     */
    private String name;

    /**
     * 微信订阅消息模板 id（未回填时为 null，前端不可发起授权）
     */
    private String templateId;

    /**
     * 当前学员剩余可接收次数（一次性订阅额度）
     */
    private Integer times;

}

package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 订阅消息下发 bo（管理端手动下发：新课上线带课程，学习/考试提醒带文案）
 *
 * @author quiz
 */
@Data
public class MsgSendBo {

    /**
     * 订阅场景：LEARN_REMIND / EXAM_REMIND / NEW_COURSE
     */
    @NotBlank(message = "下发场景不能为空")
    private String scene;

    /**
     * 课程 id（scene=NEW_COURSE 时必填，thing1 取课程名称）
     */
    private Long courseId;

    /**
     * 提醒内容（scene=LEARN_REMIND/EXAM_REMIND 时必填，≤20 字作为 thing1）
     */
    @Size(max = 20, message = "提醒内容不能超过 20 字")
    private String content;

}

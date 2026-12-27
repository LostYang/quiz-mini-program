package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 小程序订阅授权结果上报 bo（uni.requestSubscribeMessage 回调结果）
 *
 * @author quiz
 */
@Data
public class AppSubscribeReportBo {

    /**
     * 订阅场景：LEARN_REMIND / EXAM_REMIND / NEW_COURSE
     */
    @NotBlank(message = "订阅场景不能为空")
    private String scene;

    /**
     * 用户是否接受授权：true=accept（额度 +1）/ 其他（reject/ban，不发放额度）
     */
    @NotNull(message = "授权结果不能为空")
    private Boolean accept;

}

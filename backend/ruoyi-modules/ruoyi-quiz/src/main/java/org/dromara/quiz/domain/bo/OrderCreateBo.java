package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学员下单入参（POST /api/order）
 */
@Data
public class OrderCreateBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课程 id（收费课程）
     */
    @NotNull(message = "课程不能为空")
    private Long courseId;
}

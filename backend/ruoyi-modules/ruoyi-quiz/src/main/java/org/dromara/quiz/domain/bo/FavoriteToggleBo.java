package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 收藏/取消收藏入参（POST /api/favorite/toggle）
 */
@Data
public class FavoriteToggleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id
     */
    @NotNull(message = "题目 id 不能为空")
    private Long questionId;
}

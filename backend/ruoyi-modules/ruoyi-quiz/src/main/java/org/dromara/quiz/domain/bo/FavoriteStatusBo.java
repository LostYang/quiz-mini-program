package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 批量查询收藏状态入参（POST /api/favorite/status）
 */
@Data
public class FavoriteStatusBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id 集合（练习页一次会话题目，最多 100 个）
     */
    @NotEmpty(message = "题目 id 不能为空")
    @Size(max = 100, message = "单次最多查询 100 道题")
    private List<Long> questionIds;
}

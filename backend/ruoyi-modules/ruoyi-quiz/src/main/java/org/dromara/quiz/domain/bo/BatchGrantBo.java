package org.dromara.quiz.domain.bo;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 批量开通学员提交（FR-AU05：粘贴手机号名单或 Excel 导入后由前端组装）
 *
 * @author quiz
 */
@Data
public class BatchGrantBo {

    /**
     * 课程 id
     */
    @NotNull(message = "课程 id 不能为空")
    private Long courseId;

    /**
     * 开通来源：OFFLINE 线下收费 / GIFT 赠课 / MANUAL 人工调整
     */
    @NotBlank(message = "开通来源不能为空")
    private String source;

    /**
     * 手机号名单（单批上限 500）
     */
    @Size(max = 500, message = "单批手机号数量不能超过 500")
    private List<String> phones;
}

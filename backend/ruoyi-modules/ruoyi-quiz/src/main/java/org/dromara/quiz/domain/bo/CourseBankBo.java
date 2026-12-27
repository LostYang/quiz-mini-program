package org.dromara.quiz.domain.bo;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * 课程-题库绑定提交项（管理端整体覆盖保存，FR-CC06）
 */
@Data
public class CourseBankBo {

    /**
     * 题库 id
     */
    @NotNull(message = "题库 id 不能为空")
    private Long bankId;

    /**
     * 是否主题库：0 否 / 1 是（同一课程至多一个）
     */
    private Integer isPrimary;

    /**
     * 排序号
     */
    private Integer sort;
}

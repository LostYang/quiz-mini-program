package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学员端纠错提交（FR-C11/FR-F12）
 *
 * @author quiz
 */
@Data
public class AppFeedbackSubmitBo {

    /**
     * 题目 id
     */
    @NotNull(message = "题目不能为空")
    private Long questionId;

    /**
     * 纠错类型：ANSWER 答案错误 / ANALYSIS 解析错误 / TYPO 错别字 / IMAGE 图片问题 / OTHER 其他
     */
    @NotBlank(message = "请选择纠错类型")
    private String type;

    /**
     * 问题描述
     */
    @NotBlank(message = "请描述问题")
    @Size(max = 1000, message = "问题描述不能超过 1000 字")
    private String content;
}

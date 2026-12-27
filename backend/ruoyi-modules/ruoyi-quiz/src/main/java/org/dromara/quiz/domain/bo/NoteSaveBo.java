package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 保存笔记入参（POST /api/note/save，FR-G08：每题一条，重复保存覆盖更新）
 */
@Data
public class NoteSaveBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id
     */
    @NotNull(message = "题目 id 不能为空")
    private Long questionId;

    /**
     * 笔记内容（清空笔记请调用删除接口）
     */
    @NotBlank(message = "笔记内容不能为空")
    @Size(max = 2000, message = "笔记内容不能超过 2000 字")
    private String content;

}

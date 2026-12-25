package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.QuestionBank;

import java.io.Serial;
import java.io.Serializable;

/**
 * 题库管理业务对象（question_bank）
 */
@Data
@AutoMapper(target = QuestionBank.class, reverseConvertGenerate = false)
public class QuestionBankBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 科目 id
     */
    @NotNull(message = "科目不能为空")
    private Long subjectId;

    /**
     * 题库名称
     */
    @NotBlank(message = "题库名称不能为空")
    @Size(max = 128, message = "题库名称不能超过128个字符")
    private String name;

    /**
     * 封面 URL
     */
    @Size(max = 500, message = "封面地址不能超过500个字符")
    private String cover;

    /**
     * 简介
     */
    @Size(max = 500, message = "简介不能超过500个字符")
    private String description;

    /**
     * 状态：ON 上架 / OFF 下架
     */
    private String status;
}

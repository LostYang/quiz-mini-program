package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.Subject;

import java.io.Serial;
import java.io.Serializable;

/**
 * 科目业务对象（subject）
 */
@Data
@AutoMapper(target = Subject.class, reverseConvertGenerate = false)
public class SubjectBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 工种 id
     */
    @NotNull(message = "工种不能为空")
    private Long workTypeId;

    /**
     * 科目名称，如：安全生产理论知识、法律法规
     */
    @NotBlank(message = "科目名称不能为空")
    @Size(max = 64, message = "科目名称不能超过64个字符")
    private String name;

    /**
     * 科目编码
     */
    @Size(max = 32, message = "科目编码不能超过32个字符")
    private String code;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ENABLED 启用 / DISABLED 停用
     */
    private String status;
}

package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.TrainingProject;

import java.io.Serial;
import java.io.Serializable;

/**
 * 培训项目业务对象（training_project）
 */
@Data
@AutoMapper(target = TrainingProject.class, reverseConvertGenerate = false)
public class TrainingProjectBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 项目名称，如：特种作业、消防安全操作员
     */
    @NotBlank(message = "项目名称不能为空")
    @Size(max = 64, message = "项目名称不能超过64个字符")
    private String name;

    /**
     * 项目编码
     */
    @NotBlank(message = "项目编码不能为空")
    @Size(max = 32, message = "项目编码不能超过32个字符")
    private String code;

    /**
     * 简介
     */
    @Size(max = 500, message = "简介不能超过500个字符")
    private String description;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ENABLED 启用 / DISABLED 停用
     */
    private String status;
}

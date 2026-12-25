package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.WorkType;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工种业务对象（work_type）
 */
@Data
@AutoMapper(target = WorkType.class, reverseConvertGenerate = false)
public class WorkTypeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 培训项目 id
     */
    @NotNull(message = "培训项目不能为空")
    private Long projectId;

    /**
     * 工种名称，如：低压电工、消防设施操作员
     */
    @NotBlank(message = "工种名称不能为空")
    @Size(max = 64, message = "工种名称不能超过64个字符")
    private String name;

    /**
     * 工种编码
     */
    @NotBlank(message = "工种编码不能为空")
    @Size(max = 32, message = "工种编码不能超过32个字符")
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

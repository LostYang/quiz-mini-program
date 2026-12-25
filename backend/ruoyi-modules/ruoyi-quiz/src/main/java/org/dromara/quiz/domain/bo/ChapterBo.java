package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.Chapter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 题库章节/知识点业务对象（chapter）
 */
@Data
@AutoMapper(target = Chapter.class, reverseConvertGenerate = false)
public class ChapterBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 题库 id
     */
    @NotNull(message = "题库不能为空")
    private Long bankId;

    /**
     * 父章节 id，0 为根章节（默认 0）
     */
    private Long parentId;

    /**
     * 章节/知识点名称
     */
    @NotBlank(message = "章节名称不能为空")
    @Size(max = 128, message = "章节名称不能超过128个字符")
    private String name;

    /**
     * 排序号
     */
    private Integer sort;
}

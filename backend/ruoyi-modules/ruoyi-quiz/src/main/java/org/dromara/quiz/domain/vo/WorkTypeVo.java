package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.WorkType;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工种视图对象（work_type，学员端目录树用）
 */
@Data
@AutoMapper(target = WorkType.class)
public class WorkTypeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 培训项目 id
     */
    private Long projectId;

    /**
     * 培训项目名称（关联查询填充）
     */
    private String projectName;

    /**
     * 工种名称
     */
    private String name;

    /**
     * 排序号
     */
    private Integer sort;
}

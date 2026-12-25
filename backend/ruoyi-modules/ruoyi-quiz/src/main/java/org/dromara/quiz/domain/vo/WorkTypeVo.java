package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.WorkType;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工种视图对象（work_type，学员端目录树与管理端共用）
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
     * 工种编码
     */
    private String code;

    /**
     * 简介
     */
    private String description;

    /**
     * 状态：ENABLED 启用 / DISABLED 停用
     */
    private String status;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.TrainingProject;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 培训项目视图对象（training_project）
 */
@Data
@AutoMapper(target = TrainingProject.class)
public class TrainingProjectVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 项目名称，如：特种作业、消防安全操作员
     */
    private String name;

    /**
     * 项目编码
     */
    private String code;

    /**
     * 简介
     */
    private String description;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ENABLED 启用 / DISABLED 停用
     */
    private String status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

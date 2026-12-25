package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 培训项目对象 training_project
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("training_project")
public class TrainingProject extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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

}

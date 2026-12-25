package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 工种对象 work_type
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("work_type")
public class WorkType extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 培训项目 id
     */
    private Long projectId;

    /**
     * 工种名称，如：低压电工、消防设施操作员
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
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ENABLED 启用 / DISABLED 停用
     */
    private String status;

}

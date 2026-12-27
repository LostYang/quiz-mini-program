package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 课程-题库绑定视图（管理端，FR-CC06）
 */
@Data
public class CourseBankVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绑定 id
     */
    private Long id;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 题库 id
     */
    private Long bankId;

    /**
     * 题库名称
     */
    private String bankName;

    /**
     * 是否主题库：0 否 / 1 是
     */
    private Integer isPrimary;

    /**
     * 排序号
     */
    private Integer sort;
}

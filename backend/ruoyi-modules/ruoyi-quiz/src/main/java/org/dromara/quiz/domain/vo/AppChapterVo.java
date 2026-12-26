package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序端-题库章节视图（课程题库 Tab 列表）
 */
@Data
public class AppChapterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 章节 id
     */
    private Long id;

    /**
     * 题库 id
     */
    private Long bankId;

    /**
     * 章节名称
     */
    private String name;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 该章节在架题目数
     */
    private Long questionCount;
}

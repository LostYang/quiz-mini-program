package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 题库章节/知识点（树形）对象 chapter
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chapter")
public class Chapter extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 题库 id
     */
    private Long bankId;

    /**
     * 父章节 id，0 为根章节
     */
    private Long parentId;

    /**
     * 章节/知识点名称
     */
    private String name;

    /**
     * 排序号
     */
    private Integer sort;

}

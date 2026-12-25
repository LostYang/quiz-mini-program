package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 题库对象 question_bank
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question_bank")
public class QuestionBank extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 科目 id
     */
    private Long subjectId;

    /**
     * 题库名称
     */
    private String name;

    /**
     * 封面 URL
     */
    private String cover;

    /**
     * 简介
     */
    private String description;

    /**
     * 题目数（冗余统计）
     */
    private Integer questionCount;

    /**
     * 状态：ON 上架 / OFF 下架
     */
    private String status;

}

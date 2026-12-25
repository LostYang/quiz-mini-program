package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.QuestionBank;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 题库视图对象（question_bank）
 */
@Data
@AutoMapper(target = QuestionBank.class)
public class QuestionBankVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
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

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

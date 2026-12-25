package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 固定卷题目明细对象 exam_paper_question
 */
@Data
@TableName("exam_paper_question")
public class ExamPaperQuestion implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 试卷 id
     */
    private Long paperId;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 该题分值
     */
    private Integer score;

    /**
     * 排序号
     */
    private Integer sort;

}

package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 课程-题库绑定（一课程可绑多题库）对象 course_bank
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_bank")
public class CourseBank extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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
     * 是否主题库：0 否 / 1 是
     */
    private Integer isPrimary;

    /**
     * 排序号
     */
    private Integer sort;

}

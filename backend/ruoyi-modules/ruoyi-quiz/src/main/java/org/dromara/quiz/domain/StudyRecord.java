package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDate;

/**
 * 学时统计（按日累计）对象 study_record
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("study_record")
public class StudyRecord extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课时 id
     */
    private Long videoId;

    /**
     * 学习日期
     */
    private LocalDate studyDate;

    /**
     * 当日学习时长（秒）
     */
    private Integer durationSeconds;

}

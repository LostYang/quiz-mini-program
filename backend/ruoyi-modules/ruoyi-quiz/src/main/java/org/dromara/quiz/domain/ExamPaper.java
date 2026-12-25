package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 试卷对象 exam_paper
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_paper")
public class ExamPaper extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 蓝图 id
     */
    private Long blueprintId;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 试卷标题
     */
    private String title;

    /**
     * 组卷类型：RANDOM 随机卷 / FIXED 固定卷
     */
    private String paperType;

    /**
     * 固定卷题目快照
     */
    private String snapshotJson;

    /**
     * 状态：ON 启用 / OFF 停用
     */
    private String status;

}

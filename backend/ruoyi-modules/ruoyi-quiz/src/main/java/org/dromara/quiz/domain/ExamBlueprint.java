package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 考试蓝图（真实考试题型/题量/分值/时长/及格线）对象 exam_blueprint
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_blueprint")
public class ExamBlueprint extends QuizEntity {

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
     * 工种 id
     */
    private Long workTypeId;

    /**
     * 蓝图名称，如：低压电工理论模拟考试
     */
    private String name;

    /**
     * 考试时长（分钟）
     */
    private Integer duration;

    /**
     * 总分
     */
    private Integer totalScore;

    /**
     * 及格线
     */
    private Integer passScore;

    /**
     * 组卷规则 [{type,questionCount,scorePerQuestion}]，需满足题量x分值=总分
     */
    private String rulesJson;

    /**
     * 蓝图版本，变更+1
     */
    private Integer version;

    /**
     * 状态：ON 启用 / OFF 停用
     */
    private String status;

}

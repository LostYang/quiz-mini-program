package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.ExamBlueprint;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 考试蓝图视图对象（exam_blueprint）
 */
@Data
@AutoMapper(target = ExamBlueprint.class)
public class ExamBlueprintVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 课程名称（关联查询填充）
     */
    private String courseName;

    /**
     * 工种 id
     */
    private Long workTypeId;

    /**
     * 蓝图名称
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
     * 组卷规则 JSON 数组字符串 [{type,questionCount,scorePerQuestion}]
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

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

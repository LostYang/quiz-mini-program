package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Subject;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 科目视图对象（subject）
 */
@Data
@AutoMapper(target = Subject.class)
public class SubjectVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 工种 id
     */
    private Long workTypeId;

    /**
     * 科目名称，如：安全生产理论知识、法律法规
     */
    private String name;

    /**
     * 科目编码
     */
    private String code;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 状态：ENABLED 启用 / DISABLED 停用
     */
    private String status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 科目对象 subject
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("subject")
public class Subject extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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

}

package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Chapter;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 题库章节/知识点视图对象（chapter）
 * <p>
 * children 为树形结构的子章节列表（查询章节树时内存组装）。
 */
@Data
@AutoMapper(target = Chapter.class)
public class ChapterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 题库 id
     */
    private Long bankId;

    /**
     * 父章节 id，0 为根章节
     */
    private Long parentId;

    /**
     * 章节/知识点名称
     */
    private String name;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 子章节列表（树形组装）
     */
    private List<ChapterVo> children;
}

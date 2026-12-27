package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序端-开始练习业务对象
 */
@Data
public class AppPracticeStartBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课程 id
     */
    @NotNull(message = "课程 id 不能为空")
    private Long courseId;

    /**
     * 题库 id（可选，须为课程绑定题库）
     */
    private Long bankId;

    /**
     * 章节 id（可选，章节练习时指定）
     */
    private Long chapterId;

    /**
     * 练习模式：SEQUENCE 顺序 / RANDOM 随机 / CHAPTER 章节 / WRONG 错题重练 / FAVORITE 收藏练习 / DAILY 每日一练
     */
    @NotBlank(message = "练习模式不能为空")
    private String mode;

    /**
     * 抽题数量（可选；随机练习默认 20，顺序/章节默认全部）
     */
    private Integer count;
}

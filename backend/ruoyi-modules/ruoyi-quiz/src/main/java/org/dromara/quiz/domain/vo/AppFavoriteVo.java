package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学员端收藏夹条目视图对象（FR-G06/G07）
 */
@Data
public class AppFavoriteVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 题型：JUDGE 判断 / SINGLE 单选 / MULTI 多选
     */
    private String questionType;

    /**
     * 题干（纯文本，列表预览用）
     */
    private String stem;

    /**
     * 难度：EASY / MEDIUM / HARD
     */
    private String difficulty;

    /**
     * 归属课程 id（题库绑定的第一个课程）
     */
    private Long courseId;

    /**
     * 归属课程名
     */
    private String courseName;

    /**
     * 收藏时间
     */
    private LocalDateTime favoritedAt;
}

package org.dromara.quiz.domain.vo;

import lombok.Data;
import org.dromara.quiz.domain.model.QuestionOption;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 小程序端-题目视图（不含正确答案与解析）
 */
@Data
public class AppQuestionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目 id
     */
    private Long id;

    /**
     * 题库 id
     */
    private Long bankId;

    /**
     * 章节 id
     */
    private Long chapterId;

    /**
     * 题型：JUDGE 判断 / SINGLE 单选 / MULTI 多选
     */
    private String type;

    /**
     * 题干
     */
    private String stem;

    /**
     * 题干图片 URL 列表（FR-C08，无图为空数组）
     */
    private List<String> stemImages;

    /**
     * 难度：EASY / MEDIUM / HARD
     */
    private String difficulty;

    /**
     * 选项列表（不含正确性标识）
     */
    private List<QuestionOption> options;
}

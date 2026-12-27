package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.Question;

import java.io.Serial;
import java.io.Serializable;

/**
 * 题目管理业务对象（question）
 * <p>
 * type / difficulty 白名单（JUDGE/SINGLE/MULTI/CASE/SHORT_ANSWER、EASY/MEDIUM/HARD）
 * 由控制器手写校验。
 */
@Data
@AutoMapper(target = Question.class, reverseConvertGenerate = false)
public class QuestionBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 题库 id
     */
    @NotNull(message = "题库不能为空")
    private Long bankId;

    /**
     * 章节 id
     */
    private Long chapterId;

    /**
     * 题型：JUDGE 判断 / SINGLE 单选 / MULTI 多选 / CASE 案例 / SHORT_ANSWER 简答
     */
    @NotBlank(message = "题型不能为空")
    private String type;

    /**
     * 题干（富文本，支持图片）
     */
    @NotBlank(message = "题干不能为空")
    private String stem;

    /**
     * 题干图片 URL 数组（JSON 字符串，FR-C08）
     */
    private String stemImages;

    /**
     * 选项数组 [{key,content,isCorrect,sort,image}]
     */
    private String optionsJson;

    /**
     * 正确答案（如 ["A","B"]，判断 ["R"]，简答参考答案数组）
     */
    private String answerJson;

    /**
     * 解析（富文本）
     */
    private String analysis;

    /**
     * 解析图片 URL 数组（JSON 字符串，FR-C08）
     */
    private String analysisImages;

    /**
     * 难度：EASY 简单 / MEDIUM 中等 / HARD 困难（默认 MEDIUM）
     */
    private String difficulty;

    /**
     * 来源（自建/机构/大纲版本等）
     */
    @Size(max = 128, message = "来源不能超过128个字符")
    private String source;

    /**
     * 考试大纲版本
     */
    @Size(max = 32, message = "考试大纲版本不能超过32个字符")
    private String syllabusVersion;

    /**
     * 状态：DRAFT 草稿 / PUBLISHED 已发布 / OFF 已下架（默认 DRAFT）
     */
    private String status;
}

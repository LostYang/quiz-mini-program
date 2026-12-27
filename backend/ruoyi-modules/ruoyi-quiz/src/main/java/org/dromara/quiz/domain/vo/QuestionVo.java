package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Question;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 题目视图对象（question）
 * <p>
 * optionsJson / answerJson 与实体一致为 JSON 字符串原样返回，由前端解析。
 */
@Data
@AutoMapper(target = Question.class)
public class QuestionVo implements Serializable {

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
     * 章节 id
     */
    private Long chapterId;

    /**
     * 题型：JUDGE 判断 / SINGLE 单选 / MULTI 多选 / CASE 案例 / SHORT_ANSWER 简答
     */
    private String type;

    /**
     * 题干（富文本，支持图片）
     */
    private String stem;

    /**
     * 题干图片 URL 数组（JSON 字符串原样返回，由前端解析，FR-C08）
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
     * 解析图片 URL 数组（JSON 字符串原样返回，由前端解析，FR-C08）
     */
    private String analysisImages;

    /**
     * 难度：EASY 简单 / MEDIUM 中等 / HARD 困难
     */
    private String difficulty;

    /**
     * 来源（自建/机构/大纲版本等）
     */
    private String source;

    /**
     * 考试大纲版本
     */
    private String syllabusVersion;

    /**
     * 状态：DRAFT 草稿 / PUBLISHED 已发布 / OFF 已下架
     */
    private String status;

    /**
     * 题目版本号，修改+1
     */
    private Integer version;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

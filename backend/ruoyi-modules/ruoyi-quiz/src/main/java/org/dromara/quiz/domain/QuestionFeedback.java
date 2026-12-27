package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.vo.QuestionFeedbackVo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 题目纠错工单对象 question_feedback
 *
 * @author quiz
 */
@Data
@AutoMapper(target = QuestionFeedbackVo.class)
@TableName("question_feedback")
public class QuestionFeedback implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 提交学员 id
     */
    private Long userId;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 题库 id（冗余，便于管理端筛选）
     */
    private Long bankId;

    /**
     * 类型：ANSWER 答案错误 / ANALYSIS 解析错误 / TYPO 错别字 / IMAGE 图片问题 / OTHER 其他
     */
    private String type;

    /**
     * 问题描述
     */
    private String content;

    /**
     * 状态：PENDING 待处理 / ACCEPTED 已采纳 / REJECTED 不成立 / CLOSED 已关闭
     */
    private String status;

    /**
     * 处理回复（学员端可见）
     */
    private String reply;

    /**
     * 处理人（sys_user id）
     */
    private Long handledBy;

    /**
     * 处理时间
     */
    private LocalDateTime handledAt;

    /**
     * 逻辑删除：0 否 / 1 是
     */
    private Integer deleted;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}

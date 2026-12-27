package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 题目笔记对象 note（FR-G08/G09：每题一条私有笔记，服务端存储跨设备同步）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("note")
public class Note extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 笔记内容（≤2000 字）
     */
    private String content;

}

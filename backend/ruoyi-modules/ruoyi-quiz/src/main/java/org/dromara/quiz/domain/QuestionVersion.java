package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 题目历史版本（修改留痕，历史答题不回溯）对象 question_version
 */
@Data
@TableName("question_version")
public class QuestionVersion implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 题目 id
     */
    private Long questionId;

    /**
     * 版本号
     */
    private Integer version;

    /**
     * 题目快照（题干/选项/答案/解析）
     */
    private String snapshotJson;

    /**
     * 操作人（sys_user.user_id）
     */
    private Long operatorId;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

}

package org.dromara.question.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 题目表 question
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question")
public class Question extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 题库ID
     */
    private Long bankId;

    /**
     * 章节ID
     */
    private Long chapterId;

    /**
     * 题型（SINGLE单选/MULTI多选/JUDGE判断/BLANK填空/SHORT简答）
     */
    private String questionType;

    /**
     * 题干
     */
    private String stem;

    /**
     * 选项JSON
     */
    private String optionsJson;

    /**
     * 答案JSON
     */
    private String answerJson;

    /**
     * 解析
     */
    private String analysis;

    /**
     * 难度（EASY/NORMAL/HARD）
     */
    private String difficulty;

    /**
     * 题目来源
     */
    private String source;

    /**
     * 状态（0启用 1停用）
     */
    private String status;

    /**
     * 版本号
     */
    private Integer version;

    /**
     * 删除标志（0存在 1删除）
     */
    @TableLogic
    private String delFlag;

}
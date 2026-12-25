package org.dromara.question.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 题库章节/知识点表 question_chapter
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question_chapter")
public class QuestionChapter extends TenantEntity {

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
     * 上级章节ID（0=顶级）
     */
    private Long parentId;

    /**
     * 章节名称
     */
    private String name;

    /**
     * 排序号
     */
    private Integer sortNum;

    /**
     * 删除标志（0存在 1删除）
     */
    @TableLogic
    private String delFlag;

}
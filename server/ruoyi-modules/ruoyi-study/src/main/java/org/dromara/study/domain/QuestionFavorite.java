package org.dromara.study.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 题目收藏表 question_favorite
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question_favorite")
public class QuestionFavorite extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 学员用户ID
     */
    private Long userId;

    /**
     * 题目ID
     */
    private Long questionId;

    /**
     * 题库ID
     */
    private Long bankId;

}
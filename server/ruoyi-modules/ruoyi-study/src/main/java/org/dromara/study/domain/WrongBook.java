package org.dromara.study.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;


/**
 * 错题本表 wrong_book
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wrong_book")
public class WrongBook extends TenantEntity {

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

    /**
     * 累计答错次数
     */
    private Integer wrongCount;

    /**
     * 最近答错时间
     */
    private LocalDateTime lastWrongAt;

    /**
     * 状态（0在错题本 1已移除）
     */
    private String status;

}
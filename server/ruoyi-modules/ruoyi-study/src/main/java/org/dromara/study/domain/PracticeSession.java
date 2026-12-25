package org.dromara.study.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 练习会话表 practice_session
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("practice_session")
public class PracticeSession extends TenantEntity {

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
     * 题库ID
     */
    private Long bankId;

    /**
     * 课程ID（课程内练习时）
     */
    private Long courseId;

    /**
     * 练习模式（ORDER顺序/RANDOM随机/WRONG错题重练）
     */
    private String mode;

    /**
     * 题目总数
     */
    private Integer questionTotal;

    /**
     * 当前题号
     */
    private Integer currentIndex;

    /**
     * 答对数
     */
    private Integer correctCount;

    /**
     * 答错数
     */
    private Integer wrongCount;

    /**
     * 状态（IN_PROGRESS进行中/FINISHED已完成）
     */
    private String status;

}
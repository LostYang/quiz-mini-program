package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.time.LocalDateTime;


/**
 * 考试记录表 exam_attempt
 *
 * @author shuati
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_attempt")
public class ExamAttempt extends TenantEntity {

    /**
     * 主键ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 试卷ID
     */
    private Long paperId;

    /**
     * 学员用户ID
     */
    private Long userId;

    /**
     * 状态（IN_PROGRESS作答中/SUBMITTED已交卷/GRADED已判分）
     */
    private String status;

    /**
     * 得分
     */
    private Integer score;

    /**
     * 开始时间
     */
    private LocalDateTime startedAt;

    /**
     * 交卷时间
     */
    private LocalDateTime submittedAt;

}
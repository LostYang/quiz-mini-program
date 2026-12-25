package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 兑换尝试与风控日志（防暴力枚举）对象 redeem_attempt_log
 */
@Data
@TableName("redeem_attempt_log")
public class RedeemAttemptLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 输入的码（脱敏，仅保留首尾各 2 位）
     */
    private String codeMasked;

    /**
     * 尝试学员 id（未登录为 NULL）
     */
    private Long userId;

    /**
     * 来源 IP
     */
    private String ip;

    /**
     * 结果：SUCCESS 成功 / FAILED 失败
     */
    private String result;

    /**
     * 失败原因：NOT_FOUND 无效 / USED 已使用 / EXPIRED 已过期 / DISABLED 已作废 / OWNED 已拥有课程 / BATCH_DISABLED 批次停用 / COURSE_OFF 课程下架 / ASSIGNED 非预绑定账号
     */
    private String failReason;

    /**
     * 尝试时间
     */
    private LocalDateTime createdAt;

}

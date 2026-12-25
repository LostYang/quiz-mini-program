package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务实体通用基类（对应 wx_quiz.sql 通用列约定）
 * <p>
 * 与基座 BaseEntity 不同：本模块业务表通用列为 created_at / updated_at / deleted，
 * 时间字段由数据库默认值维护（应用侧不写入、不依赖字段填充器），
 * 逻辑删除通过 @TableLogic 注解驱动（全局 logic-delete-field: deleted 双保险）。
 */
@Data
public class QuizEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 创建时间（数据库 default current_timestamp）
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间（数据库 on update current_timestamp）
     */
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除：0 否 / 1 是
     */
    @TableLogic
    private Integer deleted;
}

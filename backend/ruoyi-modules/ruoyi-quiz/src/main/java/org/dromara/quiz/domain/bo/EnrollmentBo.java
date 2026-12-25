package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.CourseEnrollment;

import java.io.Serial;
import java.io.Serializable;

/**
 * 课程授权业务对象（course_enrollment，管理端手动开通/回收）
 */
@Data
@AutoMapper(target = CourseEnrollment.class, reverseConvertGenerate = false)
public class EnrollmentBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 学员 id
     */
    @NotNull(message = "学员不能为空")
    private Long userId;

    /**
     * 课程 id
     */
    @NotNull(message = "课程不能为空")
    private Long courseId;

    /**
     * 来源：FREE 免费开通 / OFFLINE 线下收费 / GIFT 赠课 / MANUAL 人工调整
     */
    private String source;

    /**
     * 授权状态（列表查询条件）：ACTIVE 有效 / REVOKED 已回收 / EXPIRED 已过期
     */
    private String status;

    /**
     * 回收原因（回收操作时必填）
     */
    @Size(max = 255, message = "回收原因不能超过255个字符")
    private String revokedReason;
}

package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.UserProfile;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学员扩展资料视图对象（user_profile）
 */
@Data
@AutoMapper(target = UserProfile.class)
public class UserProfileVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 学员 id（app_user.id）
     */
    private Long userId;

    /**
     * 真实姓名（机构核验用）
     */
    private String realName;

    /**
     * 所在单位
     */
    private String company;

    /**
     * 班级
     */
    private String className;

    /**
     * 目标工种
     */
    private String targetWorkType;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}

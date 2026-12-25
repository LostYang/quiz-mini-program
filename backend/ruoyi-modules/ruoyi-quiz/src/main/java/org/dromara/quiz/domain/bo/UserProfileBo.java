package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.UserProfile;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学员扩展资料业务对象（user_profile）
 * <p>
 * userId 由路径参数指定，不由前端传入。
 */
@Data
@AutoMapper(target = UserProfile.class, reverseConvertGenerate = false)
public class UserProfileBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 真实姓名
     */
    @Size(max = 64, message = "真实姓名不能超过64个字符")
    private String realName;

    /**
     * 所在单位
     */
    @Size(max = 128, message = "所在单位不能超过128个字符")
    private String company;

    /**
     * 班级
     */
    @Size(max = 64, message = "班级不能超过64个字符")
    private String className;

    /**
     * 目标工种
     */
    @Size(max = 64, message = "目标工种不能超过64个字符")
    private String targetWorkType;
}

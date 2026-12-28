package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 学员扩展资料对象 user_profile
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_profile")
public class UserProfile extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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
     * 排行榜实名上榜开关（FR-E17：0=默认匿名，1=opt-in 显示昵称）
     */
    private Integer rankOptIn;

}

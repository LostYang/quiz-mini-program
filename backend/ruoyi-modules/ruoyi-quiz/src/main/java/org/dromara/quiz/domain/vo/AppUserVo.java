package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.AppUser;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学员账号视图对象（app_user）
 * <p>
 * realName/company/className/targetWorkType 为 user_profile 联查动态填充字段。
 */
@Data
@AutoMapper(target = AppUser.class)
public class AppUserVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 微信 openid
     */
    private String openid;

    /**
     * 微信昵称
     */
    private String nickname;

    /**
     * 登录用户名（账密账号；微信登录账号为空）
     */
    private String username;

    /**
     * 头像 URL
     */
    private String avatar;

    /**
     * 手机号（加密存储）
     */
    private String phone;

    /**
     * 身份证号（FR-A10 绑定，机构实名核验用）
     */
    private String idCard;

    /**
     * 账号状态：NORMAL 正常 / BANNED 禁用
     */
    private String status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 真实姓名（user_profile 关联填充）
     */
    private String realName;

    /**
     * 所在单位（user_profile 关联填充）
     */
    private String company;

    /**
     * 班级（user_profile 关联填充）
     */
    private String className;

    /**
     * 目标工种（user_profile 关联填充）
     */
    private String targetWorkType;
}

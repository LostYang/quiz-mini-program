package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 小程序学员账号（微信登录）对象 app_user
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("app_user")
public class AppUser extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 微信 openid
     */
    private String openid;

    /**
     * 微信 unionid
     */
    private String unionid;

    /**
     * 微信 session_key（最近一次登录刷新，用于虚拟支付用户态签名；过期需重新登录）
     */
    private String sessionKey;

    /**
     * 微信昵称
     */
    private String nickname;

    /**
     * 头像 URL
     */
    private String avatar;

    /**
     * 手机号（加密存储）
     */
    private String phone;

    /**
     * 身份证号（FR-A10 首登绑定提示，机构实名核验用）
     */
    private String idCard;

    /**
     * 账号状态：NORMAL 正常 / BANNED 禁用 / DELETED 已注销（注销后账号匿名化并解除微信绑定）
     */
    private String status;

}

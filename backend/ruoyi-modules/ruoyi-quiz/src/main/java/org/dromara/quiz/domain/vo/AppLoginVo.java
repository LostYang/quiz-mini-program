package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 小程序登录结果（POST /api/auth/login 成功时返回）
 */
@Data
public class AppLoginVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 学员会话 token（后续请求携带 Authorization: Bearer {token}，默认 30 天滑动续期）
     */
    private String token;

    /**
     * 学员 id
     */
    private Long userId;

    /**
     * 微信昵称（未填写资料时为空，前端展示默认文案）
     */
    private String nickname;

    /**
     * 头像 URL
     */
    private String avatar;

    /**
     * 是否本次登录新建账号（可用于前端欢迎引导）
     */
    private Boolean isNew;

    /**
     * 是否需要补绑身份信息（FR-A10）：手机号或身份证号任一未绑定为 true，
     * 前端据此提示引导跳转绑定页
     */
    private Boolean needProfile;
}

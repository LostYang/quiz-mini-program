package org.dromara.quiz.service;

import org.dromara.quiz.domain.vo.AppCaptchaVo;

/**
 * 学员端图形验证码（FR-I21 兑换防刷）：生成与一次性校验
 */
public interface IAppCaptchaService {

    /**
     * 生成图形验证码：图片 base64 + 本次标识，5 分钟有效
     */
    AppCaptchaVo generate();

    /**
     * 校验验证码（忽略大小写，一次性：校验后立即删除）
     *
     * @param captchaId    生成时返回的标识
     * @param captchaCode  用户输入内容
     */
    void verify(String captchaId, String captchaCode);
}

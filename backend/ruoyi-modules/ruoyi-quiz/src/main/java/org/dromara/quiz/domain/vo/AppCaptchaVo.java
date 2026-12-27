package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学员端图形验证码视图对象（FR-I21 兑换防刷）
 */
@Data
public class AppCaptchaVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 验证码本次标识（提交时回传，与用户输入内容一起校验）
     */
    private String captchaId;

    /**
     * 验证码图片（data URL，可直接作为 image src）
     */
    private String image;
}

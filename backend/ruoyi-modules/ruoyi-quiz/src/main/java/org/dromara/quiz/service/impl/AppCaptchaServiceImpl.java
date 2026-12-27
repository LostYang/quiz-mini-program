package org.dromara.quiz.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.quiz.domain.vo.AppCaptchaVo;
import org.dromara.quiz.service.IAppCaptchaService;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 学员端图形验证码：Redis 存储（5 分钟、一次性）+ hutool 干扰线字符验证码
 */
@RequiredArgsConstructor
@Service
public class AppCaptchaServiceImpl implements IAppCaptchaService {

    private static final String CAPTCHA_KEY_PREFIX = "quiz:app:captcha:";

    /**
     * 验证码有效期（分钟）
     */
    private static final long EXPIRE_MINUTES = 5;

    @Override
    public AppCaptchaVo generate() {
        LineCaptcha captcha = CaptchaUtil.createLineCaptcha(120, 40, 4, 30);
        String captchaId = IdUtil.fastSimpleUUID();
        // 统一小写存储，校验时忽略大小写
        RedisUtils.setCacheObject(CAPTCHA_KEY_PREFIX + captchaId, captcha.getCode().toLowerCase(),
            Duration.ofMinutes(EXPIRE_MINUTES));
        AppCaptchaVo vo = new AppCaptchaVo();
        vo.setCaptchaId(captchaId);
        vo.setImage("data:image/png;base64," + captcha.getImageBase64());
        return vo;
    }

    @Override
    public void verify(String captchaId, String captchaCode) {
        if (StrUtil.isBlank(captchaId) || StrUtil.isBlank(captchaCode)) {
            throw new ServiceException("请输入图形验证码");
        }
        String key = CAPTCHA_KEY_PREFIX + captchaId;
        String expected = RedisUtils.getCacheObject(key);
        // 一次性：无论成败都删除，防止重复尝试
        RedisUtils.deleteObject(key);
        if (StrUtil.isBlank(expected) || !expected.equalsIgnoreCase(captchaCode.trim())) {
            throw new ServiceException("验证码错误或已过期");
        }
    }
}

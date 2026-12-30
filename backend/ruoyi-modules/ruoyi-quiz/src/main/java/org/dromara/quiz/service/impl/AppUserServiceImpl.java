package org.dromara.quiz.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.IdcardUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.quiz.config.WechatProperties;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.bo.AppIdCardBindBo;
import org.dromara.quiz.domain.bo.AppPhoneBindBo;
import org.dromara.quiz.domain.bo.AppProfileUpdateBo;
import org.dromara.quiz.domain.vo.AppProfileVo;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.service.AvatarStorageService;
import org.dromara.quiz.service.IAppUserService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

/**
 * 小程序学员资料Service实现
 * <p>
 * 手机号绑定（FR-A02）：open-type=getPhoneNumber 的 code 经微信
 * getuserphonenumber 接口换取真实号码；联调模式（mock）返回可辨识的固定号码。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppUserServiceImpl implements IAppUserService {

    /**
     * 微信接口调用凭证（stable_token）获取地址
     */
    private static final String STABLE_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/stable_token";

    /**
     * 手机号解析接口（凭 access_token + 授权 code）
     */
    private static final String PHONE_NUMBER_URL =
        "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token={}";

    /**
     * access_token 的 Redis 缓存键（提前 10 分钟刷新，避免临界过期）
     */
    private static final String ACCESS_TOKEN_KEY = "quiz:wechat:access_token";

    private final AppUserMapper appUserMapper;
    private final AvatarStorageService avatarStorageService;
    private final WechatProperties wechatProperties;

    @Override
    public AppProfileVo profile(Long userId) {
        AppUser user = requireUser(userId);
        return toVo(user);
    }

    @Override
    public AppProfileVo updateProfile(Long userId, AppProfileUpdateBo bo) {
        AppUser user = requireUser(userId);
        user.setNickname(bo.getNickname().trim());
        if (StrUtil.isNotBlank(bo.getAvatar())) {
            user.setAvatar(bo.getAvatar().trim());
        }
        appUserMapper.updateById(user);
        return toVo(user);
    }

    @Override
    public String uploadAvatar(Long userId, MultipartFile file) {
        requireUser(userId);
        return avatarStorageService.upload(file);
    }

    @Override
    public String bindPhone(Long userId, AppPhoneBindBo bo) {
        AppUser user = requireUser(userId);
        String phone = resolvePhone(userId, bo.getCode());
        if (StrUtil.isBlank(phone) || !phone.matches("\\d{5,15}")) {
            throw new ServiceException("手机号解析失败，请重新授权");
        }
        user.setPhone(phone);
        appUserMapper.updateById(user);
        return phone;
    }

    @Override
    public String bindIdCard(Long userId, AppIdCardBindBo bo) {
        AppUser user = requireUser(userId);
        String idCard = bo.getIdCard().trim().toUpperCase();
        // hutool IdcardUtil 含 18 位校验位算法校验（含行政区划与出生日期合法性）
        if (!IdcardUtil.isValidCard18(idCard)) {
            throw new ServiceException("身份证号校验失败，请核对后重填");
        }
        user.setIdCard(idCard);
        appUserMapper.updateById(user);
        return idCard;
    }

    /**
     * 联调模式返回可辨识固定号码（按学员 id 派生，便于多账号联调区分）；
     * 真实模式走 stable_token + getuserphonenumber
     */
    private String resolvePhone(Long userId, String code) {
        if (wechatProperties.isMockEnabled()
            || StrUtil.isBlank(wechatProperties.getAppid())
            || StrUtil.isBlank(wechatProperties.getSecret())) {
            log.info("手机号绑定联调模式：学员[{}]使用固定号码", userId);
            return "138" + String.format("%08d", userId % 100000000L);
        }
        String accessToken = getAccessToken();
        Dict resp;
        try {
            String body = HttpUtil.createPost(StrUtil.format(PHONE_NUMBER_URL, accessToken))
                .body(JsonUtils.toJsonString(Dict.create().set("code", code)))
                .timeout(5000)
                .execute()
                .body();
            resp = JsonUtils.parseMap(body);
        } catch (Exception e) {
            log.error("微信手机号接口请求失败", e);
            throw new ServiceException("手机号绑定失败，请稍后重试");
        }
        if (resp == null) {
            throw new ServiceException("手机号绑定失败，请稍后重试");
        }
        Integer errcode = Convert.toInt(resp.get("errcode"), 0);
        if (errcode != 0) {
            log.warn("微信手机号接口返回错误：{} {}", errcode, resp.getStr("errmsg"));
            throw new ServiceException("手机号绑定失败：" + resp.getStr("errmsg"));
        }
        Object phoneInfoObj = resp.get("phone_info");
        Dict phoneInfo = phoneInfoObj == null ? null : Convert.convert(Dict.class, phoneInfoObj);
        return phoneInfo == null ? null : phoneInfo.getStr("purePhoneNumber");
    }

    /**
     * 获取接口调用凭证（stable_token，Redis 缓存提前刷新）
     */
    private String getAccessToken() {
        String cached = RedisUtils.getCacheObject(ACCESS_TOKEN_KEY);
        if (StrUtil.isNotBlank(cached)) {
            return cached;
        }
        Dict resp;
        try {
            String body = HttpUtil.createPost(STABLE_TOKEN_URL)
                .body(JsonUtils.toJsonString(Dict.create()
                    .set("grant_type", "client_credential")
                    .set("appid", wechatProperties.getAppid())
                    .set("secret", wechatProperties.getSecret())))
                .timeout(5000)
                .execute()
                .body();
            resp = JsonUtils.parseMap(body);
        } catch (Exception e) {
            log.error("微信 stable_token 请求失败", e);
            throw new ServiceException("微信服务暂不可用，请稍后重试");
        }
        String token = resp == null ? null : resp.getStr("access_token");
        if (StrUtil.isBlank(token)) {
            log.warn("微信 stable_token 获取失败：{}", resp == null ? "null" : resp.getStr("errmsg"));
            throw new ServiceException("微信服务暂不可用，请稍后重试");
        }
        int expires = Convert.toInt(resp.getInt("expires_in"), 7200);
        RedisUtils.setCacheObject(ACCESS_TOKEN_KEY, token, Duration.ofSeconds(Math.max(60, expires - 600)));
        return token;
    }

    private AppUser requireUser(Long userId) {
        AppUser user = appUserMapper.selectOne(
            Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getId, userId));
        if (user == null || !"NORMAL".equals(user.getStatus())) {
            throw new ServiceException("账号不存在或已被禁用");
        }
        return user;
    }

    private AppProfileVo toVo(AppUser user) {
        AppProfileVo vo = new AppProfileVo();
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setPhone(user.getPhone());
        vo.setIdCard(user.getIdCard());
        return vo;
    }
}

package org.dromara.quiz.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.IdcardUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.http.HttpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.quiz.config.WechatProperties;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.CourseEnrollment;
import org.dromara.quiz.domain.ExamAnswer;
import org.dromara.quiz.domain.ExamAttempt;
import org.dromara.quiz.domain.Favorite;
import org.dromara.quiz.domain.LearningProgress;
import org.dromara.quiz.domain.MembershipEnrollment;
import org.dromara.quiz.domain.Note;
import org.dromara.quiz.domain.PracticeAnswer;
import org.dromara.quiz.domain.PracticeSession;
import org.dromara.quiz.domain.StudyRecord;
import org.dromara.quiz.domain.UserProfile;
import org.dromara.quiz.domain.UserSubscribe;
import org.dromara.quiz.domain.WrongBook;
import org.dromara.quiz.domain.bo.AppLoginBo;
import org.dromara.quiz.domain.bo.AppPasswordLoginBo;
import org.dromara.quiz.domain.bo.AppRegisterBo;
import org.dromara.quiz.domain.vo.AppLoginVo;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.CourseEnrollmentMapper;
import org.dromara.quiz.mapper.ExamAnswerMapper;
import org.dromara.quiz.mapper.ExamAttemptMapper;
import org.dromara.quiz.mapper.FavoriteMapper;
import org.dromara.quiz.mapper.LearningProgressMapper;
import org.dromara.quiz.mapper.MembershipEnrollmentMapper;
import org.dromara.quiz.mapper.NoteMapper;
import org.dromara.quiz.mapper.PracticeAnswerMapper;
import org.dromara.quiz.mapper.PracticeSessionMapper;
import org.dromara.quiz.mapper.StudyRecordMapper;
import org.dromara.quiz.mapper.UserProfileMapper;
import org.dromara.quiz.mapper.UserSubscribeMapper;
import org.dromara.quiz.mapper.WrongBookMapper;
import org.dromara.quiz.service.IAppAuthService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;

/**
 * 小程序学员登录Service实现
 * <p>
 * 学员会话为独立于管理端 Sa-Token 的轻量体系：登录颁发随机 token，
 * Redis 存储 token -> 学员 id（30 天滑动过期），由 AppUserContext 在请求侧解析。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppAuthServiceImpl implements IAppAuthService {

    /**
     * 微信 code2session 接口
     */
    private static final String JSCODE2SESSION_URL =
        "https://api.weixin.qq.com/sns/jscode2session?appid={}&secret={}&js_code={}&grant_type=authorization_code";

    /**
     * 联调模式固定 openid（mock-enabled=true 时使用，未配置真实小程序时打通闭环）
     */
    private static final String MOCK_OPENID = "mock-openid-dev";

    /**
     * 账密登录失败计数 Redis 键前缀（FR-A12：连续 5 次锁定 15 分钟）
     */
    private static final String PWD_FAIL_KEY_PREFIX = "quiz:auth:pwd:fail:";

    /**
     * 失败锁定阈值（次）
     */
    private static final long PWD_FAIL_LOCK_THRESHOLD = 5;

    private final AppUserMapper appUserMapper;
    private final WechatProperties wechatProperties;
    private final PracticeSessionMapper practiceSessionMapper;
    private final PracticeAnswerMapper practiceAnswerMapper;
    private final ExamAttemptMapper examAttemptMapper;
    private final ExamAnswerMapper examAnswerMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final LearningProgressMapper learningProgressMapper;
    private final FavoriteMapper favoriteMapper;
    private final WrongBookMapper wrongBookMapper;
    private final CourseEnrollmentMapper courseEnrollmentMapper;
    private final MembershipEnrollmentMapper membershipEnrollmentMapper;
    private final UserProfileMapper userProfileMapper;
    private final NoteMapper noteMapper;
    private final UserSubscribeMapper userSubscribeMapper;

    @Override
    public AppLoginVo login(AppLoginBo bo) {
        LoginSession session = exchangeSession(bo.getCode());
        String openid = session.openid;
        AppUser user = appUserMapper.selectOne(
            Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getOpenid, openid));
        boolean isNew = false;
        if (user == null) {
            // 首次登录自动注册（昵称/头像由学员后续填写资料补充）
            user = new AppUser();
            user.setOpenid(openid);
            user.setSessionKey(session.sessionKey);
            user.setStatus("NORMAL");
            appUserMapper.insert(user);
            isNew = true;
        } else if (!"NORMAL".equals(user.getStatus())) {
            throw new ServiceException("账号已被禁用，如有疑问请联系客服");
        } else if (!StrUtil.equals(user.getSessionKey(), session.sessionKey)) {
            // session_key 每次登录可能变化，刷新保存（虚拟支付用户态签名依赖）
            user.setSessionKey(session.sessionKey);
            appUserMapper.updateById(user);
        }
        String token = IdUtil.fastSimpleUUID();
        RedisUtils.setCacheObject(AppUserContext.TOKEN_KEY_PREFIX + token, user.getId(), AppUserContext.TOKEN_TTL);

        return buildLoginVo(user, token, isNew);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppLoginVo register(AppRegisterBo bo) {
        String username = bo.getUsername().trim();
        String idCard = bo.getIdCard().trim().toUpperCase();
        String phone = bo.getPhone().trim();
        if (appUserMapper.selectCount(Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getUsername, username)) > 0) {
            throw new ServiceException("用户名已被占用，请更换");
        }
        if (appUserMapper.selectCount(Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getIdCard, idCard)) > 0) {
            throw new ServiceException("该身份证号已注册，请直接登录或联系客服");
        }
        if (appUserMapper.selectCount(Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getPhone, phone)) > 0) {
            throw new ServiceException("该手机号已注册，请直接登录或联系客服");
        }
        if (!IdcardUtil.isValidCard18(idCard)) {
            throw new ServiceException("身份证号校验失败，请核对后重填");
        }
        // 账密账号：openid 为空（后续可在设置中补绑微信），身份要素注册时即绑齐
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(BCrypt.hashpw(bo.getPassword()));
        user.setIdCard(idCard);
        user.setPhone(phone);
        user.setStatus("NORMAL");
        appUserMapper.insert(user);
        // 姓名写入学员扩展资料（与微信渠道的 FR-A08 身份绑定共用同一落点）
        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile.setRealName(bo.getRealName().trim());
        userProfileMapper.insert(profile);
        return issueSession(user, true);
    }

    @Override
    public AppLoginVo passwordLogin(AppPasswordLoginBo bo) {
        String username = bo.getUsername().trim();
        String failKey = PWD_FAIL_KEY_PREFIX + username;
        if (RedisUtils.getAtomicValue(failKey) >= PWD_FAIL_LOCK_THRESHOLD) {
            throw new ServiceException("密码错误次数过多，账号已锁定，请 15 分钟后再试");
        }
        AppUser user = appUserMapper.selectOne(
            Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getUsername, username));
        // 统一失败文案，不区分“用户名不存在/密码错误”，防用户名枚举
        if (user == null || StrUtil.isBlank(user.getPasswordHash()) || !BCrypt.checkpw(bo.getPassword(), user.getPasswordHash())) {
            long next = RedisUtils.incrAtomicValue(failKey);
            RedisUtils.expire(failKey, Duration.ofMinutes(15));
            long remain = PWD_FAIL_LOCK_THRESHOLD - next;
            throw new ServiceException(remain > 0
                ? "用户名或密码错误（再错 " + remain + " 次将锁定 15 分钟）"
                : "密码错误次数过多，账号已锁定，请 15 分钟后再试");
        }
        if (!"NORMAL".equals(user.getStatus())) {
            throw new ServiceException("账号已被禁用，如有疑问请联系客服");
        }
        RedisUtils.deleteObject(failKey);
        return issueSession(user, false);
    }

    /**
     * 颁发学员会话 token 并组装登录结果
     */
    private AppLoginVo issueSession(AppUser user, boolean isNew) {
        String token = IdUtil.fastSimpleUUID();
        RedisUtils.setCacheObject(AppUserContext.TOKEN_KEY_PREFIX + token, user.getId(), AppUserContext.TOKEN_TTL);
        return buildLoginVo(user, token, isNew);
    }

    private AppLoginVo buildLoginVo(AppUser user, String token, boolean isNew) {
        AppLoginVo vo = new AppLoginVo();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setIsNew(isNew);
        // FR-A10：手机号或身份证号未绑定则提示补绑（含历史老账号，未补齐前每次登录继续提示）
        // 账密注册/管理端创建账号注册时已绑齐三项，天然不触发
        vo.setNeedProfile(StrUtil.isBlank(user.getPhone()) || StrUtil.isBlank(user.getIdCard()));
        return vo;
    }

    @Override
    public void logout() {
        String token = AppUserContext.resolveTokenValue();
        if (StrUtil.isNotBlank(token)) {
            RedisUtils.deleteObject(AppUserContext.TOKEN_KEY_PREFIX + token);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletionAccount(Long userId) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null || "DELETED".equals(user.getStatus())) {
            // 已注销账号幂等处理
            return;
        }
        // 练习：作答按会话关联，先删作答再删会话
        List<Long> sessionIds = practiceSessionMapper.selectList(Wrappers.lambdaQuery(PracticeSession.class)
                .select(PracticeSession::getId)
                .eq(PracticeSession::getUserId, userId))
            .stream().map(PracticeSession::getId).toList();
        if (!sessionIds.isEmpty()) {
            practiceAnswerMapper.delete(Wrappers.lambdaQuery(PracticeAnswer.class)
                .in(PracticeAnswer::getSessionId, sessionIds));
            practiceSessionMapper.deleteByIds(sessionIds);
        }
        // 考试：作答按考试记录关联，先删作答再删记录
        List<Long> attemptIds = examAttemptMapper.selectList(Wrappers.lambdaQuery(ExamAttempt.class)
                .select(ExamAttempt::getId)
                .eq(ExamAttempt::getUserId, userId))
            .stream().map(ExamAttempt::getId).toList();
        if (!attemptIds.isEmpty()) {
            examAnswerMapper.delete(Wrappers.lambdaQuery(ExamAnswer.class)
                .in(ExamAnswer::getAttemptId, attemptIds));
            examAttemptMapper.deleteByIds(attemptIds);
        }
        // 学习进度/学时/收藏/错题本/笔记/订阅额度/课程与会员授权/身份资料
        learningProgressMapper.delete(Wrappers.lambdaQuery(LearningProgress.class)
            .eq(LearningProgress::getUserId, userId));
        studyRecordMapper.delete(Wrappers.lambdaQuery(StudyRecord.class)
            .eq(StudyRecord::getUserId, userId));
        favoriteMapper.delete(Wrappers.lambdaQuery(Favorite.class)
            .eq(Favorite::getUserId, userId));
        wrongBookMapper.delete(Wrappers.lambdaQuery(WrongBook.class)
            .eq(WrongBook::getUserId, userId));
        noteMapper.delete(Wrappers.lambdaQuery(Note.class)
            .eq(Note::getUserId, userId));
        userSubscribeMapper.delete(Wrappers.lambdaQuery(UserSubscribe.class)
            .eq(UserSubscribe::getUserId, userId));
        courseEnrollmentMapper.delete(Wrappers.lambdaQuery(CourseEnrollment.class)
            .eq(CourseEnrollment::getUserId, userId));
        membershipEnrollmentMapper.delete(Wrappers.lambdaQuery(MembershipEnrollment.class)
            .eq(MembershipEnrollment::getUserId, userId));
        userProfileMapper.delete(Wrappers.lambdaQuery(UserProfile.class)
            .eq(UserProfile::getUserId, userId));
        // 订单/支付流水/兑换核销/售后工单/题目纠错/消息发送日志等交易与审计记录按法规保留，不做删除
        // 账号匿名化：解除微信绑定（openid 改唯一占位，同微信号可重新注册新账号）
        user.setOpenid("deleted-" + user.getId());
        user.setUnionid(null);
        user.setSessionKey(null);
        user.setNickname("已注销用户");
        user.setAvatar(null);
        user.setPhone(null);
        user.setIdCard(null);
        // 账密账号同步解除登录凭证（注销后不可再以用户名密码登录）
        user.setUsername(null);
        user.setPasswordHash(null);
        user.setStatus("DELETED");
        appUserMapper.updateById(user);
        // 销毁当前会话
        logout();
    }

    /**
     * 用 wx.login code 换取 openid + session_key
     * <p>
     * 联调模式（mock-enabled=true 或未配置 appid/secret）返回固定 openid 与空 session_key，
     * 不访问微信服务器，方便后端/小程序端在无真实资质时走通登录闭环。
     * <p>
     * session_key 用于虚拟支付用户态签名（hmac_sha256(session_key, signData)），
     * 过期后客户端需重新 wx.login 换新（支付错误码 -15007）。
     */
    private LoginSession exchangeSession(String code) {
        if (wechatProperties.isMockEnabled()
            || StrUtil.isBlank(wechatProperties.getAppid())
            || StrUtil.isBlank(wechatProperties.getSecret())) {
            log.info("微信登录联调模式：使用固定 openid（{}）", MOCK_OPENID);
            return new LoginSession(MOCK_OPENID, null);
        }
        String url = StrUtil.format(JSCODE2SESSION_URL,
            wechatProperties.getAppid(), wechatProperties.getSecret(), code);
        String body;
        try {
            body = HttpUtil.get(url, 5000);
        } catch (Exception e) {
            log.error("微信 code2session 请求失败", e);
            throw new ServiceException("微信登录失败，请稍后重试");
        }
        Dict resp;
        try {
            resp = JsonUtils.parseMap(body);
        } catch (Exception e) {
            log.error("微信 code2session 响应解析失败：{}", body);
            throw new ServiceException("微信登录失败，请稍后重试");
        }
        if (resp == null) {
            throw new ServiceException("微信登录失败，请稍后重试");
        }
        Integer errcode = Convert.toInt(resp.get("errcode"), 0);
        if (errcode != 0) {
            log.warn("微信 code2session 返回错误：{} {}", errcode, resp.getStr("errmsg"));
            throw new ServiceException("微信登录失败：" + resp.getStr("errmsg"));
        }
        String openid = resp.getStr("openid");
        if (StrUtil.isBlank(openid)) {
            throw new ServiceException("微信登录失败：openid 为空");
        }
        return new LoginSession(openid, resp.getStr("session_key"));
    }

    /**
     * code2session 结果（openid + session_key）
     */
    private record LoginSession(String openid, String sessionKey) {
    }
}

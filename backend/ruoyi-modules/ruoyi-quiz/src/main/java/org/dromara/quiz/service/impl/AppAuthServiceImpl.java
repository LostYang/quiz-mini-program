package org.dromara.quiz.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.IdUtil;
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

        AppLoginVo vo = new AppLoginVo();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setIsNew(isNew);
        // FR-A10：手机号或身份证号未绑定则提示补绑（含历史老账号，未补齐前每次登录继续提示）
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

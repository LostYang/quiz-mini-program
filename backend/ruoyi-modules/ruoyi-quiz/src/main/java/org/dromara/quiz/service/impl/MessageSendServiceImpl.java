package org.dromara.quiz.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.MessageSendLog;
import org.dromara.quiz.domain.MessageTemplate;
import org.dromara.quiz.domain.UserSubscribe;
import org.dromara.quiz.domain.bo.MessageSendLogBo;
import org.dromara.quiz.domain.bo.MsgSendBo;
import org.dromara.quiz.domain.vo.MessageSendLogVo;
import org.dromara.quiz.domain.vo.MsgSendResultVo;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.MessageSendLogMapper;
import org.dromara.quiz.mapper.MessageTemplateMapper;
import org.dromara.quiz.mapper.UserSubscribeMapper;
import org.dromara.quiz.service.IMessageSendService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 订阅消息下发服务实现
 *
 * @author quiz
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class MessageSendServiceImpl implements IMessageSendService {

    /**
     * 微信 errcode：用户未订阅该模板或订阅额度不足
     */
    private static final int ERR_NOT_SUBSCRIBED = 43101;

    /**
     * 订阅消息 time2 字段格式（微信 time 类型支持的中文格式）
     */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("y年M月d日 HH:mm");

    private final MessageTemplateMapper templateMapper;
    private final UserSubscribeMapper subscribeMapper;
    private final MessageSendLogMapper sendLogMapper;
    private final AppUserMapper appUserMapper;
    private final CourseMapper courseMapper;
    private final WechatSubscribeClient subscribeClient;

    @Override
    public MsgSendResultVo send(MsgSendBo bo) {
        MessageTemplate template = templateMapper.selectOne(Wrappers.lambdaQuery(MessageTemplate.class)
            .eq(MessageTemplate::getScene, bo.getScene()));
        if (template == null || !"ON".equals(template.getStatus())) {
            throw new ServiceException("该订阅场景不存在或已停用");
        }
        // 组装模板 thing1 内容与小程序跳转页
        String content;
        String page;
        if ("NEW_COURSE".equals(bo.getScene())) {
            if (bo.getCourseId() == null) {
                throw new ServiceException("请选择要通知的课程");
            }
            Course course = courseMapper.selectById(bo.getCourseId());
            if (course == null) {
                throw new ServiceException("课程不存在");
            }
            content = StrUtil.brief(course.getName(), 20);
            page = "pages/course/detail?id=" + course.getId();
        } else {
            if (StrUtil.isBlank(bo.getContent())) {
                throw new ServiceException("请输入提醒内容");
            }
            content = bo.getContent();
            page = "pages/index/index";
        }
        String time2 = TIME_FORMATTER.format(LocalDateTime.now());

        // 仅向「已订阅且有剩余额度」的学员下发（微信一次性订阅规则）
        List<UserSubscribe> subs = subscribeMapper.selectList(Wrappers.lambdaQuery(UserSubscribe.class)
            .eq(UserSubscribe::getScene, bo.getScene())
            .gt(UserSubscribe::getTimes, 0));

        MsgSendResultVo result = new MsgSendResultVo();
        result.setScene(bo.getScene());
        result.setTotal(subs.size());
        result.setSuccess(0);
        result.setFail(0);
        result.setSkip(0);
        for (UserSubscribe sub : subs) {
            AppUser user = appUserMapper.selectById(sub.getUserId());
            String openid = user == null ? null : user.getOpenid();
            if (user == null || !"NORMAL".equals(user.getStatus())) {
                saveLog(template, sub.getUserId(), openid, content, null, "学员账号不存在或已禁用", "FAIL");
                result.setFail(result.getFail() + 1);
                continue;
            }
            if (subscribeClient.isMockEnabled()) {
                saveLog(template, sub.getUserId(), openid, content, null, "联调模式：未调用微信接口", "SKIP");
                result.setSkip(result.getSkip() + 1);
                continue;
            }
            if (StrUtil.isBlank(openid) || StrUtil.isBlank(template.getTemplateId())) {
                saveLog(template, sub.getUserId(), openid, content, null, "openid 或模板 id 未配置", "FAIL");
                result.setFail(result.getFail() + 1);
                continue;
            }
            Dict resp = subscribeClient.send(openid, template.getTemplateId(), page,
                Map.of("thing1", content, "time2", time2));
            if (resp == null) {
                saveLog(template, sub.getUserId(), openid, content, null, "请求异常或响应解析失败", "FAIL");
                result.setFail(result.getFail() + 1);
                continue;
            }
            int errcode = Convert.toInt(resp.get("errcode"), 0);
            if (errcode == 0) {
                // 下发成功：一次性订阅额度 -1
                UserSubscribe upd = new UserSubscribe();
                upd.setId(sub.getId());
                upd.setTimes(sub.getTimes() - 1);
                subscribeMapper.updateById(upd);
                saveLog(template, sub.getUserId(), openid, content, 0, resp.getStr("errmsg"), "SUCCESS");
                result.setSuccess(result.getSuccess() + 1);
            } else {
                if (errcode == ERR_NOT_SUBSCRIBED) {
                    // 用户已拒绝订阅或额度耗尽：本地额度清零，避免反复无效下发
                    UserSubscribe upd = new UserSubscribe();
                    upd.setId(sub.getId());
                    upd.setTimes(0);
                    subscribeMapper.updateById(upd);
                }
                saveLog(template, sub.getUserId(), openid, content, errcode, resp.getStr("errmsg"), "FAIL");
                result.setFail(result.getFail() + 1);
            }
        }
        log.info("订阅消息下发完成：scene={}, total={}, success={}, fail={}, skip={}",
            bo.getScene(), result.getTotal(), result.getSuccess(), result.getFail(), result.getSkip());
        return result;
    }

    @Override
    public PageResult<MessageSendLogVo> logs(MessageSendLogBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<MessageSendLog> lqw = Wrappers.lambdaQuery(MessageSendLog.class)
            .eq(StrUtil.isNotBlank(bo.getScene()), MessageSendLog::getScene, bo.getScene())
            .eq(StrUtil.isNotBlank(bo.getStatus()), MessageSendLog::getStatus, bo.getStatus())
            .eq(bo.getUserId() != null, MessageSendLog::getUserId, bo.getUserId())
            .orderByDesc(MessageSendLog::getId);
        Page<MessageSendLog> page = sendLogMapper.selectPage(pageQuery.build(), lqw);
        List<MessageSendLogVo> rows = page.getRecords().stream()
            .map(this::buildVo)
            .toList();
        return PageResult.build(rows, page.getTotal());
    }

    /**
     * 日志视图组装：补学员昵称
     */
    private MessageSendLogVo buildVo(MessageSendLog log) {
        MessageSendLogVo vo = new MessageSendLogVo();
        vo.setId(log.getId());
        vo.setScene(log.getScene());
        vo.setTemplateId(log.getTemplateId());
        vo.setUserId(log.getUserId());
        vo.setOpenid(log.getOpenid());
        vo.setContent(log.getContent());
        vo.setErrcode(log.getErrcode());
        vo.setErrmsg(log.getErrmsg());
        vo.setStatus(log.getStatus());
        vo.setCreatedAt(log.getCreatedAt());
        AppUser user = appUserMapper.selectById(log.getUserId());
        vo.setUserNickname(user == null ? null : user.getNickname());
        return vo;
    }

    /**
     * 写入下发日志（无论成功/失败/跳过均留痕）
     */
    private void saveLog(MessageTemplate template, Long userId, String openid, String content,
                         Integer errcode, String errmsg, String status) {
        MessageSendLog log = new MessageSendLog();
        log.setScene(template.getScene());
        log.setTemplateId(template.getTemplateId());
        log.setUserId(userId);
        log.setOpenid(openid);
        log.setContent(content);
        log.setErrcode(errcode);
        log.setErrmsg(StrUtil.brief(errmsg, 255));
        log.setStatus(status);
        log.setDeleted(0);
        sendLogMapper.insert(log);
    }
}

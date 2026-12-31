package org.dromara.quiz.service;

import org.dromara.quiz.domain.bo.AppLoginBo;
import org.dromara.quiz.domain.bo.AppPasswordLoginBo;
import org.dromara.quiz.domain.bo.AppRegisterBo;
import org.dromara.quiz.domain.vo.AppLoginVo;

/**
 * 小程序学员登录Service接口（微信 code 换会话 token / 账密注册登录）
 */
public interface IAppAuthService {

    /**
     * 微信登录：code2session 换 openid -> 注册/查找学员 -> 颁发会话 token（Redis）
     */
    AppLoginVo login(AppLoginBo bo);

    /**
     * 账密注册（FR-A11）：五项必填（用户名/密码/姓名/身份证/手机号），
     * 三项身份要素查重防重复账号，注册成功即登录
     */
    AppLoginVo register(AppRegisterBo bo);

    /**
     * 账密登录（FR-A12）：用户名+BCrypt 校验；连续失败 5 次锁定 15 分钟；
     * 失败提示不区分"用户名不存在/密码错误"
     */
    AppLoginVo passwordLogin(AppPasswordLoginBo bo);

    /**
     * 退出登录：销毁当前请求 token 对应的学员会话
     */
    void logout();

    /**
     * 账号注销（FR-A06/J12）：删除学习类数据（进度/学时/练习/考试/收藏/错题/授权/身份资料），
     * 账号匿名化并解除微信绑定；订单/支付流水/兑换核销/售后工单等交易记录按法规保留
     */
    void deletionAccount(Long userId);
}

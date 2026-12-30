package org.dromara.quiz.service;

import org.dromara.quiz.domain.bo.AppIdCardBindBo;
import org.dromara.quiz.domain.bo.AppPhoneBindBo;
import org.dromara.quiz.domain.bo.AppProfileUpdateBo;
import org.dromara.quiz.domain.vo.AppProfileVo;
import org.springframework.web.multipart.MultipartFile;

/**
 * 小程序学员资料Service接口（FR-J01 资料编辑 / FR-A02 手机号绑定）
 */
public interface IAppUserService {

    /**
     * 查询当前学员资料
     */
    AppProfileVo profile(Long userId);

    /**
     * 编辑资料：更新昵称（必填）与头像（可空，空则保持不变）
     *
     * @return 更新后的资料
     */
    AppProfileVo updateProfile(Long userId, AppProfileUpdateBo bo);

    /**
     * 上传头像文件，返回可落库的公开访问 URL（保存资料时随 profile 提交）
     */
    String uploadAvatar(Long userId, MultipartFile file);

    /**
     * 绑定手机号（FR-A02）：微信手机号授权 code 换真实号码并落库
     *
     * @return 绑定后的手机号
     */
    String bindPhone(Long userId, AppPhoneBindBo bo);

    /**
     * 绑定身份证号（FR-A10）：18 位含校验位校验；已绑定允许覆盖修正（输错场景）
     *
     * @return 绑定后的身份证号
     */
    String bindIdCard(Long userId, AppIdCardBindBo bo);
}

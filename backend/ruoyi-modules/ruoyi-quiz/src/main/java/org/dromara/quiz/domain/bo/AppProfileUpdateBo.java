package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学员资料编辑入参（昵称必填；头像 URL 可空，空则保持不变）
 */
@Data
public class AppProfileUpdateBo {

    /**
     * 昵称（1-30 字）
     */
    @NotBlank(message = "昵称不能为空")
    @Size(min = 1, max = 30, message = "昵称长度需在 1-30 字之间")
    private String nickname;

    /**
     * 头像 URL（来自 /api/user/avatar 上传返回；不修改头像时传 null）
     */
    @Size(max = 512, message = "头像地址不合法")
    private String avatar;
}

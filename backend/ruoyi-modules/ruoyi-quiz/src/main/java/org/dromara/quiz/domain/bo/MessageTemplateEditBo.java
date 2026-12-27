package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 订阅消息模板编辑 bo（回填模板 id、启停、备注；场景固定不可增删）
 *
 * @author quiz
 */
@Data
public class MessageTemplateEditBo {

    /**
     * 模板配置 id
     */
    @NotNull(message = "模板 id 不能为空")
    private Long id;

    /**
     * 微信订阅消息模板 id（公众平台申请后回填）
     */
    @Size(max = 64, message = "模板 id 长度不能超过 64")
    private String templateId;

    /**
     * 状态：ON 启用 / OFF 停用
     */
    @NotBlank(message = "状态不能为空")
    private String status;

    /**
     * 备注（模板字段说明等）
     */
    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;

}

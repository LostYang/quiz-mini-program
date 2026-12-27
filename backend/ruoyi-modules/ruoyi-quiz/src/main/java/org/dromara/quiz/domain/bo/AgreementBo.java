package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.Agreement;

import java.io.Serial;
import java.io.Serializable;

/**
 * 协议业务对象（agreement）
 */
@Data
@AutoMapper(target = Agreement.class, reverseConvertGenerate = false)
public class AgreementBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（修改时必填）
     */
    private Long id;

    /**
     * 类型：USER 用户协议 / PRIVACY 隐私政策 / COURSE 课程服务协议 / PURCHASE 购买协议 / AFTER_SALES 售后规则
     */
    @NotBlank(message = "协议类型不能为空")
    @Pattern(regexp = "USER|PRIVACY|COURSE|PURCHASE|AFTER_SALES", message = "协议类型不合法")
    private String type;

    /**
     * 标题
     */
    @NotBlank(message = "协议标题不能为空")
    @Size(max = 128, message = "协议标题不能超过128个字符")
    private String title;

    /**
     * 内容（富文本）
     */
    @NotBlank(message = "协议内容不能为空")
    private String content;

    /**
     * 状态：ON 上线 / OFF 下线
     */
    private String status;
}

package org.dromara.quiz.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.quiz.domain.CustomerService;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客服信息业务对象（customer_service，单行配置）
 */
@Data
@AutoMapper(target = CustomerService.class, reverseConvertGenerate = false)
public class CustomerServiceBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 客服电话
     */
    @Size(max = 32, message = "客服电话不能超过32个字符")
    private String phone;

    /**
     * 客服微信号
     */
    @Size(max = 64, message = "客服微信号不能超过64个字符")
    private String wechatId;

    /**
     * 服务时间说明
     */
    @Size(max = 128, message = "服务时间说明不能超过128个字符")
    private String workTime;

    /**
     * 客服二维码图片 URL
     */
    @Size(max = 500, message = "二维码地址不能超过500个字符")
    private String qrCode;

    /**
     * 状态：ON 展示 / OFF 隐藏
     */
    private String status;
}

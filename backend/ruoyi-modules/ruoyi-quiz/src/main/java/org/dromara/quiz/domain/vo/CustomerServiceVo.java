package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.CustomerService;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 客服信息视图对象（customer_service）
 */
@Data
@AutoMapper(target = CustomerService.class)
public class CustomerServiceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（固定 1）
     */
    private Long id;

    /**
     * 客服电话
     */
    private String phone;

    /**
     * 客服微信号
     */
    private String wechatId;

    /**
     * 服务时间说明
     */
    private String workTime;

    /**
     * 客服二维码图片 URL
     */
    private String qrCode;

    /**
     * 状态：ON 展示 / OFF 隐藏
     */
    private String status;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}

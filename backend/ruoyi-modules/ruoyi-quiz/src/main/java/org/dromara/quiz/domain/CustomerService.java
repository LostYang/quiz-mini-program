package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 客服信息对象 customer_service（单行配置，需求 FR-AC05）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("customer_service")
public class CustomerService extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（固定 1，单行配置）
     */
    @TableId(value = "id")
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

}

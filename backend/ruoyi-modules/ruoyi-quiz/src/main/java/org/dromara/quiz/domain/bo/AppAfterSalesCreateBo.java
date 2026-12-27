package org.dromara.quiz.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学员端售后工单提交入参（POST /api/after-sales）
 * <p>
 * 仅技术修复/补发授权/内容更正类问题，不涉及退款（需求 §8.6）。
 */
@Data
public class AppAfterSalesCreateBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 类型：VIDEO 视频无法播放 / ACCOUNT 账号换绑 / UNLOCKED 课程未解锁 / CONTENT 内容错误 / OTHER 其他
     */
    @NotBlank(message = "工单类型不能为空")
    @Pattern(regexp = "VIDEO|ACCOUNT|UNLOCKED|CONTENT|OTHER", message = "工单类型仅支持 VIDEO/ACCOUNT/UNLOCKED/CONTENT/OTHER")
    private String type;

    /**
     * 问题描述
     */
    @NotBlank(message = "问题描述不能为空")
    @Size(min = 5, max = 1000, message = "问题描述长度需在 5~1000 个字符之间")
    private String content;

    /**
     * 关联课程 id（可选：视频无法播放/课程未解锁时填写便于定位）
     */
    private Long courseId;

    /**
     * 关联订单 id（可选：从订单详情发起售后时携带，用于客服核对支付）
     */
    private Long orderId;
}

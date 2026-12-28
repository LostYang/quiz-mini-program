package org.dromara.quiz.domain.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 对账单导出VO（Excel 列头中文；口径=日期范围内已支付订单，含微信交易号）
 */
@Data
@NoArgsConstructor
public class ReconciliationExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 支付日期（yyyy-MM-dd）
     */
    @ExcelProperty(value = "支付日期")
    private String paidDate;

    /**
     * 订单号
     */
    @ExcelProperty(value = "订单号")
    private String orderNo;

    /**
     * 微信虚拟支付交易号
     */
    @ExcelProperty(value = "微信交易号")
    private String transactionId;

    /**
     * 学员昵称
     */
    @ExcelProperty(value = "学员昵称")
    private String nickname;

    /**
     * 课程名称
     */
    @ExcelProperty(value = "课程名称")
    private String courseName;

    /**
     * 实付金额（分）
     */
    @ExcelProperty(value = "实付金额(分)")
    private Long amount;

    /**
     * 渠道（中文）
     */
    @ExcelProperty(value = "渠道")
    private String channel;

    /**
     * 备注
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 支付时间
     */
    @ExcelProperty(value = "支付时间")
    private LocalDateTime paidAt;

    /**
     * 下单时间
     */
    @ExcelProperty(value = "下单时间")
    private LocalDateTime createdAt;
}

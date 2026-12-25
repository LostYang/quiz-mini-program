package org.dromara.quiz.domain.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单导出VO（Excel 列头中文）
 */
@Data
@NoArgsConstructor
public class OrderExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单号
     */
    @ExcelProperty(value = "订单号")
    private String orderNo;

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
     * 状态
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 渠道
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
     * 创建时间
     */
    @ExcelProperty(value = "创建时间")
    private LocalDateTime createdAt;
}

package org.dromara.quiz.domain.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.io.Serial;
import java.io.Serializable;

/**
 * 批量开通手机号名单导入对象（Excel 行对象，第一列手机号）
 *
 * @author quiz
 */
@Data
@NoArgsConstructor
public class PhoneImportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 手机号（需已在小程序「我的-编辑资料」绑定）
     */
    @ExcelProperty(value = "手机号")
    private String phone;
}

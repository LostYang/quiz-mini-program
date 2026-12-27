package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 批量开通结果条目（FR-AU05）
 *
 * @author quiz
 */
@Data
public class BatchGrantItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 学员 id（未匹配到时为空）
     */
    private Long userId;

    /**
     * 处理结果：GRANTED 已开通 / ALREADY 已拥有 / NOT_FOUND 未找到学员 / DUPLICATE 手机号对应多名学员 / ERROR 失败
     */
    private String status;

    /**
     * 结果说明
     */
    private String reason;
}

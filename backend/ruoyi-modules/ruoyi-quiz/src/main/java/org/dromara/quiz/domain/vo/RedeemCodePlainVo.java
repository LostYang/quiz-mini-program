package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 兑换码明文（仅批次生成后一次性返回/导出，明文不落库、不可再次查询）
 */
@Data
public class RedeemCodePlainVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 兑换码明文（12 位大写字母数字）
     */
    private String code;
}

package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量开通结果汇总（FR-AU05）
 *
 * @author quiz
 */
@Data
public class BatchGrantResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 名单总数（去重后）
     */
    private Integer total = 0;

    /**
     * 本次新开通数
     */
    private Integer granted = 0;

    /**
     * 原已拥有数（跳过）
     */
    private Integer skipped = 0;

    /**
     * 失败数（未找到学员/手机号重复对应/异常）
     */
    private Integer failed = 0;

    /**
     * 逐条结果
     */
    private List<BatchGrantItemVo> items = new ArrayList<>();
}

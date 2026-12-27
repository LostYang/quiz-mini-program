package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.Agreement;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 协议视图对象（agreement）
 */
@Data
@AutoMapper(target = Agreement.class)
public class AgreementVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 类型：USER 用户协议 / PRIVACY 隐私政策 / COURSE 课程服务协议 / PURCHASE 购买协议 / AFTER_SALES 售后规则
     */
    private String type;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容（富文本）
     */
    private String content;

    /**
     * 状态：ON 上线 / OFF 下线
     */
    private String status;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}

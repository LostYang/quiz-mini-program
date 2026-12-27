package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 协议对象 agreement（用户/隐私/课程/购买/售后，需求 FR-AC06）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agreement")
public class Agreement extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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

}

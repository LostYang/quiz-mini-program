package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 排行榜匿名/实名设置VO（FR-E17：默认匿名，用户可 opt-in 实名上榜）
 */
@Data
public class AppRankSettingVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否实名上榜（true=显示昵称；false=匿名学员）
     */
    private Boolean optIn;
}

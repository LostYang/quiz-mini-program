package org.dromara.quiz.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 模拟考试成绩排行榜VO（FR-E17/FR-AP09：默认匿名，用户可 opt-in 实名，需求 §9.8）
 * <p>
 * 榜单口径：某考试蓝图下全部已交卷记录，每人取最佳成绩（同分用时短者靠前）；
 * 展示前 100 名 + 本人名次（未上榜也返回，便于自我定位）。
 */
@Data
public class AppExamRankVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 考试蓝图 id
     */
    private Long blueprintId;

    /**
     * 考试名称
     */
    private String blueprintName;

    /**
     * 及格线（分）
     */
    private Integer passScore;

    /**
     * 参与人数（有已交卷记录的学员数）
     */
    private Integer participantCount;

    /**
     * 当前用户是否实名上榜（false=匿名展示）
     */
    private Boolean optIn;

    /**
     * 榜单（前 100 名）
     */
    private List<Entry> entries;

    /**
     * 本人名次信息（无交卷记录时为 null）
     */
    private MyEntry mine;

    /**
     * 榜单条目：匿名条目不返回 userId
     */
    @Data
    public static class Entry implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 名次（从 1 开始）
         */
        private Integer rank;

        /**
         * 展示名：opt-in 学员为昵称，否则「匿名学员」
         */
        private String name;

        /**
         * 是否本人
         */
        private Boolean mine;

        /**
         * 得分
         */
        private Integer score;

        /**
         * 试卷满分
         */
        private Integer totalScore;

        /**
         * 是否及格
         */
        private Boolean passed;

        /**
         * 用时（秒）
         */
        private Long durationSeconds;

        /**
         * 交卷时间
         */
        private LocalDateTime submittedAt;
    }

    /**
     * 本人名次信息（不受匿名设置影响，返回自己数据）
     */
    @Data
    public static class MyEntry extends Entry {

        @Serial
        private static final long serialVersionUID = 1L;
    }
}

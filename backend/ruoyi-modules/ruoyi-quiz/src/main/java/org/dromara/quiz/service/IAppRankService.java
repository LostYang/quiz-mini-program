package org.dromara.quiz.service;

import org.dromara.quiz.domain.vo.AppExamRankVo;
import org.dromara.quiz.domain.vo.AppRankSettingVo;

/**
 * 小程序端-成绩排行榜服务（FR-E17/FR-AP09：默认匿名、可 opt-in 实名）
 *
 * @author quiz
 */
public interface IAppRankService {

    /**
     * 考试蓝图成绩排行榜（每人最佳成绩；前 100 名 + 本人名次）
     *
     * @param userId      学员 id
     * @param blueprintId 考试蓝图 id
     */
    AppExamRankVo examRank(Long userId, Long blueprintId);

    /**
     * 查询我的排行榜匿名/实名设置
     */
    AppRankSettingVo getSetting(Long userId);

    /**
     * 更新我的排行榜匿名/实名设置（opt-in 实名上榜）
     */
    void updateSetting(Long userId, Boolean optIn);
}

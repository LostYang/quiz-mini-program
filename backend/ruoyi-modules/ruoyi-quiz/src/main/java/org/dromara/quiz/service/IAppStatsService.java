package org.dromara.quiz.service;

import org.dromara.quiz.domain.vo.AppContinueVo;
import org.dromara.quiz.domain.vo.AppStatsCourseVo;
import org.dromara.quiz.domain.vo.AppStatsSummaryVo;
import org.dromara.quiz.domain.vo.AppStatsTodayVo;

import java.util.List;

/**
 * 小程序端学习统计Service接口（FR-H01 今日概览 / FR-H02 课程进度 / FR-H03 累计统计）
 */
public interface IAppStatsService {

    /**
     * 今日学习概览：答题数、正确率、学习时长、连续天数
     */
    AppStatsTodayVo today(Long userId);

    /**
     * 累计学习统计：总答题、总正确率、错题数、收藏数、考试次数
     */
    AppStatsSummaryVo summary(Long userId);

    /**
     * 我的课程学习进度（已开通课程逐课：题库已做/总题数、正确率、考试次数、最近学习时间）
     */
    List<AppStatsCourseVo> courses(Long userId);

    /**
     * 继续学习（FR-B03/D09）：最近学习课程 + 视频断点 + 题库进度 + 一键继续落点；无学习记录返回 null
     */
    AppContinueVo continueStudy(Long userId);
}

package org.dromara.quiz.controller.app;

import cn.dev33.satoken.annotation.SaIgnore;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.vo.AppContinueVo;
import org.dromara.quiz.domain.vo.AppStatsCourseVo;
import org.dromara.quiz.domain.vo.AppStatsSummaryVo;
import org.dromara.quiz.domain.vo.AppStatsTodayVo;
import org.dromara.quiz.service.IAppStatsService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端学习统计（需求 §6.10：今日概览/累计统计/课程进度）
 * <p>
 * /api/** 学员端独立鉴权，登录态由 AppUserContext 提供
 */
@SaIgnore
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/stats")
public class AppStatsController extends BaseController {

    private final IAppStatsService statsService;

    /**
     * 今日学习概览（FR-H01）：今日答题数/正确率/学习时长/连续天数
     */
    @GetMapping("/today")
    public R<AppStatsTodayVo> today() {
        return R.ok(statsService.today(AppUserContext.getUserId()));
    }

    /**
     * 累计学习统计（FR-H03）：总答题/总正确率/错题数/收藏数/考试次数
     */
    @GetMapping("/summary")
    public R<AppStatsSummaryVo> summary() {
        return R.ok(statsService.summary(AppUserContext.getUserId()));
    }

    /**
     * 我的课程学习进度（FR-H02）：逐课题库进度/正确率/考试次数/最近学习时间
     */
    @GetMapping("/courses")
    public R<List<AppStatsCourseVo>> courses() {
        return R.ok(statsService.courses(AppUserContext.getUserId()));
    }

    /**
     * 继续学习（FR-B03/D09）：最近学习课程 + 视频断点 + 题库进度 + 上次时间 + 一键继续落点
     */
    @GetMapping("/continue")
    public R<AppContinueVo> continueStudy() {
        return R.ok(statsService.continueStudy(AppUserContext.getUserId()));
    }
}

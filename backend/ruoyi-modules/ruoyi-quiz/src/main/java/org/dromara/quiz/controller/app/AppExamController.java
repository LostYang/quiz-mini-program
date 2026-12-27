package org.dromara.quiz.controller.app;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.AppExamAnswerBo;
import org.dromara.quiz.domain.vo.AppExamAttemptVo;
import org.dromara.quiz.domain.vo.AppExamBlueprintVo;
import org.dromara.quiz.domain.vo.AppExamReportVo;
import org.dromara.quiz.service.IAppExamService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端-模拟考试（做题闭环）
 * <p>
 * 蓝图列表、随机组卷开考、限时作答、交卷判分、成绩报告、考试记录。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/exam")
public class AppExamController extends BaseController {

    private final IAppExamService appExamService;

    /**
     * 课程考试蓝图列表（含考试统计）
     */
    @GetMapping("/blueprints")
    public R<List<AppExamBlueprintVo>> blueprints(@RequestParam Long courseId) {
        return R.ok(appExamService.blueprints(AppUserContext.getUserId(), courseId));
    }

    /**
     * 开始考试（随机组卷；进行中则恢复）
     */
    @PostMapping("/start")
    public R<AppExamAttemptVo> start(@RequestParam Long blueprintId) {
        return R.ok(appExamService.start(AppUserContext.getUserId(), blueprintId));
    }

    /**
     * 考试详情（进行中：题目+已答+剩余时间；超时自动交卷）
     */
    @GetMapping("/attempts/{attemptId}")
    public R<AppExamAttemptVo> attemptDetail(@PathVariable Long attemptId) {
        return R.ok(appExamService.attemptDetail(AppUserContext.getUserId(), attemptId));
    }

    /**
     * 保存一题答案（交卷前可反复修改）
     */
    @PostMapping("/attempts/{attemptId}/answer")
    public R<Void> saveAnswer(@PathVariable Long attemptId, @Valid @RequestBody AppExamAnswerBo bo) {
        appExamService.saveAnswer(AppUserContext.getUserId(), attemptId, bo);
        return R.ok();
    }

    /**
     * 交卷（统一判分，返回成绩报告）
     */
    @PostMapping("/attempts/{attemptId}/submit")
    public R<AppExamReportVo> submit(@PathVariable Long attemptId) {
        return R.ok(appExamService.submit(AppUserContext.getUserId(), attemptId));
    }

    /**
     * 切屏上报（FR-E16 防作弊：仅提示与记录），返回累计次数
     */
    @PostMapping("/attempts/{attemptId}/switch")
    public R<Integer> reportSwitch(@PathVariable Long attemptId) {
        return R.ok(appExamService.reportSwitch(AppUserContext.getUserId(), attemptId));
    }

    /**
     * 成绩报告（含逐题解析）
     */
    @GetMapping("/attempts/{attemptId}/report")
    public R<AppExamReportVo> report(@PathVariable Long attemptId) {
        return R.ok(appExamService.report(AppUserContext.getUserId(), attemptId));
    }

    /**
     * 考试记录列表
     */
    @GetMapping("/attempts")
    public R<List<AppExamAttemptVo>> attempts(@RequestParam(required = false) Long courseId) {
        return R.ok(appExamService.attempts(AppUserContext.getUserId(), courseId));
    }
}

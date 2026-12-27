package org.dromara.quiz.service;

import org.dromara.quiz.domain.bo.AppExamAnswerBo;
import org.dromara.quiz.domain.vo.AppExamAttemptVo;
import org.dromara.quiz.domain.vo.AppExamBlueprintVo;
import org.dromara.quiz.domain.vo.AppExamReportVo;

import java.util.List;

/**
 * 小程序端模拟考试Service接口（FR-E01~E13：蓝图组卷、限时、断线恢复、自动评分）
 */
public interface IAppExamService {

    /**
     * 课程的考试蓝图列表（含当前学员考试次数/最好/最近成绩）
     */
    List<AppExamBlueprintVo> blueprints(Long userId, Long courseId);

    /**
     * 开始考试（随机组卷冻结快照；已有进行中的考试直接恢复）
     */
    AppExamAttemptVo start(Long userId, Long blueprintId);

    /**
     * 考试详情（进行中：题目+已答+剩余秒数；超时自动交卷；交卷后仅概要）
     */
    AppExamAttemptVo attemptDetail(Long userId, Long attemptId);

    /**
     * 保存/更新一题答案（不判分，交卷统一判）
     */
    void saveAnswer(Long userId, Long attemptId, AppExamAnswerBo bo);

    /**
     * 交卷（统一判分、错题入本，返回成绩报告）
     */
    AppExamReportVo submit(Long userId, Long attemptId);

    /**
     * 切屏上报（FR-E16 防作弊：仅提示与记录），返回累计次数
     */
    int reportSwitch(Long userId, Long attemptId);

    /**
     * 成绩报告（交卷后可查，含逐题解析）
     */
    AppExamReportVo report(Long userId, Long attemptId);

    /**
     * 考试记录列表（FR-E13）
     */
    List<AppExamAttemptVo> attempts(Long userId, Long courseId);
}

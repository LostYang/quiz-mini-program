package org.dromara.quiz.service;

import org.dromara.quiz.domain.bo.AppPracticeAnswerBo;
import org.dromara.quiz.domain.bo.AppPracticeStartBo;
import org.dromara.quiz.domain.vo.AppChapterVo;
import org.dromara.quiz.domain.vo.AppPracticeAnswerVo;
import org.dromara.quiz.domain.vo.AppPracticeFinishedVo;
import org.dromara.quiz.domain.vo.AppPracticeSessionVo;

import java.util.List;

/**
 * 小程序端练习Service接口（FR-D01~D03/D07~D11：顺序/随机/章节练习、错题重练、断点续答）
 */
public interface IAppPracticeService {

    /**
     * 课程题库章节列表（含在架题目数，题库 Tab 导航用）
     */
    List<AppChapterVo> chapters(Long courseId);

    /**
     * 开始练习（创建会话并返回题目列表；未开通仅返回试做数量）
     */
    AppPracticeSessionVo start(Long userId, AppPracticeStartBo bo);

    /**
     * 会话详情（题目 + 已作答回显，用于断点续答）
     */
    AppPracticeSessionVo detail(Long userId, Long sessionId);

    /**
     * 最近进行中的会话（继续上次；无则返回 null）
     */
    AppPracticeSessionVo last(Long userId, Long courseId);

    /**
     * 作答一题（即时判分并返回反馈；答错自动入错题本）
     */
    AppPracticeAnswerVo answer(Long userId, Long sessionId, AppPracticeAnswerBo bo);

    /**
     * 结束练习（汇总正确率、用时、错题数）
     */
    AppPracticeFinishedVo finish(Long userId, Long sessionId);
}

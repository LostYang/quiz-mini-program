package org.dromara.quiz.service;

import org.dromara.quiz.domain.vo.ChapterTaskVo;

import java.util.List;
import java.util.Map;

/**
 * 章节任务点进度与解锁Service（FR-V10/V11）
 * <p>
 * 统一口径（单机构数据量小，内存组装）：
 * 1. VIDEO 任务：章节下全部上架课时 learning_progress.completed=1 视为完成，进度值=已完成课时数；
 * 2. PRACTICE 任务：该课程练习会话中去重做题数（做过即计，含答错）；
 * 3. EXAM 任务：该课程模拟考试及格次数（exam_attempt.passed=1）；
 * 4. 章节完成：该章任务点全部完成；未配置任务点的章节视为完成（不阻塞解锁链）；
 * 5. 顺序解锁：仅 SEQUENTIAL 模式生效，第 1 章恒解锁，后续章节需前面章节全部完成。
 *
 * @author quiz
 */
public interface IChapterTaskService {

    /**
     * 计算课程全部章节的任务点进度与完成状态
     *
     * @param courseId    课程 id
     * @param userIdOrNull 学员 id（未登录按无进度计算，仅展示配置）
     * @return chapterId → 章节进度（tasks 已按 sort 升序，含 currentValue/done；finished=任务点全部完成）
     */
    Map<Long, ChapterProgress> chapterProgress(Long courseId, Long userIdOrNull);

    /**
     * 顺序解锁校验：章节是否对该学员解锁（FREE 模式或未登录恒 true）
     *
     * @param courseId    课程 id
     * @param chapterId   视频章节 id
     * @param userIdOrNull 学员 id（未登录不锁，试看逻辑另行控制）
     * @return true 解锁可播
     */
    boolean isChapterUnlocked(Long courseId, Long chapterId, Long userIdOrNull);

    /**
     * 章节进度聚合结果
     */
    record ChapterProgress(List<ChapterTaskVo> tasks, boolean finished) {
    }
}

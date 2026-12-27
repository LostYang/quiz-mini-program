package org.dromara.quiz.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.vo.AppFavoriteVo;

import java.util.List;

/**
 * 学员端题目收藏（FR-G06~G09）：收藏/取消、状态查询、收藏夹
 */
public interface IAppFavoriteService {

    /**
     * 收藏/取消收藏（幂等 toggle）
     *
     * @return true 表示当前已收藏，false 表示已取消
     */
    boolean toggle(Long userId, Long questionId);

    /**
     * 批量查询已收藏的题目 id（练习页初始化星标）
     */
    List<Long> status(Long userId, List<Long> questionIds);

    /**
     * 收藏夹列表（仅展示在架题目，可按课程筛选，收藏时间倒序）
     */
    PageResult<AppFavoriteVo> list(Long userId, Long courseId, PageQuery pageQuery);
}

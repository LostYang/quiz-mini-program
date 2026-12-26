package org.dromara.quiz.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.quiz.domain.vo.AppWrongBookVo;

/**
 * 小程序端错题本Service接口（FR-G01~G04）
 */
public interface IAppWrongBookService {

    /**
     * 错题本分页（默认仅未掌握）
     *
     * @param courseId      课程 id（可空）
     * @param onlyUnmastered true 仅未掌握 / false 全部
     */
    PageResult<AppWrongBookVo> page(Long userId, Long courseId, boolean onlyUnmastered, PageQuery pageQuery);

    /**
     * 标记已掌握（手动移出练习范围）
     */
    boolean markMastered(Long userId, Long questionId);

    /**
     * 答错收录（upsert：wrong_count+1、重置掌握标记）
     */
    void recordWrong(Long userId, Long courseId, Long questionId);

    /**
     * 错题重练答对自动标记掌握
     */
    void markMastered(Long userId, Long courseId, Long questionId);
}

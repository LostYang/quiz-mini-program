package org.dromara.quiz.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.bo.NoteSaveBo;
import org.dromara.quiz.domain.vo.AppNoteVo;

import java.util.List;

/**
 * 学员端题目笔记服务接口（FR-G08/G09/J06）
 */
public interface IAppNoteService {

    /**
     * 保存笔记（每题一条，重复保存覆盖更新；旧笔记逻辑删除后自动复活）
     */
    void save(Long userId, NoteSaveBo bo);

    /**
     * 批量查询题目笔记（练习页回显，仅返回 questionId/content/updatedAt）
     */
    List<AppNoteVo> status(Long userId, List<Long> questionIds);

    /**
     * 我的笔记分页（含题目归属课程信息，仅展示在架题目）
     */
    PageResult<AppNoteVo> list(Long userId, Long courseId, PageQuery pageQuery);

    /**
     * 删除笔记（逻辑删除，唯一键保留可复活）
     */
    void remove(Long userId, Long questionId);

}

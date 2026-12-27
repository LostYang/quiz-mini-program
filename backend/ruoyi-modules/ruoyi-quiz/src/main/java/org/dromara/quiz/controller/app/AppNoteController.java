package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.NoteSaveBo;
import org.dromara.quiz.domain.bo.NoteStatusBo;
import org.dromara.quiz.domain.vo.AppNoteVo;
import org.dromara.quiz.service.IAppNoteService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端-题目笔记（FR-G08/G09/J06：做题随手记、跨设备同步、我的笔记）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/note")
public class AppNoteController extends BaseController {

    private final IAppNoteService appNoteService;

    /**
     * 保存笔记：每题一条，重复保存覆盖更新
     */
    @RepeatSubmit
    @PostMapping("/save")
    public R<Void> save(@Validated @RequestBody NoteSaveBo bo) {
        appNoteService.save(AppUserContext.getUserId(), bo);
        return R.ok();
    }

    /**
     * 批量查询题目笔记（练习页题目笔记标记与回显）
     */
    @PostMapping("/status")
    public R<List<AppNoteVo>> status(@Validated @RequestBody NoteStatusBo bo) {
        return R.ok(appNoteService.status(AppUserContext.getUserId(), bo.getQuestionIds()));
    }

    /**
     * 我的笔记分页（可按课程过滤）
     *
     * @param courseId 课程 id（可选）
     */
    @GetMapping("/list")
    public R<PageResult<AppNoteVo>> list(Long courseId, PageQuery pageQuery) {
        return R.ok(appNoteService.list(AppUserContext.getUserId(), courseId, pageQuery));
    }

    /**
     * 删除笔记（逻辑删除，重新保存自动复活）
     */
    @RepeatSubmit
    @DeleteMapping("/{questionId}")
    public R<Void> remove(@PathVariable Long questionId) {
        appNoteService.remove(AppUserContext.getUserId(), questionId);
        return R.ok();
    }
}

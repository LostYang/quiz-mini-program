package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.vo.AppWrongBookVo;
import org.dromara.quiz.service.IAppWrongBookService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-错题本
 * <p>
 * 错题筛选浏览、标记掌握；错题重练入口见 POST /api/practice/start（mode=WRONG）。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/wrong-book")
public class AppWrongBookController extends BaseController {

    private final IAppWrongBookService appWrongBookService;

    /**
     * 错题本分页（默认仅未掌握）
     */
    @GetMapping
    public R<PageResult<AppWrongBookVo>> page(@RequestParam(required = false) Long courseId,
                                              @RequestParam(defaultValue = "true") boolean onlyUnmastered,
                                              PageQuery pageQuery) {
        return R.ok(appWrongBookService.page(AppUserContext.getUserId(), courseId, onlyUnmastered, pageQuery));
    }

    /**
     * 标记已掌握
     */
    @PostMapping("/{questionId}/mastered")
    public R<Void> markMastered(@PathVariable Long questionId) {
        return appWrongBookService.markMastered(AppUserContext.getUserId(), questionId) ? R.ok() : R.fail("错题不存在");
    }
}

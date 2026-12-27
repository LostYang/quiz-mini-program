package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.FavoriteStatusBo;
import org.dromara.quiz.domain.bo.FavoriteToggleBo;
import org.dromara.quiz.domain.vo.AppFavoriteVo;
import org.dromara.quiz.service.IAppFavoriteService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端-题目收藏（FR-G06~G09 收藏闭环：练习中收藏/取消、收藏夹、生成收藏练习）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/favorite")
public class AppFavoriteController extends BaseController {

    private final IAppFavoriteService favoriteService;

    /**
     * 收藏/取消收藏（幂等 toggle，返回当前状态）
     */
    @RepeatSubmit
    @PostMapping("/toggle")
    public R<Boolean> toggle(@Validated @RequestBody FavoriteToggleBo bo) {
        return R.ok(favoriteService.toggle(AppUserContext.getUserId(), bo.getQuestionId()));
    }

    /**
     * 批量查询收藏状态（练习页初始化星标）
     */
    @PostMapping("/status")
    public R<List<Long>> status(@Validated @RequestBody FavoriteStatusBo bo) {
        return R.ok(favoriteService.status(AppUserContext.getUserId(), bo.getQuestionIds()));
    }

    /**
     * 收藏夹列表（FR-G07 可按课程筛选，收藏时间倒序）
     */
    @GetMapping("/list")
    public R<PageResult<AppFavoriteVo>> list(@RequestParam(required = false) Long courseId,
                                             PageQuery pageQuery) {
        return R.ok(favoriteService.list(AppUserContext.getUserId(), courseId, pageQuery));
    }
}

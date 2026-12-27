package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.bo.VideoProgressBo;
import org.dromara.quiz.domain.vo.PlayAuthVo;
import org.dromara.quiz.domain.vo.VideoProgressVo;
import org.dromara.quiz.service.IAppVideoService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-视频播放（需求 §6.4）
 * <p>
 * 播放鉴权允许游客访问（仅试看课时可播放，FR-V14）；
 * 进度上报与断点查询必须登录（AppUserContext.getUserId 未登录抛 401）。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/videos")
public class AppVideoController extends BaseController {

    private final IAppVideoService appVideoService;

    /**
     * 播放鉴权（FR-V15/V16）：返回签名播放地址 + 断点位置
     */
    @RateLimiter(key = "api:video:play-auth", count = 30, time = 60, limitType = LimitType.IP)
    @PostMapping("/{id}/play-auth")
    public R<PlayAuthVo> playAuth(@PathVariable Long id) {
        return R.ok(appVideoService.playAuth(AppUserContext.getUserIdOrNull(), id));
    }

    /**
     * 进度上报（FR-V07）：播放中每 15 秒 / 暂停 / 退出时调用
     */
    @RateLimiter(key = "api:video:progress", count = 120, time = 60, limitType = LimitType.IP)
    @PostMapping("/{id}/progress")
    public R<VideoProgressVo> report(@PathVariable Long id, @Validated @RequestBody VideoProgressBo bo) {
        return R.ok(appVideoService.reportProgress(AppUserContext.getUserId(), id, bo));
    }

    /**
     * 断点续看位置查询（FR-V06）
     */
    @GetMapping("/{id}/progress")
    public R<VideoProgressVo> progress(@PathVariable Long id) {
        return R.ok(appVideoService.progress(AppUserContext.getUserId(), id));
    }
}

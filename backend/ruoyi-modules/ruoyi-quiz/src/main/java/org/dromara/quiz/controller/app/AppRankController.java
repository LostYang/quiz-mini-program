package org.dromara.quiz.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.vo.AppExamRankVo;
import org.dromara.quiz.domain.vo.AppRankSettingVo;
import org.dromara.quiz.service.IAppRankService;
import org.dromara.quiz.utils.AppUserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端-成绩排行榜（FR-E17/FR-AP09：默认匿名，用户可 opt-in 实名上榜，需求 §9.8）
 * <p>
 * 榜单口径：某考试蓝图下每人最佳成绩（前 100 名 + 本人名次）；
 * 匿名条目仅显示「匿名学员」，不返回 userId。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/rank")
public class AppRankController extends BaseController {

    private final IAppRankService appRankService;

    /**
     * 考试成绩排行榜
     */
    @GetMapping("/exam")
    public R<AppExamRankVo> examRank(@RequestParam Long blueprintId) {
        return R.ok(appRankService.examRank(AppUserContext.getUserId(), blueprintId));
    }

    /**
     * 我的排行榜匿名/实名设置
     */
    @GetMapping("/setting")
    public R<AppRankSettingVo> setting() {
        return R.ok(appRankService.getSetting(AppUserContext.getUserId()));
    }

    /**
     * 更新排行榜匿名/实名设置（true=实名上榜显示昵称）
     */
    @PostMapping("/setting")
    public R<Void> updateSetting(@RequestBody AppRankSettingVo vo) {
        appRankService.updateSetting(AppUserContext.getUserId(), vo.getOptIn());
        return R.ok();
    }
}

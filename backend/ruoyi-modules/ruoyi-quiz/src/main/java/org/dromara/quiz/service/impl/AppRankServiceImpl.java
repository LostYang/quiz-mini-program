package org.dromara.quiz.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.ExamAttempt;
import org.dromara.quiz.domain.ExamBlueprint;
import org.dromara.quiz.domain.UserProfile;
import org.dromara.quiz.domain.vo.AppExamRankVo;
import org.dromara.quiz.domain.vo.AppRankSettingVo;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.ExamAttemptMapper;
import org.dromara.quiz.mapper.ExamBlueprintMapper;
import org.dromara.quiz.mapper.UserProfileMapper;
import org.dromara.quiz.service.IAppRankService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 成绩排行榜服务实现（FR-E17/FR-AP09：默认匿名、用户可 opt-in 实名）
 * <p>
 * 榜单口径：某考试蓝图下全部已交卷记录，每人取最佳成绩
 * （得分高优先；同分用时短优先；再按交卷时间早者优先）；仅展示前 100 名；
 * 匿名条目不返回 userId，仅显示「匿名学员」。
 *
 * @author quiz
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppRankServiceImpl implements IAppRankService {

    /**
     * 榜单展示上限（前 100 名）
     */
    private static final int TOP_SIZE = 100;
    private static final String ANONYMOUS_NAME = "匿名学员";

    private final ExamBlueprintMapper blueprintMapper;
    private final ExamAttemptMapper attemptMapper;
    private final AppUserMapper appUserMapper;
    private final UserProfileMapper userProfileMapper;

    @Override
    public AppExamRankVo examRank(Long userId, Long blueprintId) {
        ExamBlueprint blueprint = blueprintMapper.selectById(blueprintId);
        if (blueprint == null) {
            throw new ServiceException("考试不存在");
        }
        List<ExamAttempt> attempts = attemptMapper.selectList(Wrappers.lambdaQuery(ExamAttempt.class)
            .select(ExamAttempt::getUserId, ExamAttempt::getScore, ExamAttempt::getTotalScore,
                ExamAttempt::getPassed, ExamAttempt::getStartedAt, ExamAttempt::getSubmittedAt)
            .eq(ExamAttempt::getBlueprintId, blueprintId)
            .in(ExamAttempt::getStatus, "SUBMITTED", "AUTO_SUBMITTED"));
        // 每人取最佳成绩
        Map<Long, ExamAttempt> best = new HashMap<>();
        for (ExamAttempt attempt : attempts) {
            best.merge(attempt.getUserId(), attempt, (cur, cand) -> isBetter(cand, cur) ? cand : cur);
        }
        List<ExamAttempt> ranked = best.values().stream()
            .sorted(BEST_ORDER)
            .collect(Collectors.toList());

        AppExamRankVo vo = new AppExamRankVo();
        vo.setBlueprintId(blueprint.getId());
        vo.setBlueprintName(blueprint.getName());
        vo.setPassScore(blueprint.getPassScore());
        vo.setParticipantCount(ranked.size());
        vo.setOptIn(isOptIn(userId));

        // 批量取昵称与实名设置，生成榜单条目
        List<Long> userIds = ranked.stream().map(ExamAttempt::getUserId).toList();
        Map<Long, String> nicknameMap = nicknameMap(userIds);
        Map<Long, Boolean> optInMap = optInMap(userIds);
        List<AppExamRankVo.Entry> entries = new ArrayList<>();
        for (int i = 0; i < ranked.size() && i < TOP_SIZE; i++) {
            ExamAttempt attempt = ranked.get(i);
            AppExamRankVo.Entry entry = toEntry(i + 1, attempt, attempt.getUserId().equals(userId));
            Boolean optIn = optInMap.get(attempt.getUserId());
            entry.setName(Boolean.TRUE.equals(optIn) ? nicknameMap.get(attempt.getUserId()) : ANONYMOUS_NAME);
            entries.add(entry);
        }
        vo.setEntries(entries);

        // 本人名次（无论是否进入前 100；未交卷为 null）
        for (int i = 0; i < ranked.size(); i++) {
            if (ranked.get(i).getUserId().equals(userId)) {
                AppExamRankVo.MyEntry mine = new AppExamRankVo.MyEntry();
                mine.setRank(i + 1);
                mine.setMine(true);
                mine.setName("我");
                mine.setScore(ranked.get(i).getScore());
                mine.setTotalScore(ranked.get(i).getTotalScore());
                mine.setPassed(ranked.get(i).getPassed() != null && ranked.get(i).getPassed() == 1);
                mine.setDurationSeconds(durationSeconds(ranked.get(i)));
                mine.setSubmittedAt(ranked.get(i).getSubmittedAt());
                vo.setMine(mine);
                break;
            }
        }
        return vo;
    }

    @Override
    public AppRankSettingVo getSetting(Long userId) {
        AppRankSettingVo vo = new AppRankSettingVo();
        vo.setOptIn(isOptIn(userId));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSetting(Long userId, Boolean optIn) {
        UserProfile profile = userProfileMapper.selectOne(Wrappers.lambdaQuery(UserProfile.class)
            .eq(UserProfile::getUserId, userId));
        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setRankOptIn(Boolean.TRUE.equals(optIn) ? 1 : 0);
            userProfileMapper.insert(profile);
        } else {
            userProfileMapper.update(null, Wrappers.lambdaUpdate(UserProfile.class)
                .set(UserProfile::getRankOptIn, Boolean.TRUE.equals(optIn) ? 1 : 0)
                .eq(UserProfile::getId, profile.getId()));
        }
        log.info("排行榜匿名设置更新：user={}, optIn={}", userId, optIn);
    }

    /**
     * 最佳成绩排序：得分降序 → 用时升序 → 交卷时间升序
     */
    private static final Comparator<ExamAttempt> BEST_ORDER = Comparator
        .comparing((ExamAttempt a) -> ObjectUtil.defaultIfNull(a.getScore(), 0)).reversed()
        .thenComparing(AppRankServiceImpl::durationSeconds)
        .thenComparing(a -> ObjectUtil.defaultIfNull(a.getSubmittedAt(), a.getStartedAt()));

    /**
     * 候选成绩是否优于当前（每人最佳）
     */
    private boolean isBetter(ExamAttempt candidate, ExamAttempt current) {
        int cmp = ObjectUtil.defaultIfNull(candidate.getScore(), 0)
            - ObjectUtil.defaultIfNull(current.getScore(), 0);
        if (cmp != 0) {
            return cmp > 0;
        }
        return BEST_ORDER.compare(candidate, current) < 0;
    }

    private static Long durationSeconds(ExamAttempt attempt) {
        if (attempt.getSubmittedAt() == null || attempt.getStartedAt() == null) {
            return 0L;
        }
        return Math.max(0, Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).getSeconds());
    }

    /**
     * 学员 id → 昵称（允许 null 值）
     */
    private Map<Long, String> nicknameMap(List<Long> userIds) {
        Map<Long, String> map = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return map;
        }
        appUserMapper.selectByIds(userIds).forEach(u -> map.put(u.getId(), u.getNickname()));
        return map;
    }

    /**
     * 学员 id → 是否实名上榜
     */
    private Map<Long, Boolean> optInMap(List<Long> userIds) {
        Map<Long, Boolean> map = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return map;
        }
        userProfileMapper.selectList(Wrappers.lambdaQuery(UserProfile.class)
                .select(UserProfile::getUserId, UserProfile::getRankOptIn)
                .in(UserProfile::getUserId, userIds))
            .forEach(p -> map.put(p.getUserId(), p.getRankOptIn() != null && p.getRankOptIn() == 1));
        return map;
    }

    /**
     * 当前学员是否实名上榜（无档案视为匿名）
     */
    private boolean isOptIn(Long userId) {
        UserProfile profile = userProfileMapper.selectOne(Wrappers.lambdaQuery(UserProfile.class)
            .select(UserProfile::getRankOptIn)
            .eq(UserProfile::getUserId, userId));
        return profile != null && profile.getRankOptIn() != null && profile.getRankOptIn() == 1;
    }

    private AppExamRankVo.Entry toEntry(int rank, ExamAttempt attempt, boolean mine) {
        AppExamRankVo.Entry entry = new AppExamRankVo.Entry();
        entry.setRank(rank);
        entry.setMine(mine);
        entry.setScore(attempt.getScore());
        entry.setTotalScore(attempt.getTotalScore());
        entry.setPassed(attempt.getPassed() != null && attempt.getPassed() == 1);
        entry.setDurationSeconds(durationSeconds(attempt));
        entry.setSubmittedAt(attempt.getSubmittedAt());
        return entry;
    }
}

package org.dromara.quiz.controller.app;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.Announcement;
import org.dromara.quiz.domain.Banner;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.DailyChallenge;
import org.dromara.quiz.domain.vo.AnnouncementVo;
import org.dromara.quiz.domain.vo.BannerVo;
import org.dromara.quiz.domain.vo.DailyChallengeVo;
import org.dromara.quiz.mapper.AnnouncementMapper;
import org.dromara.quiz.mapper.BannerMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.DailyChallengeMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序端-首页运营内容（Banner 轮播 / 公告 / 每日一练）
 * <p>
 * 均为只读展示数据，无需登录；每日一练进入做题时才要求学员登录。
 *
 * @author quiz
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/operation")
public class AppOperationController extends BaseController {

    private final BannerMapper bannerMapper;
    private final AnnouncementMapper announcementMapper;
    private final DailyChallengeMapper dailyChallengeMapper;
    private final CourseMapper courseMapper;

    /**
     * 上线 Banner 列表（按排序号升序）
     */
    @GetMapping("/banners")
    public R<List<BannerVo>> banners() {
        return R.ok(bannerMapper.selectVoList(Wrappers.lambdaQuery(Banner.class)
            .eq(Banner::getStatus, "ON")
            .orderByAsc(Banner::getSort)
            .orderByAsc(Banner::getId)));
    }

    /**
     * 生效中公告列表（上线且处于展示时间窗内，按 id 倒序）
     * <p>
 * 含富文本正文，首页公告栏直接渲染，避免二次请求。
     */
    @GetMapping("/announcements")
    public R<List<AnnouncementVo>> announcements() {
        LocalDateTime now = LocalDateTime.now();
        return R.ok(announcementMapper.selectVoList(Wrappers.lambdaQuery(Announcement.class)
            .eq(Announcement::getStatus, "ON")
            .le(Announcement::getStartAt, now)
            .and(w -> w.isNull(Announcement::getEndAt).or().ge(Announcement::getEndAt, now))
            .orderByDesc(Announcement::getId)));
    }

    /**
     * 公告详情（Banner 跳转公告场景）
     */
    @GetMapping("/announcements/{id}")
    public R<AnnouncementVo> announcementDetail(@PathVariable Long id) {
        AnnouncementVo vo = announcementMapper.selectVoById(id);
        if (vo == null || !"ON".equals(vo.getStatus())) {
            return R.fail("公告不存在或已下线");
        }
        return R.ok(vo);
    }

    /**
     * 当日每日一练列表（填充课程名与题数）
     */
    @GetMapping("/daily")
    public R<List<DailyChallengeVo>> daily() {
        List<DailyChallengeVo> list = dailyChallengeMapper.selectVoList(
            Wrappers.lambdaQuery(DailyChallenge.class)
                .eq(DailyChallenge::getChallengeDate, LocalDate.now())
                .orderByAsc(DailyChallenge::getId));
        fillCourseInfo(list);
        return R.ok(list);
    }

    /**
     * 填充课程名与题目数量（单机构数据量小，批量查询内存组装）
     */
    private void fillCourseInfo(List<DailyChallengeVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> courseIds = records.stream().map(DailyChallengeVo::getCourseId).distinct().toList();
        Map<Long, String> courseNameMap = new HashMap<>();
        courseMapper.selectByIds(courseIds).forEach(c -> courseNameMap.put(c.getId(), c.getName()));
        records.forEach(r -> {
            r.setCourseName(courseNameMap.get(r.getCourseId()));
            r.setQuestionCount(StrUtil.isBlank(r.getQuestionIds())
                ? 0 : JsonUtils.parseArray(r.getQuestionIds(), Long.class).size());
        });
    }
}

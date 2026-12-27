package org.dromara.quiz.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseBank;
import org.dromara.quiz.domain.CourseEnrollment;
import org.dromara.quiz.domain.CourseVideo;
import org.dromara.quiz.domain.CourseVideoChapter;
import org.dromara.quiz.domain.LearningProgress;
import org.dromara.quiz.domain.TrainingProject;
import org.dromara.quiz.domain.WorkType;
import org.dromara.quiz.domain.vo.AppCourseVideoVo;
import org.dromara.quiz.domain.vo.CourseChapterVo;
import org.dromara.quiz.domain.vo.CourseVo;
import org.dromara.quiz.domain.vo.WorkTypeVo;
import org.dromara.quiz.enums.EnrollmentSource;
import org.dromara.quiz.enums.EnrollmentStatus;
import org.dromara.quiz.mapper.CourseBankMapper;
import org.dromara.quiz.mapper.CourseEnrollmentMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.CourseVideoChapterMapper;
import org.dromara.quiz.mapper.CourseVideoMapper;
import org.dromara.quiz.mapper.LearningProgressMapper;
import org.dromara.quiz.mapper.TrainingProjectMapper;
import org.dromara.quiz.mapper.WorkTypeMapper;
import org.dromara.quiz.service.IAppCourseService;
import org.dromara.quiz.service.IChapterTaskService;
import org.dromara.quiz.service.IEnrollmentService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 小程序端课程Service实现（单机构数据量小，采用批量查询内存组装）
 */
@RequiredArgsConstructor
@Service
public class AppCourseServiceImpl implements IAppCourseService {

    private final WorkTypeMapper workTypeMapper;
    private final TrainingProjectMapper projectMapper;
    private final CourseMapper courseMapper;
    private final CourseEnrollmentMapper enrollmentMapper;
    private final CourseBankMapper courseBankMapper;
    private final CourseVideoChapterMapper chapterMapper;
    private final CourseVideoMapper videoMapper;
    private final LearningProgressMapper learningProgressMapper;
    private final IEnrollmentService enrollmentService;
    private final IChapterTaskService chapterTaskService;

    @Override
    public List<WorkTypeVo> workTypes() {
        List<WorkType> workTypes = workTypeMapper.selectList(
            Wrappers.lambdaQuery(WorkType.class)
                .eq(WorkType::getStatus, "ENABLED")
                .orderByAsc(WorkType::getSort));
        if (workTypes.isEmpty()) {
            return List.of();
        }
        Set<Long> projectIds = workTypes.stream().map(WorkType::getProjectId).collect(Collectors.toSet());
        Map<Long, String> projectNames = projectMapper.selectBatchIds(projectIds).stream()
            .collect(Collectors.toMap(TrainingProject::getId, TrainingProject::getName));
        return workTypes.stream().map(wt -> {
            WorkTypeVo vo = MapstructUtils.convert(wt, WorkTypeVo.class);
            vo.setProjectName(projectNames.get(wt.getProjectId()));
            return vo;
        }).toList();
    }

    @Override
    public PageResult<CourseVo> coursePage(Long workTypeId, String keyword, Long userId, PageQuery pageQuery) {
        LambdaQueryWrapper<Course> lqw = Wrappers.lambdaQuery(Course.class)
            .eq(Course::getStatus, "ON")
            .eq(workTypeId != null, Course::getWorkTypeId, workTypeId)
            .like(StrUtil.isNotBlank(keyword), Course::getName, keyword)
            .orderByAsc(Course::getSort)
            .orderByDesc(Course::getId);
        Page<CourseVo> page = courseMapper.selectVoPage(pageQuery.build(), lqw);
        fillAuthorized(page.getRecords(), userId);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public CourseVo courseDetail(Long courseId, Long userId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null || !"ON".equals(course.getStatus())) {
            throw new ServiceException("课程不存在或已下架");
        }
        CourseVo vo = MapstructUtils.convert(course, CourseVo.class);
        // 免费课登录即开通（FR-I03 一键开通）：进入详情自动授予长期授权
        if (userId != null && "FREE".equals(course.getChargeType())
            && !enrollmentService.isActive(userId, courseId)) {
            enrollmentService.grant(userId, courseId, EnrollmentSource.FREE.getCode(), null, null);
        }
        fillAuthorized(List.of(vo), userId);
        vo.setBankCount(Math.toIntExact(courseBankMapper.selectCount(
            Wrappers.lambdaQuery(CourseBank.class).eq(CourseBank::getCourseId, courseId))));
        return vo;
    }

    @Override
    public PageResult<CourseVo> myCourses(Long userId, PageQuery pageQuery) {
        // 1. 授权记录（ACTIVE）
        Page<CourseEnrollment> enrollments = enrollmentMapper.selectPage(pageQuery.build(),
            Wrappers.lambdaQuery(CourseEnrollment.class)
                .eq(CourseEnrollment::getUserId, userId)
                .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode())
                .orderByDesc(CourseEnrollment::getStartAt));
        if (enrollments.getRecords().isEmpty()) {
            return PageResult.build(List.of(), enrollments.getTotal());
        }
        // 2. 课程信息组装
        Map<Long, Course> courseMap = courseMapper.selectBatchIds(
                enrollments.getRecords().stream().map(CourseEnrollment::getCourseId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(Course::getId, c -> c));
        List<CourseVo> records = enrollments.getRecords().stream()
            .map(e -> courseMap.get(e.getCourseId()))
            .filter(java.util.Objects::nonNull)
            .map(c -> {
                CourseVo vo = MapstructUtils.convert(c, CourseVo.class);
                vo.setAuthorized(true);
                return vo;
            })
            .toList();
        return PageResult.build(records, enrollments.getTotal());
    }

    @Override
    public List<CourseChapterVo> chapters(Long courseId, Long userId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null || !"ON".equals(course.getStatus())) {
            throw new ServiceException("课程不存在或已下架");
        }
        boolean authorized = userId != null && isAuthorized(userId, courseId);
        List<CourseVideoChapter> chapters = chapterMapper.selectList(
            Wrappers.lambdaQuery(CourseVideoChapter.class)
                .eq(CourseVideoChapter::getCourseId, courseId)
                .eq(CourseVideoChapter::getStatus, "ON")
                .orderByAsc(CourseVideoChapter::getSort));
        if (chapters.isEmpty()) {
            return List.of();
        }
        Set<Long> chapterIds = chapters.stream().map(CourseVideoChapter::getId).collect(Collectors.toSet());
        Map<Long, List<CourseVideo>> videosByChapter = videoMapper.selectList(
                Wrappers.lambdaQuery(CourseVideo.class)
                    .in(CourseVideo::getChapterId, chapterIds)
                    .eq(CourseVideo::getStatus, "ON")
                    .orderByAsc(CourseVideo::getSort)
                    .orderByAsc(CourseVideo::getId))
            .stream()
            .collect(Collectors.groupingBy(CourseVideo::getChapterId, LinkedHashMap::new, Collectors.toList()));
        // 学员学习进度（断点/已看时长/完成标记），目录一次性填充（FR-V06/V08）
        Map<Long, LearningProgress> progressMap = Map.of();
        if (userId != null) {
            Set<Long> videoIds = videosByChapter.values().stream()
                .flatMap(List::stream).map(CourseVideo::getId).collect(Collectors.toSet());
            if (!videoIds.isEmpty()) {
                progressMap = learningProgressMapper.selectList(Wrappers.lambdaQuery(LearningProgress.class)
                        .eq(LearningProgress::getUserId, userId)
                        .in(LearningProgress::getVideoId, videoIds))
                    .stream().collect(Collectors.toMap(LearningProgress::getVideoId, p -> p));
            }
        }
        Map<Long, LearningProgress> pm = progressMap;
        // 章节任务点进度与顺序解锁（FR-V10/V11）：未登录/未授权不锁（试看引流）
        boolean sequential = "SEQUENTIAL".equals(course.getLearnMode()) && userId != null && authorized;
        Map<Long, IChapterTaskService.ChapterProgress> taskProgress =
            chapterTaskService.chapterProgress(courseId, userId);
        boolean prevAllFinished = true;
        List<CourseChapterVo> result = new java.util.ArrayList<>(chapters.size());
        for (CourseVideoChapter ch : chapters) {
            CourseChapterVo vo = new CourseChapterVo();
            vo.setId(ch.getId());
            vo.setName(ch.getName());
            vo.setSort(ch.getSort());
            IChapterTaskService.ChapterProgress progress = taskProgress.get(ch.getId());
            if (progress != null) {
                vo.setTasks(progress.tasks());
                vo.setFinished(progress.finished());
            } else {
                vo.setTasks(List.of());
                vo.setFinished(true);
            }
            vo.setLocked(sequential && !prevAllFinished);
            prevAllFinished = prevAllFinished && Boolean.TRUE.equals(vo.getFinished());
            vo.setVideos(videosByChapter.getOrDefault(ch.getId(), List.of()).stream()
                .map(v -> toVideoVo(v, authorized, pm.get(v.getId()))).toList());
            result.add(vo);
        }
        return result;
    }

    /**
     * 课时视图转换：playable 按授权/试看控制；播放地址不下发（统一走 play-auth 签名）；
     * 附带学员学习进度（未登录或无记录时进度字段为 0）
     */
    private AppCourseVideoVo toVideoVo(CourseVideo video, boolean authorized, LearningProgress lp) {
        AppCourseVideoVo vo = new AppCourseVideoVo();
        vo.setId(video.getId());
        vo.setChapterId(video.getChapterId());
        vo.setTitle(video.getTitle());
        vo.setDuration(video.getDuration());
        vo.setFreeTrial(video.getFreeTrial());
        vo.setPlayable(authorized || Integer.valueOf(1).equals(video.getFreeTrial()));
        vo.setLastPositionSeconds(lp == null ? 0 : lp.getLastPositionSeconds());
        vo.setWatchedSeconds(lp == null ? 0 : lp.getWatchedSeconds());
        vo.setCompleted(lp == null ? 0 : lp.getCompleted());
        return vo;
    }

    /**
     * 单课程授权判断（ACTIVE）
     */
    private boolean isAuthorized(Long userId, Long courseId) {
        return enrollmentMapper.selectCount(
                Wrappers.lambdaQuery(CourseEnrollment.class)
                    .eq(CourseEnrollment::getUserId, userId)
                    .eq(CourseEnrollment::getCourseId, courseId)
                    .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode()))
            > 0;
    }

    /**
     * 批量填充授权状态与工种名
     */
    private void fillAuthorized(List<CourseVo> records, Long userId) {
        if (records.isEmpty()) {
            return;
        }
        // 工种名
        Set<Long> workTypeIds = records.stream().map(CourseVo::getWorkTypeId).collect(Collectors.toSet());
        Map<Long, String> workTypeNames = workTypeMapper.selectBatchIds(workTypeIds).stream()
            .collect(Collectors.toMap(WorkType::getId, WorkType::getName));
        records.forEach(r -> r.setWorkTypeName(workTypeNames.get(r.getWorkTypeId())));

        // 授权状态
        if (userId == null) {
            records.forEach(r -> r.setAuthorized(false));
            return;
        }
        Set<Long> courseIds = records.stream().map(CourseVo::getId).collect(Collectors.toSet());
        Set<Long> authorizedIds = enrollmentMapper.selectList(
                Wrappers.lambdaQuery(CourseEnrollment.class)
                    .eq(CourseEnrollment::getUserId, userId)
                    .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode())
                    .in(CourseEnrollment::getCourseId, courseIds))
            .stream()
            .map(CourseEnrollment::getCourseId)
            .collect(Collectors.toSet());
        records.forEach(r -> r.setAuthorized(authorizedIds.contains(r.getId())));
    }
}

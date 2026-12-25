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
import org.dromara.quiz.domain.CourseEnrollment;
import org.dromara.quiz.domain.TrainingProject;
import org.dromara.quiz.domain.WorkType;
import org.dromara.quiz.domain.vo.CourseVo;
import org.dromara.quiz.domain.vo.WorkTypeVo;
import org.dromara.quiz.enums.EnrollmentStatus;
import org.dromara.quiz.mapper.CourseEnrollmentMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.TrainingProjectMapper;
import org.dromara.quiz.mapper.WorkTypeMapper;
import org.dromara.quiz.service.IAppCourseService;
import org.springframework.stereotype.Service;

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
        fillAuthorized(List.of(vo), userId);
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

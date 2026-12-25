package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseEnrollment;
import org.dromara.quiz.domain.bo.EnrollmentBo;
import org.dromara.quiz.domain.vo.EnrollmentVo;
import org.dromara.quiz.enums.EnrollmentSource;
import org.dromara.quiz.enums.EnrollmentStatus;
import org.dromara.quiz.mapper.CourseEnrollmentMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.service.IEnrollmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程授权Service实现（权限核心）
 * <p>
 * course_enrollment 表 uk_enrollment_user_course(user_id, course_id) 唯一：
 * 回收走状态置 REVOKED 不删记录；重新开通"复活"原记录，避免唯一键冲突。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class EnrollmentServiceImpl implements IEnrollmentService {

    private final CourseEnrollmentMapper enrollmentMapper;
    private final CourseMapper courseMapper;

    @Override
    public boolean isActive(Long userId, Long courseId) {
        return enrollmentMapper.selectCount(buildOneQuery(userId, courseId)
            .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode())) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long grant(Long userId, Long courseId, String source, Long orderId, Long redeemCodeId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new ServiceException("课程不存在");
        }

        CourseEnrollment existing = enrollmentMapper.selectOne(buildOneQuery(userId, courseId));
        if (existing != null) {
            if (EnrollmentStatus.ACTIVE.getCode().equals(existing.getStatus())) {
                throw new ServiceException("已拥有该课程，请勿重复开通");
            }
            // 复活：REVOKED -> ACTIVE，覆盖来源与凭证，清空回收原因
            LocalDateTime now = LocalDateTime.now();
            enrollmentMapper.update(null, Wrappers.lambdaUpdate(CourseEnrollment.class)
                .set(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode())
                .set(CourseEnrollment::getSource, source)
                .set(CourseEnrollment::getOrderId, orderId)
                .set(CourseEnrollment::getRedeemCodeId, redeemCodeId)
                .set(CourseEnrollment::getStartAt, now)
                .set(CourseEnrollment::getRevokedReason, null)
                .eq(CourseEnrollment::getId, existing.getId()));
            return existing.getId();
        }

        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setUserId(userId);
        enrollment.setCourseId(courseId);
        enrollment.setOrderId(orderId);
        enrollment.setRedeemCodeId(redeemCodeId);
        enrollment.setSource(source);
        enrollment.setStartAt(LocalDateTime.now());
        enrollment.setStatus(EnrollmentStatus.ACTIVE.getCode());
        enrollmentMapper.insert(enrollment);
        return enrollment.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean manualGrant(EnrollmentBo bo) {
        if (bo.getSource() == null) {
            bo.setSource(EnrollmentSource.MANUAL.getCode());
        }
        if (isActive(bo.getUserId(), bo.getCourseId())) {
            return false;
        }
        grant(bo.getUserId(), bo.getCourseId(), bo.getSource(), null, null);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean revoke(EnrollmentBo bo) {
        if (bo.getRevokedReason() == null || bo.getRevokedReason().isBlank()) {
            throw new ServiceException("回收原因必填");
        }
        int rows = enrollmentMapper.update(null, Wrappers.lambdaUpdate(CourseEnrollment.class)
            .set(CourseEnrollment::getStatus, EnrollmentStatus.REVOKED.getCode())
            .set(CourseEnrollment::getRevokedReason, bo.getRevokedReason())
            .eq(CourseEnrollment::getUserId, bo.getUserId())
            .eq(CourseEnrollment::getCourseId, bo.getCourseId())
            .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode()));
        return rows > 0;
    }

    @Override
    public PageResult<EnrollmentVo> queryPageList(EnrollmentBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<CourseEnrollment> lqw = Wrappers.lambdaQuery(CourseEnrollment.class)
            .eq(bo.getUserId() != null, CourseEnrollment::getUserId, bo.getUserId())
            .eq(bo.getCourseId() != null, CourseEnrollment::getCourseId, bo.getCourseId())
            .eq(bo.getSource() != null, CourseEnrollment::getSource, bo.getSource())
            .eq(bo.getStatus() != null, CourseEnrollment::getStatus, bo.getStatus())
            .orderByDesc(CourseEnrollment::getCreatedAt);
        Page<EnrollmentVo> page = enrollmentMapper.selectVoPage(pageQuery.build(), lqw);
        fillCourseName(page.getRecords());
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PageResult<EnrollmentVo> queryMyCourses(Long userId, PageQuery pageQuery) {
        LambdaQueryWrapper<CourseEnrollment> lqw = buildOneQuery(userId, null)
            .eq(CourseEnrollment::getStatus, EnrollmentStatus.ACTIVE.getCode())
            .orderByDesc(CourseEnrollment::getStartAt);
        Page<EnrollmentVo> page = enrollmentMapper.selectVoPage(pageQuery.build(), lqw);
        fillCourseName(page.getRecords());
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    /**
     * 学员-课程唯一查询条件
     */
    private LambdaQueryWrapper<CourseEnrollment> buildOneQuery(Long userId, Long courseId) {
        return Wrappers.lambdaQuery(CourseEnrollment.class)
            .eq(CourseEnrollment::getUserId, userId)
            .eq(courseId != null, CourseEnrollment::getCourseId, courseId)
            .last(courseId != null, "limit 1");
    }

    /**
     * 填充课程名称（单机构数据量小，批量查询内存组装）
     */
    private void fillCourseName(List<EnrollmentVo> records) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> courseIds = records.stream().map(EnrollmentVo::getCourseId).distinct().toList();
        courseMapper.selectBatchIds(courseIds)
            .forEach(c -> records.stream()
                .filter(r -> c.getId().equals(r.getCourseId()))
                .findFirst()
                .ifPresent(r -> r.setCourseName(c.getName())));
    }
}

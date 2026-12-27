package org.dromara.quiz.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.CourseBank;
import org.dromara.quiz.domain.CourseEnrollment;
import org.dromara.quiz.domain.CourseVideo;
import org.dromara.quiz.domain.CourseVideoChapter;
import org.dromara.quiz.domain.LearningProgress;
import org.dromara.quiz.domain.Order;
import org.dromara.quiz.domain.QuestionBank;
import org.dromara.quiz.domain.StudyRecord;
import org.dromara.quiz.domain.bo.CourseBankBo;
import org.dromara.quiz.domain.vo.CourseBankVo;
import org.dromara.quiz.mapper.CourseBankMapper;
import org.dromara.quiz.mapper.CourseEnrollmentMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.CourseVideoChapterMapper;
import org.dromara.quiz.mapper.CourseVideoMapper;
import org.dromara.quiz.mapper.LearningProgressMapper;
import org.dromara.quiz.mapper.OrderMapper;
import org.dromara.quiz.mapper.QuestionBankMapper;
import org.dromara.quiz.mapper.StudyRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 课程管理域（管理端）：课程删除与课程-题库绑定维护
 *
 * @author quiz
 */
@RequiredArgsConstructor
@Service
public class CourseManager {

    private final CourseMapper courseMapper;
    private final CourseBankMapper courseBankMapper;
    private final CourseVideoMapper courseVideoMapper;
    private final CourseVideoChapterMapper courseVideoChapterMapper;
    private final CourseEnrollmentMapper enrollmentMapper;
    private final OrderMapper orderMapper;
    private final LearningProgressMapper learningProgressMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final QuestionBankMapper bankMapper;

    /**
     * 删除课程（FR-CC04 补全）：仅允许删除从未开通/售出的课程；
     * 已有学员授权或订单的课程必须走下架（FR-CC08，下架不影响已开通学员），
     * 保证交易与学员权益数据完整
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteCourse(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new ServiceException("课程不存在");
        }
        Long enrollCount = enrollmentMapper.selectCount(Wrappers.lambdaQuery(CourseEnrollment.class)
            .eq(CourseEnrollment::getCourseId, courseId));
        if (enrollCount != null && enrollCount > 0) {
            throw new ServiceException("该课程已有学员开通记录，不可删除，请改用下架（下架不影响已开通学员）");
        }
        Long orderCount = orderMapper.selectCount(Wrappers.lambdaQuery(Order.class)
            .eq(Order::getCourseId, courseId));
        if (orderCount != null && orderCount > 0) {
            throw new ServiceException("该课程已产生订单，不可删除，请改用下架");
        }
        // 级联清理课程自有数据；题库/题目/考试蓝图为共享资源，由各自域管理不联动删除
        courseBankMapper.delete(Wrappers.lambdaQuery(CourseBank.class)
            .eq(CourseBank::getCourseId, courseId));
        courseVideoMapper.delete(Wrappers.lambdaQuery(CourseVideo.class)
            .eq(CourseVideo::getCourseId, courseId));
        courseVideoChapterMapper.delete(Wrappers.lambdaQuery(CourseVideoChapter.class)
            .eq(CourseVideoChapter::getCourseId, courseId));
        // 试看可能产生的学习数据一并清理
        learningProgressMapper.delete(Wrappers.lambdaQuery(LearningProgress.class)
            .eq(LearningProgress::getCourseId, courseId));
        studyRecordMapper.delete(Wrappers.lambdaQuery(StudyRecord.class)
            .eq(StudyRecord::getCourseId, courseId));
        courseMapper.deleteById(courseId);
    }

    /**
     * 课程-题库绑定列表（含题库名）
     */
    public List<CourseBankVo> listBanks(Long courseId) {
        List<CourseBank> binds = courseBankMapper.selectList(Wrappers.lambdaQuery(CourseBank.class)
            .eq(CourseBank::getCourseId, courseId)
            .orderByAsc(CourseBank::getSort)
            .orderByAsc(CourseBank::getId));
        if (binds.isEmpty()) {
            return List.of();
        }
        Set<Long> bankIds = binds.stream().map(CourseBank::getBankId).collect(Collectors.toSet());
        Map<Long, QuestionBank> bankMap = bankMapper.selectBatchIds(bankIds).stream()
            .collect(Collectors.toMap(QuestionBank::getId, Function.identity()));
        List<CourseBankVo> result = new ArrayList<>();
        for (CourseBank bind : binds) {
            CourseBankVo vo = new CourseBankVo();
            vo.setId(bind.getId());
            vo.setCourseId(bind.getCourseId());
            vo.setBankId(bind.getBankId());
            QuestionBank bank = bankMap.get(bind.getBankId());
            vo.setBankName(bank != null ? bank.getName() : "（题库已删除）");
            vo.setIsPrimary(bind.getIsPrimary());
            vo.setSort(bind.getSort());
            result.add(vo);
        }
        return result;
    }

    /**
     * 保存课程-题库绑定（整体覆盖，FR-CC06）：一课程可绑多题库、至多一个主题库
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveBanks(Long courseId, List<CourseBankBo> items) {
        if (courseMapper.selectById(courseId) == null) {
            throw new ServiceException("课程不存在");
        }
        List<CourseBankBo> list = items == null ? List.of() : items;
        Set<Long> bankIds = new HashSet<>();
        for (CourseBankBo item : list) {
            if (item.getBankId() == null) {
                throw new ServiceException("题库 id 不能为空");
            }
            if (!bankIds.add(item.getBankId())) {
                throw new ServiceException("存在重复题库绑定");
            }
        }
        if (!bankIds.isEmpty()) {
            List<QuestionBank> banks = bankMapper.selectBatchIds(bankIds);
            if (banks.size() != bankIds.size()) {
                throw new ServiceException("包含不存在或已删除的题库");
            }
        }
        // 主题库规整：最多保留第一个标记为主库的题库
        boolean primarySeen = false;
        // 全删全插，保证与提交一致
        courseBankMapper.delete(Wrappers.lambdaQuery(CourseBank.class)
            .eq(CourseBank::getCourseId, courseId));
        int index = 0;
        for (CourseBankBo item : list) {
            CourseBank bind = new CourseBank();
            bind.setCourseId(courseId);
            bind.setBankId(item.getBankId());
            boolean primary = Integer.valueOf(1).equals(item.getIsPrimary()) && !primarySeen;
            if (Integer.valueOf(1).equals(item.getIsPrimary())) {
                primarySeen = true;
            }
            bind.setIsPrimary(primary ? 1 : 0);
            bind.setSort(item.getSort() != null ? item.getSort() : index);
            bind.setCreatedAt(LocalDateTime.now());
            courseBankMapper.insert(bind);
            index++;
        }
    }
}

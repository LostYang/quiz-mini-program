package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HtmlUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.ExamAnswer;
import org.dromara.quiz.domain.ExamAttempt;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.vo.ExamAnswerVo;
import org.dromara.quiz.domain.vo.ExamAttemptVo;
import org.dromara.quiz.domain.vo.ExamRecordExportVo;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.ExamAnswerMapper;
import org.dromara.quiz.mapper.ExamAttemptMapper;
import org.dromara.quiz.mapper.ExamBlueprintMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 考试记录管理（管理端只读：记录查询、作答明细、Excel 导出）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/exam/attempt")
public class ExamRecordController extends BaseController {

    private final ExamAttemptMapper examAttemptMapper;
    private final ExamAnswerMapper examAnswerMapper;
    private final ExamBlueprintMapper examBlueprintMapper;
    private final CourseMapper courseMapper;
    private final QuestionMapper questionMapper;
    private final AppUserMapper appUserMapper;

    /**
     * 考试记录分页查询（支持 courseId/userId/status/passed 精确筛选）
     */
    @SaCheckPermission("quiz:examRecord:list")
    @GetMapping("/list")
    public R<PageResult<ExamAttemptVo>> list(ExamAttemptVo query, PageQuery pageQuery) {
        Page<ExamAttemptVo> page = examAttemptMapper.selectVoPage(pageQuery.build(), buildQuery(query));
        fillRelations(page.getRecords());
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 考试记录详情
     */
    @SaCheckPermission("quiz:examRecord:query")
    @GetMapping("/{id}")
    public R<ExamAttemptVo> detail(@PathVariable Long id) {
        ExamAttemptVo vo = examAttemptMapper.selectVoById(id);
        if (vo == null) {
            return R.fail("考试记录不存在");
        }
        fillRelations(List.of(vo));
        return R.ok(vo);
    }

    /**
     * 作答明细（含题干摘要与题型）
     */
    @SaCheckPermission("quiz:examRecord:query")
    @GetMapping("/{id}/answers")
    public R<List<ExamAnswerVo>> answers(@PathVariable Long id) {
        List<ExamAnswerVo> answers = examAnswerMapper.selectVoList(Wrappers.lambdaQuery(ExamAnswer.class)
            .eq(ExamAnswer::getAttemptId, id));
        fillQuestionInfo(answers);
        return R.ok(answers);
    }

    /**
     * 导出当前筛选条件下的考试记录（不分页，全量）
     */
    @SaCheckPermission("quiz:examRecord:export")
    @Log(title = "考试记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(ExamAttemptVo query, HttpServletResponse response) {
        List<ExamAttemptVo> records = examAttemptMapper.selectVoList(buildQuery(query));
        fillRelations(records);
        List<ExamRecordExportVo> list = new ArrayList<>(records.size());
        for (ExamAttemptVo record : records) {
            ExamRecordExportVo row = new ExamRecordExportVo();
            row.setNickname(record.getNickname());
            row.setCourseName(record.getCourseName());
            row.setBlueprintName(record.getBlueprintName());
            row.setStatus(record.getStatus());
            row.setScore(record.getScore());
            row.setTotalScore(record.getTotalScore());
            row.setPassed(passedText(record.getPassed()));
            row.setStartedAt(record.getStartedAt());
            row.setSubmittedAt(record.getSubmittedAt());
            list.add(row);
        }
        ExcelBuilder.of(list, ExamRecordExportVo.class).sheetName("考试记录").toResponse(response);
    }

    /**
     * 查询条件（courseId/userId/status/passed 精确，按开始时间倒序）
     */
    private LambdaQueryWrapper<ExamAttempt> buildQuery(ExamAttemptVo query) {
        return Wrappers.lambdaQuery(ExamAttempt.class)
            .eq(query.getCourseId() != null, ExamAttempt::getCourseId, query.getCourseId())
            .eq(query.getUserId() != null, ExamAttempt::getUserId, query.getUserId())
            .eq(StrUtil.isNotBlank(query.getStatus()), ExamAttempt::getStatus, query.getStatus())
            .eq(query.getPassed() != null, ExamAttempt::getPassed, query.getPassed())
            .orderByDesc(ExamAttempt::getStartedAt);
    }

    /**
     * 批量填充课程名称/蓝图名称/学员昵称（批量取 id 后内存组装，null 安全）
     */
    private void fillRelations(List<ExamAttemptVo> records) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> courseIds = records.stream().map(ExamAttemptVo::getCourseId).filter(Objects::nonNull).distinct().toList();
        List<Long> blueprintIds = records.stream().map(ExamAttemptVo::getBlueprintId).filter(Objects::nonNull).distinct().toList();
        List<Long> userIds = records.stream().map(ExamAttemptVo::getUserId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> courseNameMap = new HashMap<>();
        if (!courseIds.isEmpty()) {
            courseMapper.selectByIds(courseIds).forEach(course -> courseNameMap.put(course.getId(), course.getName()));
        }
        Map<Long, String> blueprintNameMap = new HashMap<>();
        if (!blueprintIds.isEmpty()) {
            examBlueprintMapper.selectByIds(blueprintIds).forEach(blueprint -> blueprintNameMap.put(blueprint.getId(), blueprint.getName()));
        }
        Map<Long, String> nicknameMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            appUserMapper.selectByIds(userIds).forEach(user -> nicknameMap.put(user.getId(), user.getNickname()));
        }
        records.forEach(record -> {
            record.setCourseName(courseNameMap.get(record.getCourseId()));
            record.setBlueprintName(blueprintNameMap.get(record.getBlueprintId()));
            record.setNickname(nicknameMap.get(record.getUserId()));
        });
    }

    /**
     * 批量填充作答明细的题干摘要与题型
     */
    private void fillQuestionInfo(List<ExamAnswerVo> answers) {
        if (answers.isEmpty()) {
            return;
        }
        List<Long> questionIds = answers.stream().map(ExamAnswerVo::getQuestionId).filter(Objects::nonNull).distinct().toList();
        if (questionIds.isEmpty()) {
            return;
        }
        Map<Long, Question> questionMap = new HashMap<>();
        questionMapper.selectByIds(questionIds).forEach(question -> questionMap.put(question.getId(), question));
        for (ExamAnswerVo answer : answers) {
            Question question = questionMap.get(answer.getQuestionId());
            if (question != null) {
                answer.setStemBrief(stemBrief(question.getStem()));
                answer.setType(question.getType());
            }
        }
    }

    /**
     * 及格情况文案：是 / 否 / 未交卷
     */
    private String passedText(Integer passed) {
        if (passed == null) {
            return "未交卷";
        }
        return passed == 1 ? "是" : "否";
    }

    /**
     * 题干摘要：去 HTML 标签后截前 50 字
     */
    private String stemBrief(String stem) {
        String clean = HtmlUtil.cleanHtmlTag(StrUtil.nullToEmpty(stem)).trim();
        return StrUtil.maxLength(clean, 50);
    }
}

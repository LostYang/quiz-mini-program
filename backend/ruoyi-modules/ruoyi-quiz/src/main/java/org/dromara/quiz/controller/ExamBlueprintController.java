package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HtmlUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.CourseBank;
import org.dromara.quiz.domain.ExamAttempt;
import org.dromara.quiz.domain.ExamBlueprint;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.bo.ExamBlueprintBo;
import org.dromara.quiz.domain.vo.ExamBlueprintVo;
import org.dromara.quiz.domain.vo.QuestionBriefVo;
import org.dromara.quiz.mapper.CourseBankMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.ExamAttemptMapper;
import org.dromara.quiz.mapper.ExamBlueprintMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考试蓝图管理（管理端：蓝图 CRUD、启停、组卷预览）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/examBlueprint")
public class ExamBlueprintController extends BaseController {

    /**
     * 合法题型集合（与 question.type 取值一致）
     */
    private static final Set<String> QUESTION_TYPES = Set.of("JUDGE", "SINGLE", "MULTI", "CASE", "SHORT_ANSWER");

    private final ExamBlueprintMapper examBlueprintMapper;
    private final CourseMapper courseMapper;
    private final CourseBankMapper courseBankMapper;
    private final QuestionMapper questionMapper;
    private final ExamAttemptMapper examAttemptMapper;

    /**
     * 蓝图分页查询
     */
    @SaCheckPermission("quiz:examBlueprint:list")
    @GetMapping("/list")
    public R<PageResult<ExamBlueprintVo>> list(ExamBlueprintBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<ExamBlueprint> lqw = Wrappers.lambdaQuery(ExamBlueprint.class)
            .eq(bo.getCourseId() != null, ExamBlueprint::getCourseId, bo.getCourseId())
            .like(StrUtil.isNotBlank(bo.getName()), ExamBlueprint::getName, bo.getName())
            .eq(StrUtil.isNotBlank(bo.getStatus()), ExamBlueprint::getStatus, bo.getStatus())
            .orderByDesc(ExamBlueprint::getId);
        Page<ExamBlueprintVo> page = examBlueprintMapper.selectVoPage(pageQuery.build(), lqw);
        fillCourseName(page.getRecords());
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 蓝图详情
     */
    @SaCheckPermission("quiz:examBlueprint:query")
    @GetMapping("/{id}")
    public R<ExamBlueprintVo> detail(@PathVariable Long id) {
        ExamBlueprintVo vo = examBlueprintMapper.selectVoById(id);
        if (vo == null) {
            return R.fail("蓝图不存在");
        }
        fillCourseName(List.of(vo));
        return R.ok(vo);
    }

    /**
     * 新增蓝图（version 默认 1、status 默认 ON）
     */
    @SaCheckPermission("quiz:examBlueprint:add")
    @Log(title = "考试蓝图", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Validated @RequestBody ExamBlueprintBo bo) {
        if (courseMapper.selectById(bo.getCourseId()) == null) {
            return R.fail("课程不存在");
        }
        String error = validateRules(bo.getRulesJson(), bo.getTotalScore());
        if (error != null) {
            return R.fail(error);
        }
        ExamBlueprint blueprint = MapstructUtils.convert(bo, ExamBlueprint.class);
        blueprint.setVersion(1);
        blueprint.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ON"));
        examBlueprintMapper.insert(blueprint);
        return R.ok();
    }

    /**
     * 修改蓝图（version = 旧版本 + 1）
     */
    @SaCheckPermission("quiz:examBlueprint:edit")
    @Log(title = "考试蓝图", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Validated @RequestBody ExamBlueprintBo bo) {
        if (bo.getId() == null) {
            return R.fail("蓝图 id 不能为空");
        }
        if (courseMapper.selectById(bo.getCourseId()) == null) {
            return R.fail("课程不存在");
        }
        String error = validateRules(bo.getRulesJson(), bo.getTotalScore());
        if (error != null) {
            return R.fail(error);
        }
        ExamBlueprint old = examBlueprintMapper.selectById(bo.getId());
        if (old == null) {
            return R.fail("蓝图不存在");
        }
        ExamBlueprint blueprint = MapstructUtils.convert(bo, ExamBlueprint.class);
        blueprint.setVersion(old.getVersion() + 1);
        examBlueprintMapper.updateById(blueprint);
        return R.ok();
    }

    /**
     * 启用/停用
     *
     * @param status ON 启用 / OFF 停用
     */
    @SaCheckPermission("quiz:examBlueprint:edit")
    @Log(title = "考试蓝图", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ON".equals(status) && !"OFF".equals(status)) {
            return R.fail("非法状态值");
        }
        examBlueprintMapper.update(Wrappers.lambdaUpdate(ExamBlueprint.class)
            .set(ExamBlueprint::getStatus, status)
            .eq(ExamBlueprint::getId, id));
        return R.ok();
    }

    /**
     * 删除蓝图（已产生考试记录的蓝图禁止删除）
     */
    @SaCheckPermission("quiz:examBlueprint:remove")
    @Log(title = "考试蓝图", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        Long usedCount = examAttemptMapper.selectCount(Wrappers.lambdaQuery(ExamAttempt.class)
            .in(ExamAttempt::getBlueprintId, Arrays.asList(ids)));
        if (usedCount != null && usedCount > 0) {
            return R.fail("蓝图已产生考试记录，无法删除");
        }
        examBlueprintMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }

    /**
     * 组卷预览：按蓝图规则从课程绑定题库的已发布题目中随机抽题
     */
    @SaCheckPermission("quiz:examBlueprint:query")
    @PostMapping("/{id}/preview")
    public R<List<QuestionBriefVo>> preview(@PathVariable Long id) {
        ExamBlueprint blueprint = examBlueprintMapper.selectById(id);
        if (blueprint == null) {
            return R.fail("蓝图不存在");
        }
        JSONArray rules;
        try {
            rules = JSONUtil.parseArray(blueprint.getRulesJson());
        } catch (Exception e) {
            return R.fail("组卷规则必须为 JSON 数组");
        }
        // 该课程绑定的题库集合
        List<Long> bankIds = courseBankMapper.selectList(Wrappers.lambdaQuery(CourseBank.class)
                .eq(CourseBank::getCourseId, blueprint.getCourseId()))
            .stream().map(CourseBank::getBankId).distinct().toList();
        if (bankIds.isEmpty()) {
            return R.fail("该课程未绑定题库，无法组卷");
        }
        // 题库下全部已发布题目（量可控，内存按题型分组）
        Map<String, List<Question>> questionsByType = questionMapper.selectList(Wrappers.lambdaQuery(Question.class)
                .in(Question::getBankId, bankIds)
                .eq(Question::getStatus, "PUBLISHED"))
            .stream().collect(Collectors.groupingBy(Question::getType));
        List<QuestionBriefVo> result = new ArrayList<>();
        for (Object obj : rules) {
            if (!(obj instanceof JSONObject rule)) {
                return R.fail("组卷规则每项必须为 JSON 对象");
            }
            String type = rule.getStr("type");
            int questionCount = rule.getInt("questionCount", 0);
            int scorePerQuestion = rule.getInt("scorePerQuestion", 0);
            List<Question> candidates = questionsByType.getOrDefault(type, List.of());
            if (candidates.size() < questionCount) {
                return R.fail("题型 " + type + " 可用题目 " + candidates.size() + " 道，不足蓝图要求的 " + questionCount + " 道");
            }
            List<Question> pool = new ArrayList<>(candidates);
            Collections.shuffle(pool);
            for (Question question : pool.subList(0, questionCount)) {
                QuestionBriefVo vo = new QuestionBriefVo();
                vo.setQuestionId(question.getId());
                vo.setType(question.getType());
                vo.setStemBrief(stemBrief(question.getStem()));
                vo.setDifficulty(question.getDifficulty());
                vo.setScore(scorePerQuestion);
                result.add(vo);
            }
        }
        return R.ok(result);
    }

    /**
     * 校验组卷规则：题型合法、题量与每题分值大于0、题量x分值合计等于总分
     *
     * @return 校验失败返回错误提示，通过返回 null
     */
    private String validateRules(String rulesJson, Integer totalScore) {
        JSONArray rules;
        try {
            rules = JSONUtil.parseArray(rulesJson);
        } catch (Exception e) {
            return "组卷规则必须为 JSON 数组";
        }
        int sum = 0;
        for (Object obj : rules) {
            if (!(obj instanceof JSONObject rule)) {
                return "组卷规则每项必须为 JSON 对象";
            }
            String type = rule.getStr("type");
            Integer questionCount = rule.getInt("questionCount");
            Integer scorePerQuestion = rule.getInt("scorePerQuestion");
            if (!QUESTION_TYPES.contains(type)) {
                return "组卷规则题型非法：" + type;
            }
            if (questionCount == null || questionCount <= 0 || scorePerQuestion == null || scorePerQuestion <= 0) {
                return "组卷规则题量与每题分值必须大于0";
            }
            sum += questionCount * scorePerQuestion;
        }
        if (sum != totalScore) {
            return "组卷规则分值合计 " + sum + " 与总分 " + totalScore + " 不一致";
        }
        return null;
    }

    /**
     * 填充课程名称（单机构数据量小，批量查询内存组装）
     */
    private void fillCourseName(List<ExamBlueprintVo> records) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> courseIds = records.stream().map(ExamBlueprintVo::getCourseId).filter(Objects::nonNull).distinct().toList();
        if (courseIds.isEmpty()) {
            return;
        }
        Map<Long, String> courseNameMap = new HashMap<>();
        courseMapper.selectByIds(courseIds).forEach(course -> courseNameMap.put(course.getId(), course.getName()));
        records.forEach(record -> record.setCourseName(courseNameMap.get(record.getCourseId())));
    }

    /**
     * 题干摘要：去 HTML 标签后截前 50 字
     */
    private String stemBrief(String stem) {
        String clean = HtmlUtil.cleanHtmlTag(StrUtil.nullToEmpty(stem)).trim();
        return StrUtil.maxLength(clean, 50);
    }
}

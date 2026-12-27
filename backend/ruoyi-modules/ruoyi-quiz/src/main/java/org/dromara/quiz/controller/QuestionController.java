package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.QuestionBank;
import org.dromara.quiz.domain.QuestionVersion;
import org.dromara.quiz.domain.bo.QuestionBo;
import org.dromara.quiz.domain.vo.QuestionVo;
import org.dromara.quiz.mapper.QuestionBankMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.mapper.QuestionVersionMapper;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 题目管理（管理端，含版本留痕与题库冗余计数维护）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/question")
public class QuestionController extends BaseController {

    private final QuestionMapper questionMapper;
    private final QuestionBankMapper questionBankMapper;
    private final QuestionVersionMapper questionVersionMapper;

    /**
     * 题目分页查询（含草稿/下架）
     */
    @SaCheckPermission("quiz:question:list")
    @GetMapping("/list")
    public R<PageResult<QuestionVo>> list(QuestionBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<Question> lqw = Wrappers.lambdaQuery(Question.class)
            .eq(bo.getBankId() != null, Question::getBankId, bo.getBankId())
            .eq(bo.getChapterId() != null, Question::getChapterId, bo.getChapterId())
            .eq(StrUtil.isNotBlank(bo.getType()), Question::getType, bo.getType())
            .eq(StrUtil.isNotBlank(bo.getDifficulty()), Question::getDifficulty, bo.getDifficulty())
            .eq(StrUtil.isNotBlank(bo.getStatus()), Question::getStatus, bo.getStatus())
            .like(StrUtil.isNotBlank(bo.getStem()), Question::getStem, bo.getStem())
            .orderByDesc(Question::getId);
        Page<QuestionVo> page = questionMapper.selectVoPage(pageQuery.build(), lqw);
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 题目详情
     */
    @SaCheckPermission("quiz:question:query")
    @GetMapping("/{id}")
    public R<QuestionVo> detail(@PathVariable Long id) {
        return R.ok(questionMapper.selectVoById(id));
    }

    /**
     * 新增题目（status 默认 DRAFT，version 从 1 起，并维护题库冗余题目数）
     */
    @SaCheckPermission("quiz:question:add")
    @Log(title = "题目管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Validated @RequestBody QuestionBo bo) {
        if (!isLegalType(bo.getType())) {
            return R.fail("非法题型");
        }
        String difficulty = StrUtil.blankToDefault(bo.getDifficulty(), "MEDIUM");
        if (!isLegalDifficulty(difficulty)) {
            return R.fail("非法难度");
        }
        Question question = MapstructUtils.convert(bo, Question.class);
        question.setDifficulty(difficulty);
        question.setStatus(StrUtil.blankToDefault(bo.getStatus(), "DRAFT"));
        question.setVersion(1);
        questionMapper.insert(question);
        // 题库冗余题目数 +1
        questionBankMapper.update(Wrappers.lambdaUpdate(QuestionBank.class)
            .setSql("question_count = question_count + 1")
            .eq(QuestionBank::getId, bo.getBankId()));
        return R.ok();
    }

    /**
     * 修改题目（已发布且内容变更时版本 +1 并写入历史版本留痕；题库变更时同步冗余题目数）
     */
    @SaCheckPermission("quiz:question:edit")
    @Log(title = "题目管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Validated @RequestBody QuestionBo bo) {
        if (bo.getId() == null) {
            return R.fail("题目 id 不能为空");
        }
        if (!isLegalType(bo.getType())) {
            return R.fail("非法题型");
        }
        if (StrUtil.isNotBlank(bo.getDifficulty()) && !isLegalDifficulty(bo.getDifficulty())) {
            return R.fail("非法难度");
        }
        Question old = questionMapper.selectById(bo.getId());
        if (old == null) {
            return R.fail("题目不存在");
        }
        Question question = MapstructUtils.convert(bo, Question.class);
        // 已发布题目内容变更：新版本 = 旧版本 + 1，旧内容快照写入留痕表
        boolean contentChanged = !StrUtil.equals(old.getStem(), question.getStem())
            || !StrUtil.equals(old.getStemImages(), question.getStemImages())
            || !StrUtil.equals(old.getOptionsJson(), question.getOptionsJson())
            || !StrUtil.equals(old.getAnswerJson(), question.getAnswerJson())
            || !StrUtil.equals(old.getAnalysis(), question.getAnalysis())
            || !StrUtil.equals(old.getAnalysisImages(), question.getAnalysisImages());
        if ("PUBLISHED".equals(old.getStatus()) && contentChanged) {
            question.setVersion(old.getVersion() + 1);
            Map<String, String> snapshot = new LinkedHashMap<>();
            snapshot.put("stem", old.getStem());
            snapshot.put("stemImages", old.getStemImages());
            snapshot.put("optionsJson", old.getOptionsJson());
            snapshot.put("answerJson", old.getAnswerJson());
            snapshot.put("analysis", old.getAnalysis());
            snapshot.put("analysisImages", old.getAnalysisImages());
            QuestionVersion questionVersion = new QuestionVersion();
            questionVersion.setQuestionId(old.getId());
            questionVersion.setVersion(old.getVersion());
            questionVersion.setSnapshotJson(JsonUtils.toJsonString(snapshot));
            questionVersion.setOperatorId(LoginHelper.getUserId());
            questionVersionMapper.insert(questionVersion);
        }
        // 题库变更：旧库题目数 -1，新库题目数 +1
        if (ObjectUtil.notEqual(old.getBankId(), question.getBankId())) {
            questionBankMapper.update(Wrappers.lambdaUpdate(QuestionBank.class)
                .setSql("question_count = question_count - 1")
                .eq(QuestionBank::getId, old.getBankId()));
            questionBankMapper.update(Wrappers.lambdaUpdate(QuestionBank.class)
                .setSql("question_count = question_count + 1")
                .eq(QuestionBank::getId, question.getBankId()));
        }
        questionMapper.updateById(question);
        return R.ok();
    }

    /**
     * 变更状态
     *
     * @param status DRAFT 草稿 / PUBLISHED 已发布 / OFF 已下架
     */
    @SaCheckPermission("quiz:question:edit")
    @Log(title = "题目管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"DRAFT".equals(status) && !"PUBLISHED".equals(status) && !"OFF".equals(status)) {
            return R.fail("非法状态值");
        }
        questionMapper.update(Wrappers.lambdaUpdate(Question.class)
            .set(Question::getStatus, status)
            .eq(Question::getId, id));
        return R.ok();
    }

    /**
     * 删除题目（批量，按题库分组扣减冗余题目数）
     */
    @SaCheckPermission("quiz:question:remove")
    @Log(title = "题目管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        List<Long> idList = Arrays.asList(ids);
        List<Question> questions = questionMapper.selectList(Wrappers.lambdaQuery(Question.class)
            .in(Question::getId, idList));
        // 按题库分组扣减 question_count
        Map<Long, Long> bankCountMap = questions.stream()
            .collect(Collectors.groupingBy(Question::getBankId, Collectors.counting()));
        bankCountMap.forEach((bankId, count) -> questionBankMapper.update(Wrappers.lambdaUpdate(QuestionBank.class)
            .setSql("question_count = question_count - " + count)
            .eq(QuestionBank::getId, bankId)));
        questionMapper.deleteByIds(idList);
        return R.ok();
    }

    /**
     * 校验题型是否在白名单内
     */
    private boolean isLegalType(String type) {
        return "JUDGE".equals(type) || "SINGLE".equals(type) || "MULTI".equals(type)
            || "CASE".equals(type) || "SHORT_ANSWER".equals(type);
    }

    /**
     * 校验难度是否在白名单内
     */
    private boolean isLegalDifficulty(String difficulty) {
        return "EASY".equals(difficulty) || "MEDIUM".equals(difficulty) || "HARD".equals(difficulty);
    }
}

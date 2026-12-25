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
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.Chapter;
import org.dromara.quiz.domain.Question;
import org.dromara.quiz.domain.QuestionBank;
import org.dromara.quiz.domain.bo.ChapterBo;
import org.dromara.quiz.domain.bo.QuestionBankBo;
import org.dromara.quiz.domain.vo.ChapterVo;
import org.dromara.quiz.domain.vo.QuestionBankVo;
import org.dromara.quiz.mapper.ChapterMapper;
import org.dromara.quiz.mapper.QuestionBankMapper;
import org.dromara.quiz.mapper.QuestionMapper;
import org.dromara.quiz.mapper.SubjectMapper;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 题库管理（管理端，含章节/知识点树）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/questionBank")
public class QuestionBankController extends BaseController {

    private final QuestionBankMapper questionBankMapper;
    private final ChapterMapper chapterMapper;
    private final QuestionMapper questionMapper;
    private final SubjectMapper subjectMapper;

    /**
     * 题库分页查询（含下架）
     */
    @SaCheckPermission("quiz:questionBank:list")
    @GetMapping("/list")
    public R<PageResult<QuestionBankVo>> list(QuestionBankBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<QuestionBank> lqw = Wrappers.lambdaQuery(QuestionBank.class)
            .eq(bo.getSubjectId() != null, QuestionBank::getSubjectId, bo.getSubjectId())
            .like(StrUtil.isNotBlank(bo.getName()), QuestionBank::getName, bo.getName())
            .eq(StrUtil.isNotBlank(bo.getStatus()), QuestionBank::getStatus, bo.getStatus())
            .orderByDesc(QuestionBank::getId);
        Page<QuestionBankVo> page = questionBankMapper.selectVoPage(pageQuery.build(), lqw);
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 题库详情
     */
    @SaCheckPermission("quiz:questionBank:query")
    @GetMapping("/{id}")
    public R<QuestionBankVo> detail(@PathVariable Long id) {
        return R.ok(questionBankMapper.selectVoById(id));
    }

    /**
     * 新增题库（科目存在性校验）
     */
    @SaCheckPermission("quiz:questionBank:add")
    @Log(title = "题库管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Validated @RequestBody QuestionBankBo bo) {
        if (subjectMapper.selectById(bo.getSubjectId()) == null) {
            return R.fail("科目不存在");
        }
        QuestionBank bank = MapstructUtils.convert(bo, QuestionBank.class);
        bank.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ON"));
        questionBankMapper.insert(bank);
        return R.ok();
    }

    /**
     * 修改题库
     */
    @SaCheckPermission("quiz:questionBank:edit")
    @Log(title = "题库管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Validated @RequestBody QuestionBankBo bo) {
        if (bo.getId() == null) {
            return R.fail("题库 id 不能为空");
        }
        questionBankMapper.updateById(MapstructUtils.convert(bo, QuestionBank.class));
        return R.ok();
    }

    /**
     * 上架/下架
     *
     * @param status ON 上架 / OFF 下架
     */
    @SaCheckPermission("quiz:questionBank:edit")
    @Log(title = "题库管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ON".equals(status) && !"OFF".equals(status)) {
            return R.fail("非法状态值");
        }
        questionBankMapper.update(Wrappers.lambdaUpdate(QuestionBank.class)
            .set(QuestionBank::getStatus, status)
            .eq(QuestionBank::getId, id));
        return R.ok();
    }

    /**
     * 删除题库（批量，题库下存在题目则拒绝）
     */
    @SaCheckPermission("quiz:questionBank:remove")
    @Log(title = "题库管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        if (questionMapper.selectCount(Wrappers.lambdaQuery(Question.class)
            .in(Question::getBankId, Arrays.asList(ids))) > 0) {
            return R.fail("题库下存在题目，无法删除");
        }
        questionBankMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }

    /**
     * 章节树查询（查题库全部章节后内存组装，parent_id 为 0 即根章节）
     */
    @SaCheckPermission("quiz:questionBank:query")
    @GetMapping("/{bankId}/chapters")
    public R<List<ChapterVo>> chapters(@PathVariable Long bankId) {
        List<ChapterVo> chapters = chapterMapper.selectVoList(Wrappers.lambdaQuery(Chapter.class)
            .eq(Chapter::getBankId, bankId)
            .orderByAsc(Chapter::getSort)
            .orderByAsc(Chapter::getId));
        // 按父章节分组，回填子章节列表
        Map<Long, List<ChapterVo>> childrenMap = chapters.stream()
            .collect(Collectors.groupingBy(ChapterVo::getParentId));
        chapters.forEach(chapter -> chapter.setChildren(childrenMap.get(chapter.getId())));
        // 取根章节组成树
        List<ChapterVo> tree = chapters.stream()
            .filter(chapter -> Objects.equals(chapter.getParentId(), 0L))
            .collect(Collectors.toList());
        return R.ok(tree);
    }

    /**
     * 新增章节（parent_id 缺省为根章节）
     */
    @SaCheckPermission("quiz:questionBank:add")
    @Log(title = "章节管理", businessType = BusinessType.INSERT)
    @PostMapping("/chapter")
    public R<Void> addChapter(@Validated @RequestBody ChapterBo bo) {
        Chapter chapter = MapstructUtils.convert(bo, Chapter.class);
        chapter.setParentId(ObjectUtil.defaultIfNull(bo.getParentId(), 0L));
        chapterMapper.insert(chapter);
        return R.ok();
    }

    /**
     * 修改章节
     */
    @SaCheckPermission("quiz:questionBank:edit")
    @Log(title = "章节管理", businessType = BusinessType.UPDATE)
    @PutMapping("/chapter")
    public R<Void> editChapter(@Validated @RequestBody ChapterBo bo) {
        if (bo.getId() == null) {
            return R.fail("章节 id 不能为空");
        }
        chapterMapper.updateById(MapstructUtils.convert(bo, Chapter.class));
        return R.ok();
    }

    /**
     * 删除章节（存在子章节或题目引用则拒绝）
     */
    @SaCheckPermission("quiz:questionBank:remove")
    @Log(title = "章节管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/chapter/{id}")
    public R<Void> removeChapter(@PathVariable Long id) {
        if (chapterMapper.selectCount(Wrappers.lambdaQuery(Chapter.class)
            .eq(Chapter::getParentId, id)) > 0) {
            return R.fail("章节下存在子章节，无法删除");
        }
        if (questionMapper.selectCount(Wrappers.lambdaQuery(Question.class)
            .eq(Question::getChapterId, id)) > 0) {
            return R.fail("章节下存在题目，无法删除");
        }
        chapterMapper.deleteById(id);
        return R.ok();
    }
}

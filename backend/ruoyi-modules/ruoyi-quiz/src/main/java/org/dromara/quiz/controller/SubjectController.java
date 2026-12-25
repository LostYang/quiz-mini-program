package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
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
import org.dromara.quiz.domain.QuestionBank;
import org.dromara.quiz.domain.Subject;
import org.dromara.quiz.domain.bo.SubjectBo;
import org.dromara.quiz.domain.vo.SubjectVo;
import org.dromara.quiz.mapper.QuestionBankMapper;
import org.dromara.quiz.mapper.SubjectMapper;
import org.dromara.quiz.mapper.WorkTypeMapper;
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

/**
 * 科目管理（管理端）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/subject")
public class SubjectController extends BaseController {

    private final SubjectMapper subjectMapper;
    private final WorkTypeMapper workTypeMapper;
    private final QuestionBankMapper questionBankMapper;

    /**
     * 科目分页查询
     */
    @SaCheckPermission("quiz:subject:list")
    @GetMapping("/list")
    public R<PageResult<SubjectVo>> list(SubjectBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<Subject> lqw = Wrappers.lambdaQuery(Subject.class)
            .eq(bo.getWorkTypeId() != null, Subject::getWorkTypeId, bo.getWorkTypeId())
            .like(StrUtil.isNotBlank(bo.getName()), Subject::getName, bo.getName())
            .eq(StrUtil.isNotBlank(bo.getStatus()), Subject::getStatus, bo.getStatus())
            .orderByAsc(Subject::getSort)
            .orderByDesc(Subject::getId);
        Page<SubjectVo> page = subjectMapper.selectVoPage(pageQuery.build(), lqw);
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 科目详情
     */
    @SaCheckPermission("quiz:subject:query")
    @GetMapping("/{id}")
    public R<SubjectVo> detail(@PathVariable Long id) {
        return R.ok(subjectMapper.selectVoById(id));
    }

    /**
     * 新增科目（工种存在性校验）
     */
    @SaCheckPermission("quiz:subject:add")
    @Log(title = "科目管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Validated @RequestBody SubjectBo bo) {
        if (workTypeMapper.selectById(bo.getWorkTypeId()) == null) {
            return R.fail("工种不存在");
        }
        Subject subject = MapstructUtils.convert(bo, Subject.class);
        subject.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ENABLED"));
        subjectMapper.insert(subject);
        return R.ok();
    }

    /**
     * 修改科目
     */
    @SaCheckPermission("quiz:subject:edit")
    @Log(title = "科目管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SubjectBo bo) {
        if (bo.getId() == null) {
            return R.fail("科目 id 不能为空");
        }
        subjectMapper.updateById(MapstructUtils.convert(bo, Subject.class));
        return R.ok();
    }

    /**
     * 启用/停用
     *
     * @param status ENABLED 启用 / DISABLED 停用
     */
    @SaCheckPermission("quiz:subject:edit")
    @Log(title = "科目管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            return R.fail("非法状态值");
        }
        subjectMapper.update(Wrappers.lambdaUpdate(Subject.class)
            .set(Subject::getStatus, status)
            .eq(Subject::getId, id));
        return R.ok();
    }

    /**
     * 删除科目（批量，科目下存在题库则拒绝）
     */
    @SaCheckPermission("quiz:subject:remove")
    @Log(title = "科目管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        if (questionBankMapper.selectCount(Wrappers.lambdaQuery(QuestionBank.class)
            .in(QuestionBank::getSubjectId, Arrays.asList(ids))) > 0) {
            return R.fail("科目下存在题库，无法删除");
        }
        subjectMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }
}

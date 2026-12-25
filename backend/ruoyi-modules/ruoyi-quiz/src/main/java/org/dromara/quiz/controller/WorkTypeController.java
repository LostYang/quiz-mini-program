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
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.Subject;
import org.dromara.quiz.domain.WorkType;
import org.dromara.quiz.domain.bo.WorkTypeBo;
import org.dromara.quiz.domain.vo.WorkTypeVo;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.SubjectMapper;
import org.dromara.quiz.mapper.TrainingProjectMapper;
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
 * 工种管理（管理端）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/workType")
public class WorkTypeController extends BaseController {

    private final WorkTypeMapper workTypeMapper;
    private final TrainingProjectMapper trainingProjectMapper;
    private final SubjectMapper subjectMapper;
    private final CourseMapper courseMapper;

    /**
     * 工种分页查询
     */
    @SaCheckPermission("quiz:workType:list")
    @GetMapping("/list")
    public R<PageResult<WorkTypeVo>> list(WorkTypeBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<WorkType> lqw = Wrappers.lambdaQuery(WorkType.class)
            .eq(bo.getProjectId() != null, WorkType::getProjectId, bo.getProjectId())
            .like(StrUtil.isNotBlank(bo.getName()), WorkType::getName, bo.getName())
            .eq(StrUtil.isNotBlank(bo.getStatus()), WorkType::getStatus, bo.getStatus())
            .orderByAsc(WorkType::getSort)
            .orderByDesc(WorkType::getId);
        Page<WorkTypeVo> page = workTypeMapper.selectVoPage(pageQuery.build(), lqw);
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 工种详情
     */
    @SaCheckPermission("quiz:workType:query")
    @GetMapping("/{id}")
    public R<WorkTypeVo> detail(@PathVariable Long id) {
        return R.ok(workTypeMapper.selectVoById(id));
    }

    /**
     * 新增工种（项目存在性校验，编码唯一）
     */
    @SaCheckPermission("quiz:workType:add")
    @Log(title = "工种管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Validated @RequestBody WorkTypeBo bo) {
        if (trainingProjectMapper.selectById(bo.getProjectId()) == null) {
            return R.fail("培训项目不存在");
        }
        if (workTypeMapper.selectCount(Wrappers.lambdaQuery(WorkType.class)
            .eq(WorkType::getCode, bo.getCode())) > 0) {
            return R.fail("工种编码已存在");
        }
        WorkType workType = MapstructUtils.convert(bo, WorkType.class);
        workType.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ENABLED"));
        workTypeMapper.insert(workType);
        return R.ok();
    }

    /**
     * 修改工种（编码唯一，排除自身）
     */
    @SaCheckPermission("quiz:workType:edit")
    @Log(title = "工种管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Validated @RequestBody WorkTypeBo bo) {
        if (bo.getId() == null) {
            return R.fail("工种 id 不能为空");
        }
        if (workTypeMapper.selectCount(Wrappers.lambdaQuery(WorkType.class)
            .eq(WorkType::getCode, bo.getCode())
            .ne(WorkType::getId, bo.getId())) > 0) {
            return R.fail("工种编码已存在");
        }
        workTypeMapper.updateById(MapstructUtils.convert(bo, WorkType.class));
        return R.ok();
    }

    /**
     * 启用/停用
     *
     * @param status ENABLED 启用 / DISABLED 停用
     */
    @SaCheckPermission("quiz:workType:edit")
    @Log(title = "工种管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            return R.fail("非法状态值");
        }
        workTypeMapper.update(Wrappers.lambdaUpdate(WorkType.class)
            .set(WorkType::getStatus, status)
            .eq(WorkType::getId, id));
        return R.ok();
    }

    /**
     * 删除工种（批量，工种下存在科目或课程则拒绝）
     */
    @SaCheckPermission("quiz:workType:remove")
    @Log(title = "工种管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        if (subjectMapper.selectCount(Wrappers.lambdaQuery(Subject.class)
            .in(Subject::getWorkTypeId, Arrays.asList(ids))) > 0) {
            return R.fail("工种下存在科目，无法删除");
        }
        if (courseMapper.selectCount(Wrappers.lambdaQuery(Course.class)
            .in(Course::getWorkTypeId, Arrays.asList(ids))) > 0) {
            return R.fail("工种下存在课程，无法删除");
        }
        workTypeMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }
}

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
import org.dromara.quiz.domain.TrainingProject;
import org.dromara.quiz.domain.WorkType;
import org.dromara.quiz.domain.bo.TrainingProjectBo;
import org.dromara.quiz.domain.vo.TrainingProjectVo;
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
 * 培训项目管理（管理端）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/trainingProject")
public class TrainingProjectController extends BaseController {

    private final TrainingProjectMapper trainingProjectMapper;
    private final WorkTypeMapper workTypeMapper;

    /**
     * 培训项目分页查询
     */
    @SaCheckPermission("quiz:trainingProject:list")
    @GetMapping("/list")
    public R<PageResult<TrainingProjectVo>> list(TrainingProjectBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<TrainingProject> lqw = Wrappers.lambdaQuery(TrainingProject.class)
            .like(StrUtil.isNotBlank(bo.getName()), TrainingProject::getName, bo.getName())
            .eq(StrUtil.isNotBlank(bo.getStatus()), TrainingProject::getStatus, bo.getStatus())
            .orderByAsc(TrainingProject::getSort)
            .orderByDesc(TrainingProject::getId);
        Page<TrainingProjectVo> page = trainingProjectMapper.selectVoPage(pageQuery.build(), lqw);
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 培训项目详情
     */
    @SaCheckPermission("quiz:trainingProject:query")
    @GetMapping("/{id}")
    public R<TrainingProjectVo> detail(@PathVariable Long id) {
        return R.ok(trainingProjectMapper.selectVoById(id));
    }

    /**
     * 新增培训项目（编码唯一）
     */
    @SaCheckPermission("quiz:trainingProject:add")
    @Log(title = "培训项目管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Validated @RequestBody TrainingProjectBo bo) {
        if (trainingProjectMapper.selectCount(Wrappers.lambdaQuery(TrainingProject.class)
            .eq(TrainingProject::getCode, bo.getCode())) > 0) {
            return R.fail("项目编码已存在");
        }
        TrainingProject project = MapstructUtils.convert(bo, TrainingProject.class);
        project.setStatus(StrUtil.blankToDefault(bo.getStatus(), "ENABLED"));
        trainingProjectMapper.insert(project);
        return R.ok();
    }

    /**
     * 修改培训项目（编码唯一，排除自身）
     */
    @SaCheckPermission("quiz:trainingProject:edit")
    @Log(title = "培训项目管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Validated @RequestBody TrainingProjectBo bo) {
        if (bo.getId() == null) {
            return R.fail("项目 id 不能为空");
        }
        if (trainingProjectMapper.selectCount(Wrappers.lambdaQuery(TrainingProject.class)
            .eq(TrainingProject::getCode, bo.getCode())
            .ne(TrainingProject::getId, bo.getId())) > 0) {
            return R.fail("项目编码已存在");
        }
        trainingProjectMapper.updateById(MapstructUtils.convert(bo, TrainingProject.class));
        return R.ok();
    }

    /**
     * 启用/停用
     *
     * @param status ENABLED 启用 / DISABLED 停用
     */
    @SaCheckPermission("quiz:trainingProject:edit")
    @Log(title = "培训项目管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            return R.fail("非法状态值");
        }
        trainingProjectMapper.update(Wrappers.lambdaUpdate(TrainingProject.class)
            .set(TrainingProject::getStatus, status)
            .eq(TrainingProject::getId, id));
        return R.ok();
    }

    /**
     * 删除培训项目（批量，项目下存在工种则拒绝）
     */
    @SaCheckPermission("quiz:trainingProject:remove")
    @Log(title = "培训项目管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/remove/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        if (workTypeMapper.selectCount(Wrappers.lambdaQuery(WorkType.class)
            .in(WorkType::getProjectId, Arrays.asList(ids))) > 0) {
            return R.fail("项目下存在工种，无法删除");
        }
        trainingProjectMapper.deleteByIds(Arrays.asList(ids));
        return R.ok();
    }
}

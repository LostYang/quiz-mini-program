package org.dromara.quiz.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.bo.CourseBo;
import org.dromara.quiz.domain.vo.CourseVo;
import org.dromara.quiz.mapper.CourseMapper;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 课程管理（管理端）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/course")
public class CourseController extends BaseController {

    private final CourseMapper courseMapper;

    /**
     * 课程分页查询（含下架）
     */
    @SaCheckPermission("quiz:course:list")
    @GetMapping("/list")
    public R<PageResult<CourseVo>> list(CourseBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<Course> lqw = Wrappers.lambdaQuery(Course.class)
            .eq(bo.getWorkTypeId() != null, Course::getWorkTypeId, bo.getWorkTypeId())
            .like(StrUtil.isNotBlank(bo.getName()), Course::getName, bo.getName())
            .eq(StrUtil.isNotBlank(bo.getChargeType()), Course::getChargeType, bo.getChargeType())
            .eq(StrUtil.isNotBlank(bo.getStatus()), Course::getStatus, bo.getStatus())
            .orderByAsc(Course::getSort)
            .orderByDesc(Course::getId);
        Page<CourseVo> page = courseMapper.selectVoPage(pageQuery.build(), lqw);
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 课程详情
     */
    @SaCheckPermission("quiz:course:query")
    @GetMapping("/{id}")
    public R<CourseVo> detail(@PathVariable Long id) {
        return R.ok(courseMapper.selectVoById(id));
    }

    /**
     * 新增课程
     */
    @SaCheckPermission("quiz:course:add")
    @Log(title = "课程管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Validated @RequestBody CourseBo bo) {
        Course course = MapstructUtils.convert(bo, Course.class);
        course.setStatus(StrUtil.blankToDefault(bo.getStatus(), "OFF"));
        course.setLearnMode(StrUtil.blankToDefault(bo.getLearnMode(), "FREE"));
        courseMapper.insert(course);
        return R.ok();
    }

    /**
     * 修改课程
     */
    @SaCheckPermission("quiz:course:edit")
    @Log(title = "课程管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Validated @RequestBody CourseBo bo) {
        if (bo.getId() == null) {
            return R.fail("课程 id 不能为空");
        }
        courseMapper.updateById(MapstructUtils.convert(bo, Course.class));
        return R.ok();
    }

    /**
     * 上架/下架
     *
     * @param status ON 上架 / OFF 下架
     */
    @SaCheckPermission("quiz:course:edit")
    @Log(title = "课程管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable String status) {
        if (!"ON".equals(status) && !"OFF".equals(status)) {
            return R.fail("非法状态值");
        }
        courseMapper.update(Wrappers.lambdaUpdate(Course.class)
            .set(Course::getStatus, status)
            .eq(Course::getId, id));
        return R.ok();
    }
}

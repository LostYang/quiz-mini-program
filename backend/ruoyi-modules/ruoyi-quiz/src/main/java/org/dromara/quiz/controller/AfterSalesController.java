package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.quiz.domain.AfterSalesTicket;
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.bo.AfterSalesProcessBo;
import org.dromara.quiz.domain.vo.AfterSalesTicketVo;
import org.dromara.quiz.mapper.AfterSalesTicketMapper;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 售后工单处理（管理端：查询/处理，仅技术修复/补发授权/内容更正，无退款）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/afterSales")
public class AfterSalesController extends BaseController {

    private final AfterSalesTicketMapper ticketMapper;
    private final AppUserMapper appUserMapper;
    private final CourseMapper courseMapper;

    /**
     * 工单分页查询（填充学员昵称/课程名称）
     */
    @SaCheckPermission("quiz:afterSales:list")
    @GetMapping("/list")
    public R<PageResult<AfterSalesTicketVo>> list(AfterSalesTicketVo vo, PageQuery pageQuery) {
        LambdaQueryWrapper<AfterSalesTicket> lqw = buildQuery(vo)
            .orderByDesc(AfterSalesTicket::getCreatedAt);
        Page<AfterSalesTicketVo> page = ticketMapper.selectVoPage(pageQuery.build(), lqw);
        fillTicket(page.getRecords());
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 工单详情（填充学员昵称/课程名称）
     */
    @SaCheckPermission("quiz:afterSales:query")
    @GetMapping("/{id}")
    public R<AfterSalesTicketVo> detail(@PathVariable Long id) {
        AfterSalesTicketVo vo = ticketMapper.selectVoById(id);
        if (vo == null) {
            return R.fail("工单不存在");
        }
        fillTicket(List.of(vo));
        return R.ok(vo);
    }

    /**
     * 处理工单（OPEN 可转 PROCESSING/RESOLVED/CLOSED；PROCESSING 仅可转 RESOLVED/CLOSED）
     */
    @SaCheckPermission("quiz:afterSales:process")
    @Log(title = "售后工单处理", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/process")
    public R<Void> process(@PathVariable Long id, @Validated @RequestBody AfterSalesProcessBo bo) {
        AfterSalesTicket ticket = ticketMapper.selectById(id);
        if (ticket == null) {
            return R.fail("工单不存在");
        }
        String current = ticket.getStatus();
        if ("RESOLVED".equals(current) || "CLOSED".equals(current)) {
            return R.fail("工单已完结，无法再次处理");
        }
        String action = bo.getAction();
        if ("PROCESSING".equals(current) && "PROCESSING".equals(action)) {
            return R.fail("处理中工单仅可解决或关闭");
        }
        ticketMapper.update(null, Wrappers.lambdaUpdate(AfterSalesTicket.class)
            .set(AfterSalesTicket::getStatus, action)
            .set(AfterSalesTicket::getReply, bo.getReply())
            .set(AfterSalesTicket::getOperatorId, LoginHelper.getUserId())
            .eq(AfterSalesTicket::getId, id));
        return R.ok();
    }

    /**
     * 列表查询条件（ticketNo 精确、userId/type/status 精确）
     */
    private LambdaQueryWrapper<AfterSalesTicket> buildQuery(AfterSalesTicketVo vo) {
        return Wrappers.lambdaQuery(AfterSalesTicket.class)
            .eq(StrUtil.isNotBlank(vo.getTicketNo()), AfterSalesTicket::getTicketNo, vo.getTicketNo())
            .eq(vo.getUserId() != null, AfterSalesTicket::getUserId, vo.getUserId())
            .eq(StrUtil.isNotBlank(vo.getType()), AfterSalesTicket::getType, vo.getType())
            .eq(StrUtil.isNotBlank(vo.getStatus()), AfterSalesTicket::getStatus, vo.getStatus());
    }

    /**
     * 填充学员昵称与课程名称（单机构数据量小，批量查询内存组装；昵称可空）
     */
    private void fillTicket(List<AfterSalesTicketVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, String> nicknameMap = new HashMap<>();
        List<Long> userIds = records.stream().map(AfterSalesTicketVo::getUserId).distinct().toList();
        appUserMapper.selectByIds(userIds).forEach(u -> nicknameMap.put(u.getId(), u.getNickname()));

        Map<Long, String> courseNameMap = new HashMap<>();
        List<Long> courseIds = records.stream()
            .map(AfterSalesTicketVo::getCourseId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (!courseIds.isEmpty()) {
            courseMapper.selectByIds(courseIds).forEach(c -> courseNameMap.put(c.getId(), c.getName()));
        }

        records.forEach(r -> {
            r.setNickname(nicknameMap.get(r.getUserId()));
            r.setCourseName(courseNameMap.get(r.getCourseId()));
        });
    }
}

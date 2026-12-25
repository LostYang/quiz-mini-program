package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.StrUtil;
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
import org.dromara.quiz.domain.AppUser;
import org.dromara.quiz.domain.Order;
import org.dromara.quiz.domain.PaymentRecord;
import org.dromara.quiz.domain.bo.OrderOfflineBo;
import org.dromara.quiz.domain.vo.OrderDetailVo;
import org.dromara.quiz.domain.vo.OrderExportVo;
import org.dromara.quiz.domain.vo.OrderVo;
import org.dromara.quiz.domain.vo.PaymentRecordVo;
import org.dromara.quiz.enums.EnrollmentSource;
import org.dromara.quiz.enums.OrderChannel;
import org.dromara.quiz.enums.OrderStatus;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.OrderMapper;
import org.dromara.quiz.mapper.PaymentRecordMapper;
import org.dromara.quiz.service.IEnrollmentService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单管理（管理端：只读查询/导出 + 线下收款登记；禁止修改金额）
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/order")
public class OrderController extends BaseController {

    private final OrderMapper orderMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final AppUserMapper appUserMapper;
    private final IEnrollmentService enrollmentService;

    /**
     * 订单分页查询（填充学员昵称）
     */
    @SaCheckPermission("quiz:order:list")
    @GetMapping("/list")
    public R<PageResult<OrderVo>> list(OrderVo vo, PageQuery pageQuery) {
        LambdaQueryWrapper<Order> lqw = buildQuery(vo).orderByDesc(Order::getId);
        Page<OrderVo> page = orderMapper.selectVoPage(pageQuery.build(), lqw);
        fillNickname(page.getRecords());
        return R.ok(PageResult.build(page.getRecords(), page.getTotal()));
    }

    /**
     * 订单详情（订单 + 支付记录）
     */
    @SaCheckPermission("quiz:order:query")
    @GetMapping("/{id}")
    public R<OrderDetailVo> detail(@PathVariable Long id) {
        OrderVo order = orderMapper.selectVoById(id);
        if (order == null) {
            return R.fail("订单不存在");
        }
        AppUser user = appUserMapper.selectById(order.getUserId());
        if (user != null) {
            order.setUserNickname(user.getNickname());
        }
        List<PaymentRecordVo> payments = paymentRecordMapper.selectVoList(
            Wrappers.lambdaQuery(PaymentRecord.class)
                .eq(PaymentRecord::getOrderId, id)
                .orderByDesc(PaymentRecord::getId));
        OrderDetailVo detail = new OrderDetailVo();
        detail.setOrder(order);
        detail.setPayments(payments);
        return R.ok(detail);
    }

    /**
     * 导出订单数据（同列表条件，不分页）
     */
    @SaCheckPermission("quiz:order:export")
    @Log(title = "订单管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(OrderVo vo, HttpServletResponse response) {
        List<Order> orders = orderMapper.selectList(buildQuery(vo).orderByDesc(Order::getId));
        // 填充学员昵称（app_user 昵称可空，Map 取值允许 null）
        Map<Long, String> nicknameMap = new HashMap<>();
        if (!orders.isEmpty()) {
            List<Long> userIds = orders.stream().map(Order::getUserId).distinct().toList();
            appUserMapper.selectByIds(userIds).forEach(u -> nicknameMap.put(u.getId(), u.getNickname()));
        }
        List<OrderExportVo> list = orders.stream().map(o -> {
            OrderExportVo export = new OrderExportVo();
            export.setOrderNo(o.getOrderNo());
            export.setNickname(nicknameMap.get(o.getUserId()));
            export.setCourseName(o.getCourseName());
            export.setAmount(o.getAmount());
            export.setStatus(o.getStatus());
            export.setChannel(o.getChannel());
            export.setRemark(o.getRemark());
            export.setPaidAt(o.getPaidAt());
            export.setCreatedAt(o.getCreatedAt());
            return export;
        }).toList();
        ExcelBuilder.of(list, OrderExportVo.class).sheetName("订单数据").toResponse(response);
    }

    /**
     * 线下收款登记（仅 OFFLINE 渠道且未支付订单；置 PAID 并开通课程授权）
     */
    @SaCheckPermission("quiz:order:confirm")
    @Log(title = "订单线下收款登记", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/offline")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> offline(@PathVariable Long id, @Validated @RequestBody OrderOfflineBo bo) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            return R.fail("订单不存在");
        }
        if (!OrderChannel.OFFLINE.getCode().equals(order.getChannel())) {
            return R.fail("仅线下渠道订单可登记收款");
        }
        if (OrderStatus.PAID.getCode().equals(order.getStatus())) {
            return R.fail("订单已支付，勿重复登记");
        }
        if (!OrderStatus.CREATED.getCode().equals(order.getStatus())
            && !OrderStatus.PENDING.getCode().equals(order.getStatus())) {
            return R.fail("当前订单状态不可登记收款");
        }
        orderMapper.update(null, Wrappers.lambdaUpdate(Order.class)
            .set(Order::getStatus, OrderStatus.PAID.getCode())
            .set(Order::getPaidAt, LocalDateTime.now())
            .set(Order::getRemark, bo.getRemark())
            .eq(Order::getId, id));
        // 开通课程授权（来源 OFFLINE，绑订单 id）
        enrollmentService.grant(order.getUserId(), order.getCourseId(),
            EnrollmentSource.OFFLINE.getCode(), id, null);
        return R.ok();
    }

    /**
     * 列表查询条件（orderNo 精确、userId/courseId/status/channel 精确）
     */
    private LambdaQueryWrapper<Order> buildQuery(OrderVo vo) {
        return Wrappers.lambdaQuery(Order.class)
            .eq(StrUtil.isNotBlank(vo.getOrderNo()), Order::getOrderNo, vo.getOrderNo())
            .eq(vo.getUserId() != null, Order::getUserId, vo.getUserId())
            .eq(vo.getCourseId() != null, Order::getCourseId, vo.getCourseId())
            .eq(StrUtil.isNotBlank(vo.getStatus()), Order::getStatus, vo.getStatus())
            .eq(StrUtil.isNotBlank(vo.getChannel()), Order::getChannel, vo.getChannel());
    }

    /**
     * 批量填充学员昵称（app_user 昵称可空，Map 取值允许 null）
     */
    private void fillNickname(List<OrderVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> userIds = records.stream().map(OrderVo::getUserId).distinct().toList();
        Map<Long, String> nicknameMap = new HashMap<>();
        appUserMapper.selectByIds(userIds).forEach(u -> nicknameMap.put(u.getId(), u.getNickname()));
        records.forEach(r -> r.setUserNickname(nicknameMap.get(r.getUserId())));
    }
}

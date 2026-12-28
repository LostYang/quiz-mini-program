package org.dromara.quiz.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.ObjectUtil;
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
import org.dromara.quiz.domain.vo.ReconciliationDailyVo;
import org.dromara.quiz.domain.vo.ReconciliationDetailVo;
import org.dromara.quiz.domain.vo.ReconciliationExportVo;
import org.dromara.quiz.enums.OrderChannel;
import org.dromara.quiz.enums.OrderStatus;
import org.dromara.quiz.mapper.AppUserMapper;
import org.dromara.quiz.mapper.OrderMapper;
import org.dromara.quiz.mapper.PaymentRecordMapper;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 电子对账单（管理端：财务按日核对虚拟支付账单，需求 §8.12 / FR-AO06 / FR-AO07）
 * <p>
 * 口径统一为「已支付」订单按支付时间归日；WXPAY 渠道附带微信交易号，
 * 供财务与微信商户平台账单逐笔核对；兑换码/免费/手动渠道为 0 元开通，仅计单数；
 * 无退款流程，渠道侧退款仅由支付流水状态 REFUNDED 账务登记体现。
 *
 * @author quiz
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quiz/reconciliation")
public class ReconciliationController extends BaseController {

    /**
     * 汇总/导出最大日期跨度（天），防止一次性拉取过大区间
     */
    private static final int MAX_RANGE_DAYS = 92;
    private static final int DEFAULT_RANGE_DAYS = 30;

    private final OrderMapper orderMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final AppUserMapper appUserMapper;

    /**
     * 按日汇总（默认近 30 天，逐日连续输出；含无订单日期）
     */
    @SaCheckPermission("quiz:reconciliation:list")
    @GetMapping("/summary")
    public R<List<ReconciliationDailyVo>> summary(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate beginDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        LocalDate[] range = normalizeRange(beginDate, endDate);
        if (range == null) {
            return R.fail("日期范围不合法（跨度最大 " + MAX_RANGE_DAYS + " 天）");
        }
        List<Order> orders = paidOrdersBetween(range[0].atStartOfDay(), range[1].plusDays(1).atStartOfDay());
        Map<LocalDate, List<Order>> byDay = orders.stream()
            .filter(o -> o.getPaidAt() != null)
            .collect(Collectors.groupingBy(o -> o.getPaidAt().toLocalDate()));
        List<ReconciliationDailyVo> list = new ArrayList<>();
        for (LocalDate day = range[0]; !day.isAfter(range[1]); day = day.plusDays(1)) {
            List<Order> dayOrders = byDay.getOrDefault(day, List.of());
            ReconciliationDailyVo vo = new ReconciliationDailyVo();
            vo.setDate(day.toString());
            vo.setWxpayCount(dayOrders.stream().filter(o -> isChannel(o, OrderChannel.WXPAY)).count());
            vo.setWxpayAmount(sumAmount(dayOrders, OrderChannel.WXPAY));
            vo.setOfflineCount(dayOrders.stream().filter(o -> isChannel(o, OrderChannel.OFFLINE)).count());
            vo.setOfflineAmount(sumAmount(dayOrders, OrderChannel.OFFLINE));
            vo.setRedeemCount(dayOrders.stream().filter(o -> isChannel(o, OrderChannel.REDEEM)).count());
            vo.setFreeCount(dayOrders.stream().filter(o -> isChannel(o, OrderChannel.FREE)).count());
            vo.setManualCount(dayOrders.stream().filter(o -> isChannel(o, OrderChannel.MANUAL)).count());
            vo.setTotalCount((long) dayOrders.size());
            vo.setTotalAmount(dayOrders.stream().mapToLong(o -> ObjectUtil.defaultIfNull(o.getAmount(), 0L)).sum());
            list.add(vo);
        }
        return R.ok(list);
    }

    /**
     * 某日对账明细分页（已支付订单 + 微信交易号，逐笔核对用）
     */
    @SaCheckPermission("quiz:reconciliation:query")
    @GetMapping("/day/{date}")
    public R<PageResult<ReconciliationDetailVo>> day(
        @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        PageQuery pageQuery) {
        if (date.isAfter(LocalDate.now())) {
            return R.fail("查询日期不能晚于今天");
        }
        Page<Order> page = orderMapper.selectPage(pageQuery.build(), paidBetween(
            date.atStartOfDay(), date.plusDays(1).atStartOfDay()).orderByDesc(Order::getPaidAt));
        List<ReconciliationDetailVo> rows = toDetailList(page.getRecords());
        return R.ok(PageResult.build(rows, page.getTotal()));
    }

    /**
     * 导出对账单 Excel（日期范围内已支付订单明细，含微信交易号）
     */
    @SaCheckPermission("quiz:reconciliation:export")
    @Log(title = "对账单导出", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate beginDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        HttpServletResponse response) {
        LocalDate[] range = normalizeRange(beginDate, endDate);
        if (range == null) {
            return;
        }
        List<Order> orders = paidOrdersBetween(range[0].atStartOfDay(), range[1].plusDays(1).atStartOfDay());
        Map<Long, String> nicknameMap = nicknameMap(orders);
        Map<Long, String> transactionMap = transactionMap(orders);
        List<ReconciliationExportVo> list = orders.stream().map(o -> {
            ReconciliationExportVo export = new ReconciliationExportVo();
            export.setPaidDate(o.getPaidAt() == null ? null : o.getPaidAt().toLocalDate().toString());
            export.setOrderNo(o.getOrderNo());
            export.setTransactionId(transactionMap.get(o.getId()));
            export.setNickname(nicknameMap.get(o.getUserId()));
            export.setCourseName(o.getCourseName());
            export.setAmount(o.getAmount());
            export.setChannel(channelDesc(o));
            export.setRemark(o.getRemark());
            export.setPaidAt(o.getPaidAt());
            export.setCreatedAt(o.getCreatedAt());
            return export;
        }).toList();
        ExcelBuilder.of(list, ReconciliationExportVo.class).sheetName("对账单明细").toResponse(response);
    }

    /**
     * 日期范围归一化：默认近 30 天、上限 92 天、不可晚于今天；
     * 不合法（开始晚于结束/超限）返回 null 由调用方提示
     */
    private LocalDate[] normalizeRange(LocalDate beginDate, LocalDate endDate) {
        LocalDate today = LocalDate.now();
        if (endDate == null || endDate.isAfter(today)) {
            endDate = today;
        }
        if (beginDate == null) {
            beginDate = endDate.minusDays(DEFAULT_RANGE_DAYS - 1L);
        }
        if (beginDate.isAfter(endDate)) {
            return null;
        }
        if (beginDate.plusDays(MAX_RANGE_DAYS - 1L).isBefore(endDate)) {
            return null;
        }
        return new LocalDate[]{beginDate, endDate};
    }

    /**
     * 已支付订单查询条件（对账口径）
     */
    private LambdaQueryWrapper<Order> paidBetween(LocalDateTime start, LocalDateTime end) {
        return Wrappers.lambdaQuery(Order.class)
            .select(Order::getId, Order::getOrderNo, Order::getUserId, Order::getCourseName,
                Order::getAmount, Order::getChannel, Order::getRemark, Order::getPaidAt, Order::getCreatedAt)
            .eq(Order::getStatus, OrderStatus.PAID.getCode())
            .between(Order::getPaidAt, start, end);
    }

    private List<Order> paidOrdersBetween(LocalDateTime start, LocalDateTime end) {
        return orderMapper.selectList(paidBetween(start, end).orderByAsc(Order::getPaidAt));
    }

    private boolean isChannel(Order order, OrderChannel channel) {
        return channel.getCode().equals(order.getChannel());
    }

    private Long sumAmount(List<Order> orders, OrderChannel channel) {
        return orders.stream()
            .filter(o -> isChannel(o, channel))
            .mapToLong(o -> ObjectUtil.defaultIfNull(o.getAmount(), 0L))
            .sum();
    }

    /**
     * 渠道中文（导出与展示统一文案；未知渠道原样返回便于排障）
     */
    private String channelDesc(Order order) {
        for (OrderChannel channel : OrderChannel.values()) {
            if (channel.getCode().equals(order.getChannel())) {
                return channel.getDesc();
            }
        }
        return order.getChannel();
    }

    /**
     * 学员昵称映射（app_user 昵称可空，Map 取值允许 null）
     */
    private Map<Long, String> nicknameMap(List<Order> orders) {
        Map<Long, String> map = new HashMap<>();
        if (orders == null || orders.isEmpty()) {
            return map;
        }
        List<Long> userIds = orders.stream().map(Order::getUserId).distinct().toList();
        appUserMapper.selectByIds(userIds).forEach(u -> map.put(u.getId(), u.getNickname()));
        return map;
    }

    /**
     * 订单 → 微信交易号映射（同订单多条流水取最新一条，用于逐笔对账）
     */
    private Map<Long, String> transactionMap(List<Order> orders) {
        Map<Long, String> map = new HashMap<>();
        if (orders == null || orders.isEmpty()) {
            return map;
        }
        List<Long> orderIds = orders.stream().map(Order::getId).toList();
        paymentRecordMapper.selectList(Wrappers.lambdaQuery(PaymentRecord.class)
                .in(PaymentRecord::getOrderId, orderIds)
                .orderByDesc(PaymentRecord::getId))
            .forEach(p -> map.put(p.getOrderId(), p.getTransactionId()));
        return map;
    }

    /**
     * 订单列表 → 对账明细 VO（补昵称与微信交易号）
     */
    private List<ReconciliationDetailVo> toDetailList(List<Order> orders) {
        if (orders == null || orders.isEmpty()) {
            return List.of();
        }
        Map<Long, String> nicknameMap = nicknameMap(orders);
        Map<Long, String> transactionMap = transactionMap(orders);
        return orders.stream()
            .sorted(Comparator.comparing(Order::getPaidAt,
                Comparator.nullsLast(Comparator.naturalOrder())))
            .map(o -> {
                ReconciliationDetailVo vo = new ReconciliationDetailVo();
                vo.setId(o.getId());
                vo.setOrderNo(o.getOrderNo());
                vo.setTransactionId(transactionMap.get(o.getId()));
                vo.setUserId(o.getUserId());
                vo.setUserNickname(nicknameMap.get(o.getUserId()));
                vo.setCourseName(o.getCourseName());
                vo.setAmount(o.getAmount());
                vo.setChannel(o.getChannel());
                vo.setRemark(o.getRemark());
                vo.setPaidAt(o.getPaidAt());
                vo.setCreatedAt(o.getCreatedAt());
                return vo;
            }).toList();
    }
}

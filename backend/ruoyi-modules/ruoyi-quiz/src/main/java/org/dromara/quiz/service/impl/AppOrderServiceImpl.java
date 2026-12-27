package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.config.PayProperties;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.Order;
import org.dromara.quiz.domain.PaymentRecord;
import org.dromara.quiz.domain.bo.OrderCreateBo;
import org.dromara.quiz.domain.vo.AppOrderDetailVo;
import org.dromara.quiz.domain.vo.AppOrderVo;
import org.dromara.quiz.domain.vo.PaymentRecordVo;
import org.dromara.quiz.enums.EnrollmentSource;
import org.dromara.quiz.enums.OrderChannel;
import org.dromara.quiz.enums.OrderStatus;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.OrderMapper;
import org.dromara.quiz.mapper.PaymentRecordMapper;
import org.dromara.quiz.service.IAppOrderService;
import org.dromara.quiz.service.IEnrollmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 小程序端订单与支付Service实现（FR-I04~I10）
 * <p>
 * 幂等与并发设计（§9.1/§9.10）：
 * 1. 下单：同课程存在 PENDING 订单时复用返回（"继续支付"），不堆积重复订单；
 * 2. 支付：条件 UPDATE（where status=PENDING）原子置 PAID，并发双支付互斥；
 * 3. 已 PAID 订单重复支付幂等返回，不重复写支付记录、不重复授权；
 * 4. 支付置 PAID 与授权发放（source=PURCHASE）在同一事务，失败整体回滚（FR-I08）；
 * 5. 超时关单：下单/查询时惰性关闭超过 quiz.pay.pending-timeout-minutes 的 PENDING 订单；
 * 6. 无退款状态与退款入口（§8.6）。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppOrderServiceImpl implements IAppOrderService {

    private static final DateTimeFormatter ORDER_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderMapper orderMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final CourseMapper courseMapper;
    private final IEnrollmentService enrollmentService;
    private final PayProperties payProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppOrderVo create(Long userId, OrderCreateBo bo) {
        Long courseId = bo.getCourseId();
        Course course = courseMapper.selectById(courseId);
        if (course == null || !"ON".equals(course.getStatus())) {
            throw new ServiceException("课程不存在或已下架");
        }
        if (!"PAID".equals(course.getChargeType())) {
            throw new ServiceException("免费课程无需购买，进入课程详情即可免费开通");
        }
        if (course.getPrice() == null || course.getPrice() <= 0) {
            throw new ServiceException("课程价格配置异常，请联系客服");
        }
        if (enrollmentService.isActive(userId, courseId)) {
            throw new ServiceException("已拥有该课程，无需重复购买");
        }

        // 超时未支付的旧单先关闭，避免复用过期订单
        closeStalePending(userId, courseId);
        // 同课程存在待支付订单 → 复用返回（继续支付，§9.1）
        Order pending = orderMapper.selectOne(Wrappers.lambdaQuery(Order.class)
            .eq(Order::getUserId, userId)
            .eq(Order::getCourseId, courseId)
            .eq(Order::getStatus, OrderStatus.PENDING.getCode())
            .orderByDesc(Order::getId)
            .last("limit 1"));
        if (pending != null) {
            return toAppVo(pending, true);
        }

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setCourseId(course.getId());
        order.setCourseName(course.getName());
        order.setAmount(course.getPrice());
        order.setStatus(OrderStatus.PENDING.getCode());
        order.setChannel(OrderChannel.WXPAY.getCode());
        orderMapper.insert(order);
        log.info("学员下单：user={}, course={}, order={}, amount={}分", userId, courseId, order.getId(), order.getAmount());
        return toAppVo(order, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppOrderVo payMock(Long userId, Long orderId) {
        if (!payProperties.isMockEnabled()) {
            throw new ServiceException("当前环境未开启联调支付，请在小程序内完成支付");
        }
        Order order = orderMapper.selectById(orderId);
        checkOwner(order, userId);
        // 幂等：已支付订单直接返回（重复回调/重复点击不重复授权）
        if (OrderStatus.PAID.getCode().equals(order.getStatus())) {
            return toAppVo(order, false);
        }
        if (!OrderStatus.PENDING.getCode().equals(order.getStatus())) {
            throw new ServiceException("订单已关闭或已失效，请重新下单");
        }

        // 原子置 PAID（并发双支付互斥的唯一关口）
        String transactionId = "MOCK" + LocalDateTime.now().format(ORDER_NO_DATE)
            + String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
        markPaid(order, transactionId,
            "{\"mock\":true,\"mode\":\"dev\",\"orderNo\":\"" + order.getOrderNo() + "\"}");
        return toAppVo(orderMapper.selectById(order.getId()), false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markPaid(Order order, String transactionId, String rawJson) {
        // 原子置 PAID（并发双支付互斥的唯一关口，发货推送/查单/mock 三路共用）
        LocalDateTime now = LocalDateTime.now();
        int rows = orderMapper.update(null, Wrappers.lambdaUpdate(Order.class)
            .set(Order::getStatus, OrderStatus.PAID.getCode())
            .set(Order::getPaidAt, now)
            .eq(Order::getId, order.getId())
            .eq(Order::getStatus, OrderStatus.PENDING.getCode()));
        if (rows != 1) {
            // 条件更新未生效：订单已被并发路径置 PAID（或已关闭），幂等返回不重复授权
            log.info("订单 {} 条件置 PAID 未生效（当前 status={}），跳过支付记录与授权",
                order.getId(), order.getStatus());
            return;
        }

        // 支付记录（真实路径 transactionId 为微信 TransactionId，uk_pr_transaction 唯一键兜底重放）
        PaymentRecord record = new PaymentRecord();
        record.setOrderId(order.getId());
        record.setTransactionId(transactionId);
        record.setAmount(order.getAmount());
        record.setChannel(OrderChannel.WXPAY.getCode());
        record.setStatus("SUCCESS");
        record.setRawJson(rawJson);
        paymentRecordMapper.insert(record);

        // 同一事务发放授权（source=PURCHASE，start_at=now，end_at=NULL 长期有效），失败整体回滚（FR-I08）
        enrollmentService.grant(order.getUserId(), order.getCourseId(),
            EnrollmentSource.PURCHASE.getCode(), order.getId(), null);

        log.info("支付成功确认：user={}, order={}, transaction={}, amount={}分",
            order.getUserId(), order.getId(), transactionId, order.getAmount());
    }

    @Override
    public PageResult<AppOrderVo> myOrders(Long userId, PageQuery pageQuery) {
        // 惰性关单：关闭本人超时未支付订单（替代定时任务的轻量实现，§9.1）
        closeStalePending(userId, null);
        LambdaQueryWrapper<Order> lqw = Wrappers.lambdaQuery(Order.class)
            .eq(Order::getUserId, userId)
            .orderByDesc(Order::getId);
        // OrderMapper 泛型 VO 为管理端 OrderVo，此处按实体分页后手动转换为学员端视图
        Page<Order> page = orderMapper.selectPage(pageQuery.build(), lqw);
        List<AppOrderVo> records = page.getRecords().stream().map(o -> toAppVo(o, false)).toList();
        return PageResult.build(records, page.getTotal());
    }

    @Override
    public AppOrderDetailVo detail(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        checkOwner(order, userId);
        AppOrderDetailVo detail = new AppOrderDetailVo();
        detail.setOrder(toAppVo(order, false));
        detail.setPayments(paymentRecordMapper.selectVoList(
            Wrappers.lambdaQuery(PaymentRecord.class)
                .eq(PaymentRecord::getOrderId, order.getId())
                .orderByDesc(PaymentRecord::getId)));
        detail.setAuthorized(enrollmentService.isActive(userId, order.getCourseId()));
        return detail;
    }

    /**
     * 订单归属校验（不区分"不存在/无权查看"，避免越权探测订单）
     */
    private void checkOwner(Order order, Long userId) {
        if (order == null || !order.getUserId().equals(userId)) {
            throw new ServiceException("订单不存在");
        }
    }

    /**
     * 关闭超时未支付订单（courseId 为空时关闭本人全部超时 PENDING 订单）
     */
    private void closeStalePending(Long userId, Long courseId) {
        orderMapper.update(null, Wrappers.lambdaUpdate(Order.class)
            .set(Order::getStatus, OrderStatus.CLOSED.getCode())
            .eq(Order::getUserId, userId)
            .eq(Order::getStatus, OrderStatus.PENDING.getCode())
            .lt(Order::getCreatedAt, LocalDateTime.now().minusMinutes(payProperties.getPendingTimeoutMinutes()))
            .eq(courseId != null, Order::getCourseId, courseId));
    }

    /**
     * 订单号：W + 日期 + 6 位随机（WXPAY 渠道前缀，区别于 R 兑换）
     */
    private String generateOrderNo() {
        return "W" + LocalDateTime.now().format(ORDER_NO_DATE)
            + String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
    }

    @Override
    public AppOrderVo toAppVo(Order order, boolean reused) {
        AppOrderVo vo = MapstructUtils.convert(order, AppOrderVo.class);
        if (vo != null) {
            vo.setStatusText(statusText(vo.getStatus()));
            vo.setChannelText(channelText(vo.getChannel()));
            vo.setReused(reused);
        }
        return vo;
    }

    private String statusText(String code) {
        for (OrderStatus s : OrderStatus.values()) {
            if (s.getCode().equals(code)) {
                return s.getDesc();
            }
        }
        return code;
    }

    private String channelText(String code) {
        for (OrderChannel c : OrderChannel.values()) {
            if (c.getCode().equals(code)) {
                return c.getDesc();
            }
        }
        return code;
    }
}

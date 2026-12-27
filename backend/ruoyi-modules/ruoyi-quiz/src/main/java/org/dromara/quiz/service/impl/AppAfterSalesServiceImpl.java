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
import org.dromara.quiz.domain.AfterSalesTicket;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.Order;
import org.dromara.quiz.domain.bo.AppAfterSalesCreateBo;
import org.dromara.quiz.domain.vo.AppAfterSalesVo;
import org.dromara.quiz.mapper.AfterSalesTicketMapper;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.OrderMapper;
import org.dromara.quiz.service.IAppAfterSalesService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 小程序端售后工单Service实现（FR-I13）
 * <p>
 * 售后范围与处理方式（§8.6/§9.5）：视频无法播放、账号换绑、课程未解锁、内容错误；
 * 技术修复/补发授权/内容更正 + 客服回复，不提供退款操作。
 * 防刷：未完结（OPEN/PROCESSING）工单数上限 {@value #MAX_OPEN_TICKETS}，超出引导等待客服处理。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppAfterSalesServiceImpl implements IAppAfterSalesService {

    /**
     * 同一学员未完结工单数上限（防刷）
     */
    private static final int MAX_OPEN_TICKETS = 5;

    private static final DateTimeFormatter TICKET_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final AfterSalesTicketMapper ticketMapper;
    private final CourseMapper courseMapper;
    private final OrderMapper orderMapper;

    @Override
    public AppAfterSalesVo create(Long userId, AppAfterSalesCreateBo bo) {
        // 防刷：未完结工单过多时引导先等待处理，避免工单堆积
        Long openCount = ticketMapper.selectCount(Wrappers.lambdaQuery(AfterSalesTicket.class)
            .eq(AfterSalesTicket::getUserId, userId)
            .in(AfterSalesTicket::getStatus, List.of("OPEN", "PROCESSING")));
        if (openCount != null && openCount >= MAX_OPEN_TICKETS) {
            throw new ServiceException("您有多个未完结工单，请等待客服处理后再提交");
        }
        // 可选课程关联：便于客服定位问题课程（课程下架后仍可提交视频/内容类问题）
        if (bo.getCourseId() != null && courseMapper.selectById(bo.getCourseId()) == null) {
            throw new ServiceException("关联课程不存在");
        }
        // 可选订单关联：仅允许关联本人订单，防止越权探测他人订单
        if (bo.getOrderId() != null) {
            Order order = orderMapper.selectById(bo.getOrderId());
            if (order == null || !order.getUserId().equals(userId)) {
                throw new ServiceException("关联订单不存在");
            }
        }

        AfterSalesTicket ticket = new AfterSalesTicket();
        ticket.setTicketNo(generateTicketNo());
        ticket.setUserId(userId);
        ticket.setOrderId(bo.getOrderId());
        ticket.setCourseId(bo.getCourseId());
        ticket.setType(bo.getType());
        ticket.setContent(bo.getContent());
        ticket.setStatus("OPEN");
        ticketMapper.insert(ticket);
        log.info("学员提交售后工单：user={}, ticket={}, type={}, course={}, order={}",
            userId, ticket.getTicketNo(), bo.getType(), bo.getCourseId(), bo.getOrderId());
        return fill(List.of(toVo(ticket))).get(0);
    }

    @Override
    public PageResult<AppAfterSalesVo> myTickets(Long userId, PageQuery pageQuery) {
        LambdaQueryWrapper<AfterSalesTicket> lqw = Wrappers.lambdaQuery(AfterSalesTicket.class)
            .eq(AfterSalesTicket::getUserId, userId)
            .orderByDesc(AfterSalesTicket::getId);
        Page<AfterSalesTicket> page = ticketMapper.selectPage(pageQuery.build(), lqw);
        List<AppAfterSalesVo> rows = fill(page.getRecords().stream().map(this::toVo).toList());
        return PageResult.build(rows, page.getTotal());
    }

    @Override
    public AppAfterSalesVo detail(Long userId, Long id) {
        AfterSalesTicket ticket = ticketMapper.selectById(id);
        if (ticket == null || !ticket.getUserId().equals(userId)) {
            throw new ServiceException("工单不存在");
        }
        return fill(List.of(toVo(ticket))).get(0);
    }

    /**
     * 工单号：AS + 日期 + 6 位随机（区别于 W 订单 / R 兑换）
     */
    private String generateTicketNo() {
        return "AS" + LocalDateTime.now().format(TICKET_NO_DATE)
            + String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
    }

    private AppAfterSalesVo toVo(AfterSalesTicket ticket) {
        AppAfterSalesVo vo = MapstructUtils.convert(ticket, AppAfterSalesVo.class);
        if (vo != null) {
            vo.setTypeText(typeText(vo.getType()));
            vo.setStatusText(statusText(vo.getStatus()));
        }
        return vo;
    }

    /**
     * 填充课程名称（列表/详情共用，课程可空）
     */
    private List<AppAfterSalesVo> fill(List<AppAfterSalesVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return rows;
        }
        List<Long> courseIds = rows.stream()
            .map(AppAfterSalesVo::getCourseId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (!courseIds.isEmpty()) {
            Map<Long, String> courseNameMap = new HashMap<>();
            courseMapper.selectByIds(courseIds).forEach(c -> courseNameMap.put(c.getId(), c.getName()));
            rows.forEach(r -> r.setCourseName(courseNameMap.get(r.getCourseId())));
        }
        return rows;
    }

    private String typeText(String code) {
        return switch (code == null ? "" : code) {
            case "VIDEO" -> "视频无法播放";
            case "ACCOUNT" -> "账号换绑";
            case "UNLOCKED" -> "课程未解锁";
            case "CONTENT" -> "内容错误";
            default -> "其他问题";
        };
    }

    private String statusText(String code) {
        return switch (code == null ? "" : code) {
            case "OPEN" -> "待处理";
            case "PROCESSING" -> "处理中";
            case "RESOLVED" -> "已解决";
            case "CLOSED" -> "已关闭";
            default -> code;
        };
    }
}

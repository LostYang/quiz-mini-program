package org.dromara.quiz.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.quiz.domain.Course;
import org.dromara.quiz.domain.Order;
import org.dromara.quiz.domain.RedeemCode;
import org.dromara.quiz.domain.RedeemCodeBatch;
import org.dromara.quiz.domain.bo.RedeemBo;
import org.dromara.quiz.domain.bo.RedeemCodeBatchBo;
import org.dromara.quiz.domain.vo.RedeemCodeBatchVo;
import org.dromara.quiz.domain.vo.RedeemCodePlainVo;
import org.dromara.quiz.domain.vo.RedeemCodeVo;
import org.dromara.quiz.domain.vo.RedeemResultVo;
import org.dromara.quiz.enums.EnrollmentSource;
import org.dromara.quiz.enums.OrderChannel;
import org.dromara.quiz.enums.OrderStatus;
import org.dromara.quiz.enums.RedeemCodeStatus;
import org.dromara.quiz.enums.RedeemFailReason;
import org.dromara.quiz.mapper.CourseMapper;
import org.dromara.quiz.mapper.OrderMapper;
import org.dromara.quiz.mapper.RedeemCodeBatchMapper;
import org.dromara.quiz.mapper.RedeemCodeMapper;
import org.dromara.quiz.service.IEnrollmentService;
import org.dromara.quiz.service.IRedeemService;
import org.dromara.quiz.utils.RedeemCodeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 兑换码Service实现
 * <p>
 * 安全与并发设计：
 * 1. 明文码不落库（仅 SHA-256 哈希 + 尾号），生成时一次性返回；
 * 2. 核销采用"条件 UPDATE 原子抢占"（where status=UNUSED），并发重复兑换天然互斥；
 * 3. 全部失败路径写 redeem_attempt_log（含脱敏码、IP），供风控与防暴力枚举统计。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class RedeemServiceImpl implements IRedeemService {

    private static final DateTimeFormatter ORDER_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final RedeemCodeBatchMapper batchMapper;
    private final RedeemCodeMapper codeMapper;
    private final CourseMapper courseMapper;
    private final OrderMapper orderMapper;
    private final IEnrollmentService enrollmentService;
    private final RedeemAttemptRecorder attemptRecorder;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<RedeemCodePlainVo> createBatch(RedeemCodeBatchBo bo) {
        Course course = courseMapper.selectById(bo.getCourseId());
        if (course == null) {
            throw new ServiceException("绑定课程不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        // 1. 批次
        RedeemCodeBatch batch = new RedeemCodeBatch();
        batch.setBatchNo(generateBatchNo());
        batch.setName(bo.getName());
        batch.setCourseId(bo.getCourseId());
        batch.setCodeType(StrUtil.blankToDefault(bo.getCodeType(), "SINGLE"));
        batch.setTotalCount(bo.getTotalCount());
        batch.setPrefix(bo.getPrefix());
        batch.setValidFrom(bo.getValidFrom());
        batch.setValidUntil(bo.getValidUntil());
        batch.setChannel(bo.getChannel());
        batch.setStatus("ACTIVE");
        batch.setCreatedBy(LoginHelper.getUserId());
        batchMapper.insert(batch);

        // 2. 批量生成码（明文一次性返回）
        List<RedeemCodePlainVo> plains = new ArrayList<>(bo.getTotalCount());
        for (int i = 0; i < bo.getTotalCount(); i++) {
            String plain = StrUtil.nullToEmpty(bo.getPrefix()) + RedeemCodeUtils.generate();
            RedeemCode code = new RedeemCode();
            code.setBatchId(batch.getId());
            code.setCodeHash(RedeemCodeUtils.hash(plain));
            code.setCodeSuffix(RedeemCodeUtils.suffix(plain));
            code.setCourseId(bo.getCourseId());
            code.setStatus(RedeemCodeStatus.UNUSED.getCode());
            code.setValidFrom(bo.getValidFrom());
            code.setValidUntil(bo.getValidUntil());
            code.setCreatedBy(LoginHelper.getUserId());
            codeMapper.insert(code);

            RedeemCodePlainVo vo = new RedeemCodePlainVo();
            vo.setBatchNo(batch.getBatchNo());
            vo.setCode(plain);
            plains.add(vo);
        }
        log.info("兑换码批次[{}]生成完成：课程 {}，数量 {}", batch.getBatchNo(), bo.getCourseId(), bo.getTotalCount());
        return plains;
    }

    @Override
    public PageResult<RedeemCodeBatchVo> queryBatchPage(RedeemCodeBatchBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RedeemCodeBatch> lqw = Wrappers.lambdaQuery(RedeemCodeBatch.class)
            .like(StrUtil.isNotBlank(bo.getName()), RedeemCodeBatch::getName, bo.getName())
            .eq(bo.getCourseId() != null, RedeemCodeBatch::getCourseId, bo.getCourseId())
            .eq(StrUtil.isNotBlank(bo.getStatus()), RedeemCodeBatch::getStatus, bo.getStatus())
            .orderByDesc(RedeemCodeBatch::getCreatedAt);
        Page<RedeemCodeBatchVo> page = batchMapper.selectVoPage(pageQuery.build(), lqw);
        page.getRecords().forEach(this::fillBatchStats);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public RedeemCodeBatchVo queryBatch(Long id) {
        RedeemCodeBatchVo vo = batchMapper.selectVoById(id);
        if (vo != null) {
            fillBatchStats(vo);
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean disableBatch(Long id) {
        RedeemCodeBatch batch = batchMapper.selectById(id);
        if (batch == null || "DISABLED".equals(batch.getStatus())) {
            return false;
        }
        batchMapper.update(null, Wrappers.lambdaUpdate(RedeemCodeBatch.class)
            .set(RedeemCodeBatch::getStatus, "DISABLED")
            .eq(RedeemCodeBatch::getId, id));
        // 未使用码同步作废
        codeMapper.update(null, Wrappers.lambdaUpdate(RedeemCode.class)
            .set(RedeemCode::getStatus, RedeemCodeStatus.DISABLED.getCode())
            .set(RedeemCode::getDisabledReason, "批次停用")
            .eq(RedeemCode::getBatchId, id)
            .eq(RedeemCode::getStatus, RedeemCodeStatus.UNUSED.getCode()));
        return true;
    }

    @Override
    public PageResult<RedeemCodeVo> queryCodePage(RedeemCodeVo vo, PageQuery pageQuery) {
        LambdaQueryWrapper<RedeemCode> lqw = Wrappers.lambdaQuery(RedeemCode.class)
            .eq(vo.getBatchId() != null, RedeemCode::getBatchId, vo.getBatchId())
            .eq(vo.getCourseId() != null, RedeemCode::getCourseId, vo.getCourseId())
            .eq(StrUtil.isNotBlank(vo.getStatus()), RedeemCode::getStatus, vo.getStatus())
            .like(StrUtil.isNotBlank(vo.getCodeSuffix()), RedeemCode::getCodeSuffix, vo.getCodeSuffix())
            .eq(vo.getRedeemedBy() != null, RedeemCode::getRedeemedBy, vo.getRedeemedBy())
            .orderByDesc(RedeemCode::getId);
        Page<RedeemCodeVo> page = codeMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean disableCode(Long id, String reason) {
        int rows = codeMapper.update(null, Wrappers.lambdaUpdate(RedeemCode.class)
            .set(RedeemCode::getStatus, RedeemCodeStatus.DISABLED.getCode())
            .set(RedeemCode::getDisabledReason, StrUtil.blankToDefault(reason, "管理员作废"))
            .eq(RedeemCode::getId, id)
            .eq(RedeemCode::getStatus, RedeemCodeStatus.UNUSED.getCode()));
        return rows > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RedeemResultVo redeem(Long userId, RedeemBo bo) {
        String plain = StrUtil.trimToEmpty(bo.getCode()).toUpperCase();
        String hash = RedeemCodeUtils.hash(plain);
        String ip = ServletUtils.getClientIP();

        RedeemCode code = codeMapper.selectOne(Wrappers.lambdaQuery(RedeemCode.class)
            .eq(RedeemCode::getCodeHash, hash)
            .last("limit 1"));

        // 1. 码不存在
        if (code == null) {
            throw fail(plain, userId, ip, RedeemFailReason.NOT_FOUND, null);
        }

        // 2. 状态检查（码存在但不可用：累计失败次数便于风控定位撞库枚举）
        String status = code.getStatus();
        if (RedeemCodeStatus.REDEEMED.getCode().equals(status)) {
            throw fail(plain, userId, ip, RedeemFailReason.USED, code);
        }
        if (RedeemCodeStatus.DISABLED.getCode().equals(status)) {
            throw fail(plain, userId, ip, RedeemFailReason.DISABLED, code);
        }
        if (RedeemCodeStatus.EXPIRED.getCode().equals(status)) {
            throw fail(plain, userId, ip, RedeemFailReason.EXPIRED, code);
        }

        LocalDateTime now = LocalDateTime.now();
        // 3. 有效期（过期状态由查询统计动态判定，此处不在主事务内回写状态，避免与失败记录的独立事务争抢行锁）
        if (code.getValidFrom() != null && now.isBefore(code.getValidFrom())) {
            throw fail(plain, userId, ip, RedeemFailReason.EXPIRED, code);
        }
        if (code.getValidUntil() != null && now.isAfter(code.getValidUntil())) {
            throw fail(plain, userId, ip, RedeemFailReason.EXPIRED, code);
        }

        // 4. 批次状态
        RedeemCodeBatch batch = batchMapper.selectById(code.getBatchId());
        if (batch == null || "DISABLED".equals(batch.getStatus())) {
            throw fail(plain, userId, ip, RedeemFailReason.BATCH_DISABLED, code);
        }

        // 5. 课程上架
        Course course = courseMapper.selectById(code.getCourseId());
        if (course == null || !"ON".equals(course.getStatus())) {
            throw fail(plain, userId, ip, RedeemFailReason.COURSE_OFF, code);
        }

        // 6. 预绑定校验
        if (code.getAssignedUserId() != null && !code.getAssignedUserId().equals(userId)) {
            throw fail(plain, userId, ip, RedeemFailReason.ASSIGNED, code);
        }

        // 7. 幂等前置：已拥有课程
        if (enrollmentService.isActive(userId, code.getCourseId())) {
            throw fail(plain, userId, ip, RedeemFailReason.OWNED, code);
        }

        // 8. 原子抢占核销（并发互斥的唯一关口）
        String ua = StrUtil.maxLength(ServletUtils.getRequest().getHeader("User-Agent"), 250);
        int rows = codeMapper.update(null, Wrappers.lambdaUpdate(RedeemCode.class)
            .set(RedeemCode::getStatus, RedeemCodeStatus.REDEEMED.getCode())
            .set(RedeemCode::getRedeemedBy, userId)
            .set(RedeemCode::getRedeemedAt, now)
            .set(RedeemCode::getRedeemIp, ip)
            .set(RedeemCode::getRedeemUa, ua)
            .set(RedeemCode::getFailCount, 0)
            .eq(RedeemCode::getId, code.getId())
            .eq(RedeemCode::getStatus, RedeemCodeStatus.UNUSED.getCode()));
        if (rows != 1) {
            // 并发下被抢先核销
            throw fail(plain, userId, ip, RedeemFailReason.USED, code);
        }

        // 9. 生成 0 元订单（兑换即时完成，视同已支付）
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setCourseId(course.getId());
        order.setCourseName(course.getName());
        order.setAmount(0L);
        order.setStatus(OrderStatus.PAID.getCode());
        order.setChannel(OrderChannel.REDEEM.getCode());
        order.setPaidAt(now);
        orderMapper.insert(order);

        // 10. 授权（uk 复活机制兜底并发重复开通）
        Long enrollmentId = enrollmentService.grant(userId, course.getId(),
            EnrollmentSource.REDEEM.getCode(), order.getId(), code.getId());

        // 11. 回写授权 id
        codeMapper.update(null, Wrappers.lambdaUpdate(RedeemCode.class)
            .set(RedeemCode::getEnrollmentId, enrollmentId)
            .eq(RedeemCode::getId, code.getId()));

        // 12. 成功日志（独立事务）
        attemptRecorder.recordSuccess(plain, userId, ip);

        RedeemResultVo result = new RedeemResultVo();
        result.setCourseId(course.getId());
        result.setCourseName(course.getName());
        result.setEnrollmentId(enrollmentId);
        result.setOrderId(order.getId());
        log.info("兑换码核销成功：user={}, course={}, order={}", userId, course.getId(), order.getId());
        return result;
    }

    /**
     * 失败路径：独立事务记录失败日志与计数，返回业务异常由调用方抛出（主事务回滚，风控日志保留）
     */
    private ServiceException fail(String plain, Long userId, String ip, RedeemFailReason reason, RedeemCode code) {
        attemptRecorder.recordFailure(plain, userId, ip, reason, code == null ? null : code.getId());
        return new ServiceException("兑换失败：" + reason.getDesc());
    }

    /**
     * 批次号：B + 日期 + 6 位随机
     */
    private String generateBatchNo() {
        return "B" + LocalDateTime.now().format(ORDER_NO_DATE)
            + String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
    }

    /**
     * 订单号：R + 日期 + 6 位随机（REDEEM 渠道前缀）
     */
    private String generateOrderNo() {
        return "R" + LocalDateTime.now().format(ORDER_NO_DATE)
            + String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
    }

    /**
     * 填充批次统计（已核销数、课程名）
     */
    private void fillBatchStats(RedeemCodeBatchVo vo) {
        Long redeemed = codeMapper.selectCount(Wrappers.lambdaQuery(RedeemCode.class)
            .eq(RedeemCode::getBatchId, vo.getId())
            .eq(RedeemCode::getStatus, RedeemCodeStatus.REDEEMED.getCode()));
        vo.setRedeemedCount(redeemed.intValue());
        Course course = courseMapper.selectById(vo.getCourseId());
        if (course != null) {
            vo.setCourseName(course.getName());
        }
    }
}

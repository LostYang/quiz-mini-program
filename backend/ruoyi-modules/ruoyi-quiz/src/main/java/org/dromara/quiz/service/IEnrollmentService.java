package org.dromara.quiz.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.quiz.domain.bo.BatchGrantBo;
import org.dromara.quiz.domain.bo.EnrollmentBo;
import org.dromara.quiz.domain.vo.BatchGrantResultVo;
import org.dromara.quiz.domain.vo.EnrollmentVo;

/**
 * 课程授权Service接口（学员-课程权限核心，uk_user_course 唯一）
 */
public interface IEnrollmentService {

    /**
     * 学员是否拥有某课程的有效授权
     */
    boolean isActive(Long userId, Long courseId);

    /**
     * 开通授权（供兑换/支付/免费开通流程在事务内调用）
     * <p>
     * 已 ACTIVE 时抛业务异常（幂等由调用方前置校验+唯一键兜底）；
     * 曾被回收（REVOKED）时走"复活"：更新原记录而非新插入，保证 uk_enrollment_user_course 不冲突。
     *
     * @param userId        学员 id
     * @param courseId      课程 id
     * @param source        来源（EnrollmentSource）
     * @param orderId       订单 id（可空）
     * @param redeemCodeId  兑换码 id（来源 REDEEM 时必传）
     * @return 授权记录 id
     */
    Long grant(Long userId, Long courseId, String source, Long orderId, Long redeemCodeId);

    /**
     * 管理端手动开通（幂等：已 ACTIVE 返回 false 不重复开通）
     *
     * @return true 开通成功；false 已拥有
     */
    boolean manualGrant(EnrollmentBo bo);

    /**
     * 批量开通（FR-AU05）：按手机号名单开通指定课程。
     * 手机号需学员已在小程序绑定；逐条独立处理，失败条不阻断整批
     *
     * @param bo 批量开通参数（courseId/source/phones，上限 500）
     * @return 逐条处理结果汇总
     */
    BatchGrantResultVo batchGrant(BatchGrantBo bo);

    /**
     * 管理端回收授权（ACTIVE -> REVOKED，记录原因）
     *
     * @return true 回收成功；false 无有效授权
     */
    boolean revoke(EnrollmentBo bo);

    /**
     * 管理端授权分页查询
     */
    PageResult<EnrollmentVo> queryPageList(EnrollmentBo bo, PageQuery pageQuery);

    /**
     * 学员端"我的课程"分页查询（仅 ACTIVE）
     */
    PageResult<EnrollmentVo> queryMyCourses(Long userId, PageQuery pageQuery);
}

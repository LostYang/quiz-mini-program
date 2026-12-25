package org.dromara.quiz.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.core.domain.PageResult;
import org.dromara.quiz.domain.bo.RedeemBo;
import org.dromara.quiz.domain.bo.RedeemCodeBatchBo;
import org.dromara.quiz.domain.vo.RedeemCodeBatchVo;
import org.dromara.quiz.domain.vo.RedeemCodePlainVo;
import org.dromara.quiz.domain.vo.RedeemCodeVo;
import org.dromara.quiz.domain.vo.RedeemResultVo;

import java.util.List;

/**
 * 兑换码Service接口（管理端批次/码管理 + 学员端兑换）
 */
public interface IRedeemService {

    /**
     * 创建批次并一次性生成兑换码（事务）
     *
     * @return 明文码列表（仅此一次返回，明文不落库不可补查，请提示导出方妥善保存）
     */
    List<RedeemCodePlainVo> createBatch(RedeemCodeBatchBo bo);

    /**
     * 批次分页查询
     */
    PageResult<RedeemCodeBatchVo> queryBatchPage(RedeemCodeBatchBo bo, PageQuery pageQuery);

    /**
     * 批次详情
     */
    RedeemCodeBatchVo queryBatch(Long id);

    /**
     * 停用批次（未使用码同步置 DISABLED，理由"批次停用"）
     *
     * @return true 成功；false 批次不存在或已停用
     */
    boolean disableBatch(Long id);

    /**
     * 兑换码分页查询（仅尾号，无明文）
     */
    PageResult<RedeemCodeVo> queryCodePage(RedeemCodeVo vo, PageQuery pageQuery);

    /**
     * 作废单个兑换码（仅 UNUSED 可作废）
     *
     * @return true 成功；false 码不存在或状态不可作废
     */
    boolean disableCode(Long id, String reason);

    /**
     * 学员兑换（核心闭环：校验 -> 条件更新抢占 -> 建 0 元订单 -> 授权 -> 回写 -> 日志）
     * <p>
     * 失败统一抛业务异常（明细原因记录在 redeem_attempt_log）。
     */
    RedeemResultVo redeem(Long userId, RedeemBo bo);
}

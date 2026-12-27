package org.dromara.quiz.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.quiz.domain.bo.AppAfterSalesCreateBo;
import org.dromara.quiz.domain.vo.AppAfterSalesVo;

/**
 * 小程序端售后工单Service接口（FR-I13）
 * <p>
 * 售后范围：视频无法播放、账号换绑、课程未解锁、内容错误；
 * 处理方式为技术修复/补发授权/内容更正，不涉及退款。
 */
public interface IAppAfterSalesService {

    /**
     * 提交工单（防刷：未完结工单数上限）
     *
     * @param userId 学员 id
     * @param bo     提交入参
     * @return 工单视图
     */
    AppAfterSalesVo create(Long userId, AppAfterSalesCreateBo bo);

    /**
     * 我的工单分页（含客服回复）
     *
     * @param userId    学员 id
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<AppAfterSalesVo> myTickets(Long userId, PageQuery pageQuery);

    /**
     * 工单详情（归属校验）
     *
     * @param userId 学员 id
     * @param id     工单 id
     * @return 工单视图
     */
    AppAfterSalesVo detail(Long userId, Long id);
}

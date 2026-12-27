package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.AfterSalesTicket;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学员端售后工单视图对象（after_sales_ticket）
 * <p>
 * 相比管理端 AfterSalesTicketVo 去除处理人/学员昵称，增加类型与状态文案（FR-I13）。
 */
@Data
@AutoMapper(target = AfterSalesTicket.class)
public class AppAfterSalesVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 工单号
     */
    private String ticketNo;

    /**
     * 类型：VIDEO / ACCOUNT / UNLOCKED / CONTENT / OTHER
     */
    private String type;

    /**
     * 类型文案（视频无法播放/账号换绑…）
     */
    private String typeText;

    /**
     * 问题描述
     */
    private String content;

    /**
     * 客服处理回复
     */
    private String reply;

    /**
     * 状态：OPEN 待处理 / PROCESSING 处理中 / RESOLVED 已解决 / CLOSED 已关闭
     */
    private String status;

    /**
     * 状态文案（待处理/处理中…）
     */
    private String statusText;

    /**
     * 关联课程 id
     */
    private Long courseId;

    /**
     * 关联课程名称（关联查询填充）
     */
    private String courseName;

    /**
     * 关联订单 id
     */
    private Long orderId;

    /**
     * 提交时间
     */
    private LocalDateTime createdAt;

    /**
     * 最近处理时间
     */
    private LocalDateTime updatedAt;
}

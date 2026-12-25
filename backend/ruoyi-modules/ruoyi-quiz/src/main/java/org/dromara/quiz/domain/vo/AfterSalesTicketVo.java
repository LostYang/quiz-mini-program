package org.dromara.quiz.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.quiz.domain.AfterSalesTicket;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 售后工单视图对象（after_sales_ticket）
 * <p>
 * nickname/courseName 为关联查询动态填充字段。
 */
@Data
@AutoMapper(target = AfterSalesTicket.class)
public class AfterSalesTicketVo implements Serializable {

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
     * 学员 id
     */
    private Long userId;

    /**
     * 订单 id
     */
    private Long orderId;

    /**
     * 课程 id
     */
    private Long courseId;

    /**
     * 类型：VIDEO 视频无法播放 / ACCOUNT 账号换绑 / UNLOCKED 课程未解锁 / CONTENT 内容错误 / OTHER 其他
     */
    private String type;

    /**
     * 问题描述
     */
    private String content;

    /**
     * 处理回复
     */
    private String reply;

    /**
     * 状态：OPEN 待处理 / PROCESSING 处理中 / RESOLVED 已解决 / CLOSED 已关闭
     */
    private String status;

    /**
     * 处理人（sys_user.user_id）
     */
    private Long operatorId;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 学员昵称（关联查询填充）
     */
    private String nickname;

    /**
     * 课程名称（关联查询填充）
     */
    private String courseName;
}

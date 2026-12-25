package org.dromara.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 售后工单（仅技术修复/补发授权/内容更正，无退款）对象 after_sales_ticket
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("after_sales_ticket")
public class AfterSalesTicket extends QuizEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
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

}

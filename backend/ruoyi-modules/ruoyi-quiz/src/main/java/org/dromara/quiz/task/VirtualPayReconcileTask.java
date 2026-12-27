package org.dromara.quiz.task;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.quiz.service.IVirtualPaymentService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 虚拟支付掉单补偿任务（§8.5/§9.1）
 * <p>
 * 扫描近窗口内仍 PENDING 的 WXPAY 订单并主动查单（/xpay/query_order）：
 * 覆盖「学员已支付成功，但发货推送丢失且学员未回来确认」的掉单场景，
 * 查到已支付即走与推送一致的幂等确认（置 PAID + 授权 + 补发货通知）。
 * <p>
 * 项目未启用 snail-job（dev 沙箱不可用），采用 Spring @Scheduled 轻量实现；
 * 通过 quiz.pay.reconcile-enabled 开关与 quiz.pay.reconcile-cron 频率控制。
 *
 * @author quiz
 */
@Slf4j
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "quiz.pay", name = "reconcile-enabled", havingValue = "true", matchIfMissing = true)
@Component
public class VirtualPayReconcileTask {

    private final IVirtualPaymentService virtualPaymentService;

    /**
     * 每分钟扫描一批（单批上限见服务实现），未配置虚拟支付时自动空转跳过
     */
    @Scheduled(cron = "${quiz.pay.reconcile-cron:0 * * * * ?}")
    public void reconcilePendingPayments() {
        try {
            int confirmed = virtualPaymentService.reconcilePendingOrders();
            if (confirmed > 0) {
                log.info("掉单补偿本轮确认 {} 笔已支付订单", confirmed);
            }
        } catch (Exception e) {
            // 任务级兜底：不影响下一轮调度
            log.error("掉单补偿任务执行异常", e);
        }
    }
}

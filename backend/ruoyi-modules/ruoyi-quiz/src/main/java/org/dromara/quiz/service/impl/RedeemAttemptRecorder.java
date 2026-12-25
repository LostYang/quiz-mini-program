package org.dromara.quiz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.quiz.domain.RedeemAttemptLog;
import org.dromara.quiz.domain.RedeemCode;
import org.dromara.quiz.enums.RedeemFailReason;
import org.dromara.quiz.mapper.RedeemAttemptLogMapper;
import org.dromara.quiz.mapper.RedeemCodeMapper;
import org.dromara.quiz.utils.RedeemCodeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 兑换尝试风控记录（REQUIRES_NEW 独立事务）
 * <p>
 * 主兑换事务失败回滚时，失败日志与失败计数必须保留（防暴力枚举统计依据），
 * 故与本事务解耦：内层独立提交，不受外层回滚影响。
 * 注意：外层事务若已持有目标码行锁，此处不可再更新同行，只做日志插入（计数由 fail 前置路径完成）。
 */
@RequiredArgsConstructor
@Service
public class RedeemAttemptRecorder {

    private final RedeemAttemptLogMapper attemptLogMapper;
    private final RedeemCodeMapper codeMapper;

    /**
     * 记录失败：递增失败计数（码存在时）+ 插入失败日志，独立事务提交
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordFailure(String plain, Long userId, String ip, RedeemFailReason reason, Long codeId) {
        if (codeId != null) {
            codeMapper.update(null, Wrappers.lambdaUpdate(RedeemCode.class)
                .setSql("fail_count = fail_count + 1")
                .eq(RedeemCode::getId, codeId));
        }
        RedeemAttemptLog attemptLog = new RedeemAttemptLog();
        attemptLog.setCodeMasked(RedeemCodeUtils.mask(plain));
        attemptLog.setUserId(userId);
        attemptLog.setIp(ip);
        attemptLog.setResult("FAILED");
        attemptLog.setFailReason(reason.getCode());
        attemptLogMapper.insert(attemptLog);
    }

    /**
     * 记录成功日志（独立事务，与主事务解耦避免悬挂）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordSuccess(String plain, Long userId, String ip) {
        RedeemAttemptLog attemptLog = new RedeemAttemptLog();
        attemptLog.setCodeMasked(RedeemCodeUtils.mask(plain));
        attemptLog.setUserId(userId);
        attemptLog.setIp(ip);
        attemptLog.setResult("SUCCESS");
        attemptLogMapper.insert(attemptLog);
    }
}

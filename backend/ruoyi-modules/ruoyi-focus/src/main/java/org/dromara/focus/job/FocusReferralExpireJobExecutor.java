package org.dromara.focus.job;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.client.job.core.executor.AbstractJobExecutor;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.service.IFocusReferralLoopService;
import org.springframework.stereotype.Component;

/**
 * 转介闭环到期提醒与超时关闭任务（SnailJob 执行器名：focusReferralExpireJobExecutor，每 15 分钟）。
 *
 * <p>remind_at ≤ now 且未提醒 → 写 remind_sent_at + 审计；expire_at ≤ now 且状态 1/2 →
 * 6 已关闭（close_type=3 超时过期）+ 事件 + 审计 + 发布 E51；幂等。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "focusReferralExpireJobExecutor")
public class FocusReferralExpireJobExecutor extends AbstractJobExecutor {

    private final IFocusReferralLoopService referralLoopService;

    @Override
    protected ExecuteResult doJobExecute(JobArgs jobArgs) {
        int n = referralLoopService.expireOverdue();
        log.info("focusReferralExpireJobExecutor 执行完成，超时关闭 {} 条", n);
        return ExecuteResult.success("转介闭环到期扫描完成：超时关闭 " + n + " 条");
    }
}

package org.dromara.focus.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.service.IFocusConsentService;
import org.springframework.stereotype.Component;
import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.client.job.core.executor.AbstractJobExecutor;
import com.aizuda.snailjob.model.dto.ExecuteResult;

/**
 * 知情同意到期任务（SnailJob 执行器名：focusConsentExpireJobExecutor，SDD 第 4.4 节 每天 00:10）。
 *
 * <p>将所有租户中 status='1' 且 expire_date < 今天的同意记录置为「已过期」，同事务同步
 * focus_child.consent_status='2' 并写审计；幂等，重复执行不会重复处理。调度在 SnailJob 后台配置
 * （执行器名 focusConsentExpireJobExecutor，cron 0 10 0 * * ?）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "focusConsentExpireJobExecutor")
public class FocusConsentExpireJobExecutor extends AbstractJobExecutor {

    private final IFocusConsentService consentService;

    @Override
    protected ExecuteResult doJobExecute(JobArgs jobArgs) {
        int n = consentService.expireOverdue();
        log.info("focusConsentExpireJobExecutor 执行完成，置为已过期 {} 条", n);
        return ExecuteResult.success("同意到期处理完成：置为已过期 " + n + " 条");
    }
}
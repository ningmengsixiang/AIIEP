package org.dromara.focus.job;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.client.job.core.executor.AbstractJobExecutor;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.service.IFocusDataGrantService;
import org.springframework.stereotype.Component;

/**
 * 跨机构授权到期任务（SnailJob 执行器名：focusDataGrantExpireJobExecutor，SDD 第 4.4 节 每 15 分钟）。
 *
 * <p>status='1' 且 expire_time 早于当前时间 → status='3' 已过期，写授权方租户审计 action=expire；
 * 幂等，重复执行不会重复处理。调度在 SnailJob 后台配置（执行器名 focusDataGrantExpireJobExecutor，
 * cron 0 0/15 * * * ?）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "focusDataGrantExpireJobExecutor")
public class FocusDataGrantExpireJobExecutor extends AbstractJobExecutor {

    private final IFocusDataGrantService dataGrantService;

    @Override
    protected ExecuteResult doJobExecute(JobArgs jobArgs) {
        int n = dataGrantService.expireOverdue();
        log.info("focusDataGrantExpireJobExecutor 执行完成，置为已过期 {} 条", n);
        return ExecuteResult.success("跨机构授权到期处理完成：置为已过期 " + n + " 条");
    }
}
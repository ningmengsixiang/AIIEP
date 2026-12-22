package org.dromara.focus.job;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.client.job.core.executor.AbstractJobExecutor;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.service.IFocusShareGrantService;
import org.springframework.stereotype.Component;

/**
 * 跨机构共享授权到期任务（执行器名 focusShareGrantExpireJobExecutor，每 15 分钟）。
 * status=1 且 expire_at ≤ now → status=3 已过期，关联 EvalReference 置失效，写审计；幂等。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "focusShareGrantExpireJobExecutor")
public class FocusShareGrantExpireJobExecutor extends AbstractJobExecutor {
    private final IFocusShareGrantService shareGrantService;

    @Override
    protected ExecuteResult doJobExecute(JobArgs jobArgs) {
        int n = shareGrantService.expireOverdue();
        log.info("focusShareGrantExpireJobExecutor 执行完成，置为已过期 {} 条", n);
        return ExecuteResult.success("共享授权到期处理完成：置为已过期 " + n + " 条");
    }
}

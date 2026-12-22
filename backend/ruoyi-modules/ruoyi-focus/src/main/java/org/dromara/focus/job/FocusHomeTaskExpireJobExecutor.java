package org.dromara.focus.job;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.client.job.core.executor.AbstractJobExecutor;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.service.IFocusHomeTaskService;
import org.springframework.stereotype.Component;

/**
 * 家庭任务到期任务（执行器名 focusHomeTaskExpireJobExecutor，每小时 10 分）。
 *
 * <p>到期无打卡 0→3 已过期；到期超 48 小时 0/3→4 已关闭；幂等；不扣分不排名。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "focusHomeTaskExpireJobExecutor")
public class FocusHomeTaskExpireJobExecutor extends AbstractJobExecutor {

    private final IFocusHomeTaskService homeTaskService;

    @Override
    protected ExecuteResult doJobExecute(JobArgs jobArgs) {
        int n = homeTaskService.expireOverdue();
        log.info("focusHomeTaskExpireJobExecutor 执行完成，状态变更 {} 条", n);
        return ExecuteResult.success("家庭任务到期处理完成：状态变更 " + n + " 条");
    }
}

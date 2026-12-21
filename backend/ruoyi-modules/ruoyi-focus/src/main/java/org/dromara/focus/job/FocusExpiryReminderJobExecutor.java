package org.dromara.focus.job;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.client.job.core.executor.AbstractJobExecutor;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.domain.vo.FocusExpiryScanVo;
import org.dromara.focus.service.IFocusExpiryService;
import org.springframework.stereotype.Component;

/**
 * 计划到期与评量超期提醒任务（SnailJob 执行器名：focusExpiryReminderJobExecutor，SDD 第 4.4 节 每日 06:00）。
 *
 * <p>负责 F4.10 / R16：计划到期自动置待复评并生成评量表、计划到期前 14 天提醒、
 * 短期目标到期前 7 天提醒、评量超期提醒。幂等，重复执行不会重复生成同版本有效评量。
 * 调度在 SnailJob 后台配置（执行器名 focusExpiryReminderJobExecutor，cron 0 0 6 * * ?）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "focusExpiryReminderJobExecutor")
public class FocusExpiryReminderJobExecutor extends AbstractJobExecutor {

    private final IFocusExpiryService expiryService;

    @Override
    protected ExecuteResult doJobExecute(JobArgs jobArgs) {
        FocusExpiryScanVo vo = expiryService.scanAllTenants();
        log.info("focusExpiryReminderJobExecutor 执行完成：{}", vo.summary());
        return ExecuteResult.success("计划到期扫描完成：" + vo.summary());
    }
}
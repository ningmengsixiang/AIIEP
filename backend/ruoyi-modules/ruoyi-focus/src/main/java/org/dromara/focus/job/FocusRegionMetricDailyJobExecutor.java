package org.dromara.focus.job;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.client.job.core.executor.AbstractJobExecutor;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.service.GovService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * T53 区域指标日聚合任务（执行器名 focusRegionMetricDailyJobExecutor，每日 00:30）。
 *
 * <p>按租户写入 focus_region_metric_daily（region_code=tenant_id）并生成 000000 全区域汇总行；
 * 同一 stat_date + region_code 幂等更新。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "focusRegionMetricDailyJobExecutor")
public class FocusRegionMetricDailyJobExecutor extends AbstractJobExecutor {

    private final GovService govService;

    @Override
    protected ExecuteResult doJobExecute(JobArgs jobArgs) {
        LocalDate statDate = LocalDate.now().minusDays(1);
        int n = govService.aggregateRegionMetricDaily(statDate);
        log.info("focusRegionMetricDailyJobExecutor 执行完成，statDate={} 写入 {} 行", statDate, n);
        return ExecuteResult.success("区域指标日聚合完成：statDate=" + statDate + "，写入 " + n + " 行");
    }
}

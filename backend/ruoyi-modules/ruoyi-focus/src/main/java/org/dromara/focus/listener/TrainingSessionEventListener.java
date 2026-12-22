package org.dromara.focus.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.event.TrainingSessionAbortedEvent;
import org.dromara.focus.domain.event.TrainingSessionCompletedEvent;
import org.dromara.focus.service.IFocusPlanService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 训练场次领域事件监听（T18 / DDD E11 E12）。
 *
 * <ul>
 *   <li>{@link TrainingSessionCompletedEvent}：同事务内触发所属计划 已生效(3) → 执行中(4)，
 *       首次完成才迁移，并发由条件更新保证；</li>
 *   <li>{@link TrainingSessionAbortedEvent}：记录中止事件日志（中止审计已由场次服务同事务写入
 *       focus_audit_log）。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TrainingSessionEventListener {

    private final IFocusPlanService planService;

    @EventListener
    public void onSessionCompleted(TrainingSessionCompletedEvent event) {
        if (event == null || event.planId() == null) {
            return;
        }
        Boolean moved = TenantHelper.dynamic(event.tenantId(), () -> planService.markExecuting(event.planId()));
        log.info("训练场次完成事件 tenantId={} sessionId={} childId={} planId={} planItemId={} durationSec={} "
                + "trigger={} planMarkedExecuting={}",
            event.tenantId(), event.sessionId(), event.childId(), event.planId(), event.planItemId(),
            event.durationSec(), event.trigger(), Boolean.TRUE.equals(moved));
    }

    @EventListener
    public void onSessionAborted(TrainingSessionAbortedEvent event) {
        if (event == null) {
            return;
        }
        log.info("训练场次中止事件 tenantId={} sessionId={} childId={} planId={} durationSec={} reason={}",
            event.tenantId(), event.sessionId(), event.childId(), event.planId(),
            event.durationSec(), event.reason());
    }
}
package org.dromara.focus.listener;

import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.domain.event.PlanDueSoonEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 计划到期前提醒事件监听（T15 / E09）。
 *
 * <p>当前落日志与工作台实时待办；P1 站内消息在消息中心接入后消费此事件。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
public class PlanDueReminderListener {

    @EventListener
    public void onPlanDueSoon(PlanDueSoonEvent event) {
        if (event == null) {
            return;
        }
        log.info("计划到期前提醒 tenantId={} planId={} planNo={} childId={} cycleEnd={}",
            event.tenantId(), event.planId(), event.planNo(), event.childId(), event.cycleEnd());
    }
}
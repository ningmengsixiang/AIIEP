package org.dromara.focus.domain.event;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 计划到期前提醒领域事件（E09：cycle_end 在未来 14 天内，供工作台待办 / P1 消息消费）
 *
 * @param tenantId 租户编号
 * @param planId   计划ID
 * @param planNo   计划编号
 * @param childId  儿童ID
 * @param cycleEnd 计划周期结束日期
 * @author aiep-focus
 */
public record PlanDueSoonEvent(String tenantId, Long planId, String planNo, Long childId,
                               LocalDate cycleEnd) implements Serializable {
}
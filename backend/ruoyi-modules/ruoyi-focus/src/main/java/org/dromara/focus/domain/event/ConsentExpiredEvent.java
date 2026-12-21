package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 知情同意到期事件（定时任务将有效记录置为已过期后发布，同事务驱动 Child 更新 consent_status='2'）
 *
 * @param tenantId  租户编号
 * @param childId   儿童ID
 * @param consentId 同意记录ID
 * @author aiep-focus
 */
public record ConsentExpiredEvent(String tenantId, Long childId, Long consentId) implements Serializable {
}
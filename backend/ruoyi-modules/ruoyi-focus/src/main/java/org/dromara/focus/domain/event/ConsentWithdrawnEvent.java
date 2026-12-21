package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 知情同意撤回事件（撤回立即生效，同事务驱动 Child 更新 consent_status='3'）
 *
 * @param tenantId  租户编号
 * @param childId   儿童ID
 * @param consentId 同意记录ID
 * @author aiep-focus
 */
public record ConsentWithdrawnEvent(String tenantId, Long childId, Long consentId) implements Serializable {
}
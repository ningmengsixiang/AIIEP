package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 知情同意签署事件（签署成功后发布，同事务驱动 Child 更新 consent_status='1'）
 *
 * @param tenantId  租户编号
 * @param childId   儿童ID
 * @param consentId 同意记录ID
 * @author aiep-focus
 */
public record ConsentSignedEvent(String tenantId, Long childId, Long consentId) implements Serializable {
}
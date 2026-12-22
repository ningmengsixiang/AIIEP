package org.dromara.focus.domain.event;

import java.io.Serializable;
import java.util.Date;

/**
 * 家庭绑定领域事件（E38 解绑事件及绑定 / 设主监护人变更留痕）。
 *
 * @param action bind / unbind / set_primary / close_account
 */
public record FamilyBindingEvent(String tenantId, Long guardianId, Long bindingId, Long childId,
                                 String action, String reason, Date occurredAt) implements Serializable {
}
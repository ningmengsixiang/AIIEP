package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 租户初始化完成事件（focus_org_profile.init_status='1' 后发布）
 *
 * @param tenantId 租户编号
 * @author aiep-focus
 */
public record TenantInitializedEvent(String tenantId) implements Serializable {
}

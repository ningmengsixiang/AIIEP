package org.dromara.system.event;

import java.io.Serializable;

/**
 * 租户创建完成事件：租户、管理员、根部门、字典、参数落库后发布，供业务模块做租户初始化。
 *
 * @param tenantId    租户编号
 * @param packageId   租户套餐ID
 * @param companyName 机构（公司）名称
 * @author aiep-focus
 */
public record TenantCreatedEvent(String tenantId, Long packageId, String companyName) implements Serializable {
}

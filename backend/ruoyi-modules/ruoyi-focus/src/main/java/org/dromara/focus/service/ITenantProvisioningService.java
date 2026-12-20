package org.dromara.focus.service;

/**
 * 租户初始化服务（S0-T03，幂等）
 *
 * @author aiep-focus
 */
public interface ITenantProvisioningService {

    /**
     * 对租户执行初始化（机构资料、业务角色、建议部门、字典、母版配置、审计、事件）。
     *
     * @param tenantId  租户编号
     * @param packageId 租户套餐ID
     * @param orgName   机构（公司）名称
     */
    void provision(String tenantId, Long packageId, String orgName);

    /**
     * 平台超管重试入口：按租户编号读取套餐与机构名称后重跑初始化。
     *
     * @param tenantId 租户编号
     */
    void provisionByTenantId(String tenantId);
}

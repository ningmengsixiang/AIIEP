package org.dromara.focus.service;

import org.dromara.focus.domain.vo.FocusExpiryScanVo;

/**
 * 计划到期扫描服务接口（F4.10 / UC-26 / T15）
 *
 * @author aiep-focus
 */
public interface IFocusExpiryService {

    /** 扫描所有租户：到期计划置待复评并自动生成评量、14 天内到期提醒、目标 7 天内到期提醒、评量超期提醒 */
    FocusExpiryScanVo scanAllTenants();

    /** 扫描指定租户（供任务拆解与集成测试） */
    FocusExpiryScanVo scanTenant(String tenantId);
}
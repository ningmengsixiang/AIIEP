package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 计划生效领域事件（签字完成 status 2→3 后发布，同事务驱动旧版本 supersede）
 *
 * @param tenantId     租户编号
 * @param planId       新版本计划ID
 * @param parentPlanId 上一版本计划ID（首版为空）
 * @param childId      儿童ID
 * @param planType     计划类型
 * @param versionNo    版本号
 * @author aiep-focus
 */
public record PlanEffectiveEvent(String tenantId, Long planId, Long parentPlanId, Long childId,
                                 String planType, Integer versionNo) implements Serializable {
}
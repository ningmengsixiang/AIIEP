package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 计划修订领域事件（复制生成 vN+1 草稿后发布）
 *
 * @param tenantId     租户编号
 * @param oldPlanId    被修订的原计划ID
 * @param newPlanId    新生成草稿ID
 * @param childId      儿童ID
 * @param planType     计划类型
 * @param versionNo    新版本号
 * @param reason       修订原因
 * @author aiep-focus
 */
public record PlanRevisedEvent(String tenantId, Long oldPlanId, Long newPlanId, Long childId,
                               String planType, Integer versionNo, String reason) implements Serializable {
}
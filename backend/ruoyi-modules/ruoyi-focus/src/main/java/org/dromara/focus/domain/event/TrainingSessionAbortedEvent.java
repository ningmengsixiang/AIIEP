package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 训练场次中止领域事件（DDD E12，abort / 离线补传中止场次时发布）。
 *
 * @param tenantId   租户编号
 * @param id         场次主键ID
 * @param sessionId  场次业务唯一ID
 * @param childId    儿童ID
 * @param planId     计划ID
 * @param reason     中止原因
 * @param durationSec 已发生时长（秒，受上限约束）
 * @author aiep-focus
 */
public record TrainingSessionAbortedEvent(String tenantId, Long id, String sessionId, Long childId,
                                          Long planId, String reason, Integer durationSec) implements Serializable {
}
package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 训练场次完成领域事件（DDD E11，finish / syncOffline 完成后发布）。
 *
 * <p>同事务内驱动所属计划由「已生效」进入「执行中」。</p>
 *
 * @param tenantId   租户编号
 * @param id         场次主键ID
 * @param sessionId  场次业务唯一ID
 * @param childId    儿童ID
 * @param planId     计划ID
 * @param planItemId 训练计划项ID
 * @param durationSec 最终记录的时长（秒）
 * @param trigger    触发来源（finish / sync）
 * @author aiep-focus
 */
public record TrainingSessionCompletedEvent(String tenantId, Long id, String sessionId, Long childId,
                                            Long planId, Long planItemId, Integer durationSec,
                                            String trigger) implements Serializable {
}
package org.dromara.focus.domain.event;

import java.io.Serializable;

/**
 * 知情同意单项撤回事件（复用 E03 载荷并增加 scopeBit，2.0 扩展位 8–512）。
 *
 * <p>同事务驱动：ConsentEventListener 重算 focus_child.consent_status；
 * ConsentRevocationLinkageListener 按位执行联动（删除筛查视频、作废辅助检查单、
 * 中止数疗场次并停用处方、关闭家庭任务、停止课堂观察接收、撤销共享授权并失效评估引用）。</p>
 *
 * @param tenantId  租户编号
 * @param childId   儿童ID
 * @param consentId 同意记录ID
 * @param scopeBit  本次撤回的范围位（1/2/4/8/16/32/64/128/256/512）
 * @author aiep-focus
 */
public record ConsentScopeWithdrawnEvent(String tenantId, Long childId, Long consentId, Integer scopeBit)
    implements Serializable {
}
package org.dromara.focus.listener;

import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.domain.event.GlobalIndexMergedEvent;
import org.dromara.focus.domain.event.GlobalIndexSplitEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 全域主索引领域事件监听（E48 / E49）。
 *
 * <p>同事务内的 Child.gl_id 回填与审计已在 GlobalIndexServiceImpl 完成；本监听器负责
 * 记录事件轨迹，供后续 360 时间轴 / 跨机构通知订阅扩展（T30）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
public class GlobalIndexEventListener {

    @EventListener
    public void onGlobalIndexMerged(GlobalIndexMergedEvent event) {
        if (event == null || event.primaryId() == null || event.secondaryId() == null) {
            return;
        }
        log.info("主索引合并 E48 primaryId={} secondaryId={} operatorId={} mergeAuditId={} movedLinks={}",
            event.primaryId(), event.secondaryId(), event.operatorId(), event.mergeAuditId(), event.movedLinks());
    }

    @EventListener
    public void onGlobalIndexSplit(GlobalIndexSplitEvent event) {
        if (event == null) {
            return;
        }
        log.info("主索引拆分/回滚 E49 action={} globalId={} linkId={} targetId={} operatorId={}",
            event.action(), event.globalId(), event.linkId(), event.targetId(), event.operatorId());
    }
}
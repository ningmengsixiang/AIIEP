package org.dromara.focus.listener;

import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.domain.event.ShareGrantRevokedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 共享授权事件监听（T28）：撤回应立即通知接收方并使评估引用失效；当前落日志，T34 消息中心续接。 */
@Slf4j
@Component
public class ShareGrantEventListener {
    @EventListener
    public void onRevoked(ShareGrantRevokedEvent event) {
        log.info("E52 共享授权撤回 grantId={} no={} toTenant={} reason={}",
            event.getGrantId(), event.getGrantNo(), event.getToTenantId(), event.getReason());
    }
}

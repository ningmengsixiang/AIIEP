package org.dromara.focus.listener;

import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.domain.event.ReferralClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 转介闭环事件监听（T27）：当前仅留痕日志，T31 家长端消息 / T37 线索联动在此续接。 */
@Slf4j
@Component
public class ReferralEventListener {
    @EventListener
    public void onClosed(ReferralClosedEvent event) {
        log.info("E51 转介闭环关闭 referralId={} no={} closeType={}", event.getReferralId(), event.getReferralNo(), event.getCloseType());
    }
}

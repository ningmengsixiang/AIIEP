package org.dromara.focus.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;

/** E51：转介闭环关闭 / 超时过期事件 */
@Data
@AllArgsConstructor
public class ReferralClosedEvent {
    private Long referralId;
    private String referralNo;
    private String fromTenantId;
    private String toTenantId;
    private String closeType;
    private String closeReason;
}

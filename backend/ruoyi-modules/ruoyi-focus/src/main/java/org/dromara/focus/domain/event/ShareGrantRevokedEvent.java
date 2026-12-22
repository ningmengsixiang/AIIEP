package org.dromara.focus.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;

/** E52：共享授权撤回事件（立即生效，通知接收方并失效评估引用） */
@Data
@AllArgsConstructor
public class ShareGrantRevokedEvent {
    private Long grantId;
    private String grantNo;
    private String fromTenantId;
    private String toTenantId;
    private Long childId;
    private String reason;
}

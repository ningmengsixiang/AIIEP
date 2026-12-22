package org.dromara.focus.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.service.AuditRecorder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 主索引越权访问审计：独立事务写入，保证业务事务回滚时拒绝记录仍保留。
 *
 * @author aiep-focus
 */
@Component
@RequiredArgsConstructor
public class GlobalIndexAccessAuditor {

    private final AuditRecorder auditRecorder;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deny(String action, String objType, String objId, String errorMsg) {
        String tenantId = TenantHelper.getTenantId();
        auditRecorder.record(tenantId, "globalIndex", action, objType, objId, null,
            null, null, "0", errorMsg);
    }
}
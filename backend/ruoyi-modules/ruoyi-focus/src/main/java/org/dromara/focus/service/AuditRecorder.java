package org.dromara.focus.service;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.FocusAuditLog;
import org.dromara.focus.mapper.FocusAuditLogMapper;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * 审计日志写入器（focus_audit_log 只写）。写入失败不影响主业务，仅告警。
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditRecorder {

    private final FocusAuditLogMapper auditLogMapper;

    public void record(String tenantId, String module, String action, String objType, String objId, String objName,
                       String beforeJson, String afterJson, String result, String errorMsg) {
        try {
            FocusAuditLog entry = new FocusAuditLog();
            entry.setTenantId(tenantId);
            entry.setModule(module);
            entry.setAction(action);
            entry.setObjType(objType);
            entry.setObjId(objId);
            entry.setObjName(objName);
            entry.setBeforeJson(beforeJson);
            entry.setAfterJson(afterJson);
            entry.setResult(result);
            entry.setErrorMsg(errorMsg);
            entry.setOpTime(new Date());
            entry.setCreateTime(new Date());
            LoginUser user = currentUser();
            if (user != null) {
                entry.setUserId(user.getUserId());
                entry.setUserName(user.getUsername());
                entry.setCreateBy(user.getUserId());
                entry.setCreateDept(user.getDeptId());
            }
            if (StrUtil.isNotBlank(tenantId)) {
                TenantHelper.dynamic(tenantId, () -> auditLogMapper.insert(entry));
            } else {
                auditLogMapper.insert(entry);
            }
        } catch (Exception e) {
            log.warn("审计日志写入失败 module={} action={} objId={}", module, action, objId, e);
        }
    }

    private LoginUser currentUser() {
        try {
            return LoginHelper.getLoginUser();
        } catch (Exception e) {
            return null;
        }
    }
}

package org.dromara.focus.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.dto.RoleDTO;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.FocusAuditLog;
import org.dromara.focus.mapper.FocusAuditLogMapper;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.stream.Collectors;

/**
 * 审计日志写入器（focus_audit_log 只写）。写入失败不影响主业务，仅告警。
 *
 * <p>操作人、角色快照、IP 从登录态与当前请求上下文补齐（F1.5）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditRecorder {

    private final FocusAuditLogMapper auditLogMapper;

    public Long record(String tenantId, String module, String action, String objType, String objId, String objName,
                       String beforeJson, String afterJson, String result, String errorMsg) {
        return record(tenantId, module, action, objType, objId, objName, beforeJson, afterJson, result, errorMsg, null);
    }

    /**
     * 写入审计并记录强制原因（合并 / 拆分 / 回滚等），返回审计行ID供后续快照关联。
     */
    public Long record(String tenantId, String module, String action, String objType, String objId, String objName,
                       String beforeJson, String afterJson, String result, String errorMsg, String reason) {
        Long auditId = null;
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
            entry.setReason(StrUtil.subPre(reason, 500));
            entry.setOpTime(new Date());
            entry.setCreateTime(new Date());
            LoginUser user = currentUser();
            if (user != null) {
                entry.setUserId(user.getUserId());
                entry.setUserName(user.getUsername());
                entry.setRoleName(roleNames(user));
                entry.setCreateBy(user.getUserId());
                entry.setCreateDept(user.getDeptId());
            }
            HttpServletRequest request = ServletUtils.getRequest();
            if (request != null) {
                entry.setIp(ServletUtils.getClientIP(request));
            }
            if (StrUtil.isNotBlank(tenantId)) {
                TenantHelper.dynamic(tenantId, () -> auditLogMapper.insert(entry));
            } else {
                auditLogMapper.insert(entry);
            }
            auditId = entry.getId();
        } catch (Exception e) {
            log.warn("审计日志写入失败 module={} action={} objId={}", module, action, objId, e);
        }
        return auditId;
    }

    /**
     * 家长端动作审计（无机构登录态，操作人统一记为「家长」，主体 ID 写入 afterJson）。
     */
    public Long recordParent(String tenantId, String module, String action, String objType, String objId,
                             String objName, String beforeJson, String afterJson, String result,
                             String errorMsg, String reason) {
        try {
            FocusAuditLog entry = new FocusAuditLog();
            entry.setTenantId(tenantId);
            entry.setModule(module);
            entry.setAction(action);
            entry.setObjType(objType);
            entry.setObjId(objId);
            entry.setObjName(StrUtil.subPre(objName, 200));
            entry.setBeforeJson(beforeJson);
            entry.setAfterJson(afterJson);
            entry.setResult(result);
            entry.setErrorMsg(errorMsg);
            entry.setReason(StrUtil.subPre(reason, 500));
            entry.setOpTime(new Date());
            entry.setCreateTime(new Date());
            entry.setUserName("家长");
            entry.setRoleName("监护人");
            HttpServletRequest request = ServletUtils.getRequest();
            if (request != null) {
                entry.setIp(ServletUtils.getClientIP(request));
            }
            if (StrUtil.isNotBlank(tenantId)) {
                TenantHelper.dynamic(tenantId, () -> auditLogMapper.insert(entry));
            } else {
                TenantHelper.ignore(() -> auditLogMapper.insert(entry));
            }
            return entry.getId();
        } catch (Exception e) {
            log.warn("家长端审计日志写入失败 module={} action={} objId={}", module, action, objId, e);
            return null;
        }
    }

    private LoginUser currentUser() {
        try {
            return LoginHelper.getLoginUser();
        } catch (Exception e) {
            return null;
        }
    }

    /** 角色快照：逗号拼接角色名，最长 100 字符（focus_audit_log.role_name varchar(100)） */
    private String roleNames(LoginUser user) {
        if (CollUtil.isEmpty(user.getRoles())) {
            return null;
        }
        String names = user.getRoles().stream()
            .map(RoleDTO::getRoleName)
            .filter(StrUtil::isNotBlank)
            .distinct()
            .collect(Collectors.joining(","));
        return StrUtil.subPre(names, 100);
    }
}
package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.ConsentScopes;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusFamilyGuardian;
import org.dromara.focus.domain.event.ConsentScopeWithdrawnEvent;
import org.dromara.focus.domain.event.ConsentSignedEvent;
import org.dromara.focus.domain.event.ConsentWithdrawnEvent;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusParentConsentService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 家长端知情同意：签署新版本（合并已有范围位）、按位撤回并触发既有联动（T35/T51）。 */
@Service
@RequiredArgsConstructor
public class FocusParentConsentServiceImpl implements IFocusParentConsentService {

    private final JdbcTemplate jdbcTemplate;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> sign(Long guardianId, Long childId, Map<String, Object> body) {
        FocusFamilyGuardian g = requireGuardian(guardianId);
        Binding b = requirePrimaryBinding(guardianId, childId);
        Map<String, Object> in = body == null ? Map.of() : body;
        Map<String, Object> valid = validConsent(b.tenantId, childId);
        int currentScope = valid == null ? 0 : intVal(valid.get("scope"));
        Integer explicitScope = intObj(in.get("scope"));
        Integer scopeBit = intObj(in.get("scopeBit"));
        int newScope;
        if (explicitScope != null) {
            if (!ConsentScopes.isValidMask(explicitScope)) {
                throw new ServiceException("同意范围不合法（支持：" + ConsentScopes.describeAll() + " 的组合）", 400);
            }
            newScope = explicitScope;
        } else if (scopeBit != null) {
            if (!ConsentScopes.isValidSingleBit(scopeBit)) {
                throw new ServiceException("单项同意范围位不合法", 400);
            }
            newScope = currentScope | scopeBit;
        } else if (currentScope > 0) {
            newScope = currentScope;
        } else {
            throw new ServiceException("请选择同意范围", 400);
        }
        String versionNo = StrUtil.blankToDefault(StrUtil.trimToNull(str(in.get("versionNo"))),
            valid == null ? "v2.0-2026-12" : strVal(valid.get("version_no")));
        LocalDate expire = LocalDate.now().plusMonths(12);
        String expireInput = StrUtil.trimToNull(str(in.get("expireDate")));
        if (expireInput != null) {
            try {
                expire = LocalDate.parse(expireInput);
            } catch (Exception e) {
                throw new ServiceException("有效期格式应为 yyyy-MM-dd", 400);
            }
            if (expire.isBefore(LocalDate.now()) || expire.isAfter(LocalDate.now().plusMonths(12))) {
                throw new ServiceException("有效期须在今天至未来 12 个月内", 400);
            }
        }
        Date now = new Date();
        if (valid != null) {
            jdbcTemplate.update("update focus_consent_record set status = '4', update_time = now() where id = ? and status = '1'",
                valid.get("id"));
        }
        String consentType = valid == null ? "1" : (currentScope == newScope ? "2" : "3");
        long id = IdGeneratorUtil.nextLongId();
        String consentNo = TenantHelper.dynamic(b.tenantId, () -> bizNoGenerator.nextConsentNo());
        String signerName = StrUtil.blankToDefault(StrUtil.trimToNull(str(in.get("signerName"))),
            StrUtil.blankToDefault(g.getName(), "监护人"));
        String signerRelation = StrUtil.blankToDefault(StrUtil.trimToNull(str(in.get("signerRelation"))), g.getRelation());
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, version_no, "
                + "signer_name, signer_relation, sign_type, sign_time, expire_date, status, remark, del_flag, create_by, create_time, update_time) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, '1', ?, ?, '1', ?, '0', ?, ?, ?)",
            id, b.tenantId, consentNo, childId, consentType, newScope, versionNo, signerName, signerRelation,
            now, expire, "家长端在线签署", guardianId, now, now);
        eventPublisher.publishEvent(new ConsentSignedEvent(b.tenantId, childId, id));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("consentId", id);
        after.put("consentNo", consentNo);
        after.put("scope", newScope);
        after.put("scopeLabels", ConsentScopes.labels(newScope));
        after.put("versionNo", versionNo);
        after.put("expireDate", expire.toString());
        auditRecorder.recordParent(b.tenantId, "parent", "sign_consent", "consent", String.valueOf(id), consentNo,
            valid == null ? null : JSONUtil.toJsonStr(Map.of("replacedConsentId", valid.get("id"), "replacedScope", currentScope)),
            JSONUtil.toJsonStr(after), "1", null, "家长端签署知情同意（" + ConsentScopes.labels(newScope) + "）");
        Map<String, Object> out = new LinkedHashMap<>(after);
        out.put("status", "1");
        out.put("signerName", signerName);
        out.put("signerRelation", signerRelation);
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> withdraw(Long guardianId, Long consentId, Map<String, Object> body) {
        requireGuardian(guardianId);
        Map<String, Object> in = body == null ? Map.of() : body;
        String reason = StrUtil.trimToNull(str(in.get("reason")));
        if (reason == null) {
            throw new ServiceException("撤回原因不能为空", 400);
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select * from focus_consent_record where id = ? and del_flag = '0'", consentId);
        if (rows.isEmpty()) {
            throw new ServiceException("同意记录不存在", 404);
        }
        Map<String, Object> rec = rows.get(0);
        Long childId = longVal(rec.get("child_id"));
        Binding b = requirePrimaryBinding(guardianId, childId);
        if (!"1".equals(strVal(rec.get("status")))) {
            throw new ServiceException("仅「有效」的同意记录可撤回", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        int currentScope = intVal(rec.get("scope"));
        Integer scopeBit = intObj(in.get("scopeBit"));
        Date now = new Date();
        String nowText = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(now);
        int newScope = currentScope;
        boolean exhausted;
        if (scopeBit != null) {
            if (!ConsentScopes.isValidSingleBit(scopeBit)) {
                throw new ServiceException("单项撤回范围位不合法（支持：" + ConsentScopes.describeAll() + "）", 400);
            }
            if ((currentScope & scopeBit) != scopeBit) {
                throw new ServiceException("当前有效同意不包含「" + ConsentScopes.label(scopeBit) + "」，无需撤回或已撤回", 400);
            }
            newScope = currentScope & ~scopeBit;
            exhausted = newScope == 0;
            JSONArray withdraws = parseWithdrawArray(strVal(rec.get("scope_withdraw_json")));
            JSONObject item = new JSONObject();
            item.set("scopeBit", scopeBit);
            item.set("scopeLabel", ConsentScopes.label(scopeBit));
            item.set("time", nowText);
            item.set("reason", reason);
            withdraws.add(item);
            int rowsUpd = jdbcTemplate.update("update focus_consent_record set scope = ?, scope_withdraw_json = ?, "
                    + "status = ?, withdraw_reason = ?, withdraw_time = ?, update_time = ? where id = ? and status = '1' and scope = ?",
                newScope, withdraws.toString(), exhausted ? "2" : "1", exhausted ? reason : null,
                exhausted ? now : null, now, consentId, currentScope);
            if (rowsUpd == 0) {
                throw new ServiceException("同意记录状态已变化，请刷新后重试", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
            }
            eventPublisher.publishEvent(new ConsentScopeWithdrawnEvent(b.tenantId, childId, consentId, scopeBit));
        } else {
            exhausted = true;
            int rowsUpd = jdbcTemplate.update("update focus_consent_record set status = '2', withdraw_reason = ?, withdraw_time = ?, "
                + "update_time = ? where id = ? and status = '1'", reason, now, now, consentId);
            if (rowsUpd == 0) {
                throw new ServiceException("仅「有效」的同意记录可撤回", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
            }
            eventPublisher.publishEvent(new ConsentWithdrawnEvent(b.tenantId, childId, consentId));
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("consentId", consentId);
        after.put("childId", childId);
        after.put("scopeBit", scopeBit);
        after.put("scope", newScope);
        after.put("remainingScopeLabels", ConsentScopes.labels(newScope));
        after.put("status", exhausted ? "2" : "1");
        after.put("reason", reason);
        after.put("withdrawTime", nowText);
        auditRecorder.recordParent(b.tenantId, "parent", "withdraw_consent", "consent", String.valueOf(consentId),
            strVal(rec.get("consent_no")), JSONUtil.toJsonStr(Map.of("scope", currentScope, "status", "1")),
            JSONUtil.toJsonStr(after), "1", null, "家长端撤回同意：" + reason);
        after.put("message", scopeBit == null ? "已整条撤回同意" : "已撤回「" + ConsentScopes.label(scopeBit) + "」同意");
        return after;
    }

    private FocusFamilyGuardian requireGuardian(Long guardianId) {
        List<Map<String, Object>> rows = TenantHelper.ignore(() -> jdbcTemplate.queryForList(
            "select * from focus_family_guardian where id = ? and del_flag = '0' and status = '1'", guardianId));
        if (rows.isEmpty()) {
            throw FocusErrorCode.PARENT_ACCOUNT_INVALID.exception();
        }
        Map<String, Object> r = rows.get(0);
        FocusFamilyGuardian g = new FocusFamilyGuardian();
        g.setId(guardianId);
        g.setTenantId(strVal(r.get("tenant_id")));
        g.setName(strVal(r.get("name")));
        g.setRelation(strVal(r.get("relation")));
        return g;
    }

    private Binding requirePrimaryBinding(Long guardianId, Long childId) {
        List<Map<String, Object>> rows = TenantHelper.ignore(() -> jdbcTemplate.queryForList(
            "select tenant_id, is_primary from focus_family_binding where guardian_id = ? and child_id = ? "
                + "and status = '1' and del_flag = '0' limit 1", guardianId, childId));
        if (rows.isEmpty()) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        Map<String, Object> r = rows.get(0);
        if (!"1".equals(strVal(r.get("is_primary")))) {
            throw FocusErrorCode.PARENT_NOT_PRIMARY.exception();
        }
        return new Binding(strVal(r.get("tenant_id")));
    }

    private Map<String, Object> validConsent(String tenantId, Long childId) {
        List<Map<String, Object>> rows = TenantHelper.ignore(() -> jdbcTemplate.queryForList(
            "select * from focus_consent_record where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "and status = '1' and expire_date >= curdate() order by expire_date desc, id desc limit 1", tenantId, childId));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private JSONArray parseWithdrawArray(String json) {
        if (StrUtil.isBlank(json)) {
            return new JSONArray();
        }
        try {
            return JSONUtil.parseArray(json);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static String str(Object o) { return o == null ? null : String.valueOf(o); }
    private static String strVal(Object o) { return o == null ? null : String.valueOf(o); }
    private static Integer intObj(Object o) {
        if (o == null || StrUtil.isBlank(String.valueOf(o))) return null;
        if (o instanceof Number n) return n.intValue();
        try { return Integer.valueOf(String.valueOf(o).trim()); } catch (Exception e) { return null; }
    }
    private static int intVal(Object o) { Integer v = intObj(o); return v == null ? 0 : v; }
    private static Long longVal(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.longValue();
        return Long.valueOf(String.valueOf(o));
    }
    private record Binding(String tenantId) {}
}

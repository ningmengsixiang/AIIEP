package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.ConsentScopes;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusConsentRecord;
import org.dromara.focus.domain.bo.FocusConsentBo;
import org.dromara.focus.domain.bo.FocusConsentSignBo;
import org.dromara.focus.domain.bo.FocusConsentWithdrawBo;
import org.dromara.focus.domain.event.ConsentExpiredEvent;
import org.dromara.focus.domain.event.ConsentScopeWithdrawnEvent;
import org.dromara.focus.domain.event.ConsentSignedEvent;
import org.dromara.focus.domain.event.ConsentWithdrawnEvent;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.vo.FocusConsentValidVo;
import org.dromara.focus.domain.vo.FocusConsentVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusConsentRecordMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusConsentService;
import org.dromara.system.service.ISysConfigService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 知情同意服务实现（F2.2 / R01 / R02 / T07）
 *
 * <p>状态机：签署 → status=1 且旧有效记录置为「已变更(4)」；撤回 → 2；到期任务 → 3。
 * 每次状态变化均发布领域事件，由 {@code ConsentEventListener} 同事务重算
 * {@code focus_child.consent_status}（1 有效 / 2 已过期 / 3 已撤回 / 0 无）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Service
public class FocusConsentServiceImpl implements IFocusConsentService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final List<String> CONSENT_TYPES = List.of("1", "2", "3");
    private static final List<String> SIGN_TYPES = List.of("1", "2");

    private final FocusConsentRecordMapper consentMapper;
    private final FocusChildMapper childMapper;
    private final ChildScopeService scopeService;
    private final ConsentGuard consentGuard;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;
    private final ISysConfigService sysConfigService;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate txTemplate;

    public FocusConsentServiceImpl(FocusConsentRecordMapper consentMapper,
                                   FocusChildMapper childMapper,
                                   ChildScopeService scopeService,
                                   ConsentGuard consentGuard,
                                   AuditRecorder auditRecorder,
                                   BizNoGenerator bizNoGenerator,
                                   ISysConfigService sysConfigService,
                                   JdbcTemplate jdbcTemplate,
                                   ApplicationEventPublisher eventPublisher,
                                   PlatformTransactionManager transactionManager) {
        this.consentMapper = consentMapper;
        this.childMapper = childMapper;
        this.scopeService = scopeService;
        this.consentGuard = consentGuard;
        this.auditRecorder = auditRecorder;
        this.bizNoGenerator = bizNoGenerator;
        this.sysConfigService = sysConfigService;
        this.jdbcTemplate = jdbcTemplate;
        this.eventPublisher = eventPublisher;
        this.txTemplate = new TransactionTemplate(transactionManager);
    }

    // ==================== 列表 / 查询 ====================

    @Override
    public TableDataInfo<FocusConsentVo> queryPageList(FocusConsentBo bo, PageQuery pageQuery) {
        FocusConsentBo q = bo == null ? new FocusConsentBo() : bo;
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pageQuery);
        }
        List<Long> childFilter = null;
        if (q.getChildId() != null) {
            childFilter = new ArrayList<>();
            childFilter.add(q.getChildId());
        }
        if (StrUtil.isNotBlank(q.getChildName())) {
            List<FocusChild> children = childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                .select(FocusChild::getId)
                .like(FocusChild::getName, q.getChildName().trim()));
            Set<Long> nameIds = children.stream().map(FocusChild::getId).collect(Collectors.toSet());
            if (nameIds.isEmpty()) {
                return emptyPage(pageQuery);
            }
            if (childFilter == null) {
                childFilter = new ArrayList<>(nameIds);
            } else {
                childFilter.retainAll(nameIds);
            }
        }
        if (visible != null) {
            if (childFilter == null) {
                childFilter = new ArrayList<>(visible);
            } else {
                childFilter.retainAll(visible);
            }
        }
        if (childFilter != null && childFilter.isEmpty()) {
            return emptyPage(pageQuery);
        }

        LambdaQueryWrapper<FocusConsentRecord> lqw = Wrappers.lambdaQuery();
        lqw.in(childFilter != null, FocusConsentRecord::getChildId, childFilter)
            .like(StrUtil.isNotBlank(q.getConsentNo()), FocusConsentRecord::getConsentNo,
                StrUtil.trim(q.getConsentNo()))
            .eq(StrUtil.isNotBlank(q.getConsentType()), FocusConsentRecord::getConsentType, q.getConsentType())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusConsentRecord::getStatus, q.getStatus())
            .orderByDesc(FocusConsentRecord::getSignTime)
            .orderByDesc(FocusConsentRecord::getId);
        Page<FocusConsentRecord> page = consentMapper.selectPage(pageQuery.build(), lqw);

        Map<Long, FocusChild> childMap = loadChildren(page.getRecords());
        int remindDays = remindDays();
        LocalDate today = LocalDate.now();
        List<FocusConsentVo> vos = page.getRecords().stream()
            .map(r -> toVo(r, childMap.get(r.getChildId()), remindDays, today))
            .collect(Collectors.toList());
        Page<FocusConsentVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusConsentValidVo queryValid(Long childId) {
        FocusChild child = requireChild(childId);
        scopeService.assertAccess(child);
        return toValidVo(consentGuard.currentValid(childId), child);
    }

    @Override
    public FocusConsentValidVo checkConsent(Long childId, Integer scope) {
        int bit = scope == null ? FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN : scope;
        if (bit <= 0 || (bit & ~FocusConstants.CONSENT_SCOPE_ALL) != 0) {
            throw new ServiceException("同意范围位不合法（支持：" + ConsentScopes.describeAll() + " 的组合）", 400);
        }
        FocusChild child = requireChild(childId);
        scopeService.assertAccess(child);
        FocusConsentRecord valid = consentGuard.check(childId, bit);
        return toValidVo(valid, child);
    }

    // ==================== 签署 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long sign(FocusConsentSignBo bo) {
        String tenantId = tenantId();
        FocusChild child = requireChild(bo.getChildId());
        scopeService.assertAccess(child);
        assertSignable(child);

        Integer scopeVal = bo.getScope();
        if (scopeVal == null || scopeVal <= 0 || (scopeVal & ~FocusConstants.CONSENT_SCOPE_ALL) != 0) {
            throw new ServiceException("同意范围不合法（支持：" + ConsentScopes.describeAll() + " 的组合）", 400);
        }
        String signType = StrUtil.isBlank(bo.getSignType()) ? "1" : StrUtil.trim(bo.getSignType());
        if (!SIGN_TYPES.contains(signType)) {
            throw new ServiceException("签署方式不合法（1 电子 / 2 纸质扫描）", 400);
        }
        if (bo.getAttachmentId() != null && bo.getAttachmentId() < 0) {
            throw new ServiceException("附件ID不合法", 400);
        }
        Date signTime = bo.getSignTime() == null ? new Date() : bo.getSignTime();
        if (signTime.getTime() > System.currentTimeMillis() + 5 * 60 * 1000L) {
            throw new ServiceException("签署时间不能晚于当前时间", 400);
        }
        LocalDate today = LocalDate.now();
        LocalDate signDate = signTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate expireDate = bo.getExpireDate();
        if (expireDate.isBefore(today)) {
            throw new ServiceException("有效期至不能早于今天", 400);
        }
        if (expireDate.isAfter(signDate.plusMonths(12))) {
            throw new ServiceException("有效期不得超过签署日起 12 个月", 400);
        }

        // 同一儿童同一时刻最多 1 条有效同意：旧记录中仍有效的置「已变更(4)」，已过期但未置状态的置「已过期(3)」
        List<FocusConsentRecord> oldValid = consentMapper.selectList(Wrappers.<FocusConsentRecord>lambdaQuery()
            .eq(FocusConsentRecord::getChildId, child.getId())
            .eq(FocusConsentRecord::getStatus, FocusConstants.CONSENT_RECORD_VALID));
        List<FocusConsentRecord> replacedValid = new ArrayList<>();
        for (FocusConsentRecord old : oldValid) {
            boolean expired = old.getExpireDate() != null && old.getExpireDate().isBefore(today);
            LambdaUpdateWrapper<FocusConsentRecord> uw = Wrappers.lambdaUpdate();
            uw.eq(FocusConsentRecord::getId, old.getId())
                .eq(FocusConsentRecord::getTenantId, tenantId)
                .eq(FocusConsentRecord::getStatus, FocusConstants.CONSENT_RECORD_VALID)
                .set(FocusConsentRecord::getStatus,
                    expired ? FocusConstants.CONSENT_RECORD_EXPIRED : FocusConstants.CONSENT_RECORD_CHANGED)
                .set(FocusConsentRecord::getUpdateTime, new Date());
            consentMapper.update(null, uw);
            if (!expired) {
                replacedValid.add(old);
            }
        }

        // 类型自动判定：无历史记录 → 初始；有有效记录且范围变化 → 范围变更；否则 → 续签
        String consentType = StrUtil.trimToNull(bo.getConsentType());
        if (consentType == null) {
            Long total = consentMapper.selectCount(Wrappers.<FocusConsentRecord>lambdaQuery()
                .eq(FocusConsentRecord::getChildId, child.getId()));
            if (total == null || total == 0) {
                consentType = "1";
            } else if (!replacedValid.isEmpty()
                && !Objects.equals(replacedValid.get(0).getScope(), scopeVal)) {
                consentType = "3";
            } else {
                consentType = "2";
            }
        } else if (!CONSENT_TYPES.contains(consentType)) {
            throw new ServiceException("同意类型不合法（1 初始 / 2 续签 / 3 范围变更）", 400);
        }

        String versionNo = StrUtil.trimToNull(bo.getVersionNo());
        if (versionNo == null) {
            versionNo = latestTemplateVersion(tenantId);
        }

        FocusConsentRecord entity = new FocusConsentRecord();
        entity.setTenantId(tenantId);
        entity.setConsentNo(bizNoGenerator.nextConsentNo());
        entity.setChildId(child.getId());
        entity.setConsentType(consentType);
        entity.setScope(scopeVal);
        entity.setVersionNo(versionNo);
        entity.setSignerName(StrUtil.trim(bo.getSignerName()));
        entity.setSignerRelation(StrUtil.trimToNull(bo.getSignerRelation()));
        entity.setSignType(signType);
        entity.setSignTime(signTime);
        entity.setExpireDate(expireDate);
        entity.setStatus(FocusConstants.CONSENT_RECORD_VALID);
        entity.setAttachmentId(bo.getAttachmentId());
        entity.setRemark(StrUtil.trimToNull(bo.getRemark()));
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        consentMapper.insert(entity);

        eventPublisher.publishEvent(new ConsentSignedEvent(tenantId, child.getId(), entity.getId()));

        String beforeJson = null;
        if (!oldValid.isEmpty()) {
            Map<String, Object> before = new LinkedHashMap<>();
            before.put("replacedConsentNo", oldValid.get(0).getConsentNo());
            before.put("replacedScope", oldValid.get(0).getScope());
            before.put("replacedExpireDate", str(oldValid.get(0).getExpireDate()));
            before.put("replacedStatus", "1");
            beforeJson = truncateJson(JSONUtil.toJsonStr(before));
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("childId", child.getId());
        after.put("childNo", child.getChildNo());
        after.put("childName", child.getName());
        after.put("consentNo", entity.getConsentNo());
        after.put("consentType", consentType);
        after.put("scope", scopeVal);
        after.put("scopeLabels", scopeLabels(scopeVal));
        after.put("versionNo", versionNo);
        after.put("signType", signType);
        after.put("signerName", entity.getSignerName());
        after.put("expireDate", str(expireDate));
        auditRecorder.record(tenantId, "consent", "add", "consent", String.valueOf(entity.getId()),
            entity.getConsentNo(), beforeJson, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    // ==================== 撤回 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdraw(Long id, FocusConsentWithdrawBo bo) {
        String tenantId = tenantId();
        if (id == null) {
            throw new ServiceException("同意记录不存在", 404);
        }
        FocusConsentRecord record = consentMapper.selectById(id);
        if (record == null) {
            throw new ServiceException("同意记录不存在", 404);
        }
        String reason = bo == null ? null : StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("撤回原因不能为空", 400);
        }
        FocusChild child = requireChild(record.getChildId());
        scopeService.assertAccess(child);
        if (!FocusConstants.CONSENT_RECORD_VALID.equals(record.getStatus())) {
            throw new ServiceException("仅「有效」的同意记录可撤回", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        Date now = new Date();
        String nowText = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(now);
        Integer scopeBit = bo.getScopeBit();

        // ===== 单项撤回（2.0 扩展：按 scopeBit 撤回，其余同意项继续有效） =====
        if (scopeBit != null) {
            if (!ConsentScopes.isValidSingleBit(scopeBit)) {
                throw new ServiceException("单项撤回范围位不合法（支持：" + ConsentScopes.describeAll() + "）", 400);
            }
            int currentScope = record.getScope() == null ? 0 : record.getScope();
            if ((currentScope & scopeBit) != scopeBit) {
                throw new ServiceException("当前有效同意不包含「" + ConsentScopes.label(scopeBit) + "」，无需撤回或已撤回", 400);
            }
            int newScope = currentScope & ~scopeBit;
            boolean exhausted = newScope == 0;

            JSONArray withdraws = parseWithdrawArray(record.getScopeWithdrawJson());
            JSONObject item = new JSONObject();
            item.set("scopeBit", scopeBit);
            item.set("scopeLabel", ConsentScopes.label(scopeBit));
            item.set("time", nowText);
            item.set("reason", reason);
            withdraws.add(item);

            LambdaUpdateWrapper<FocusConsentRecord> uw = Wrappers.lambdaUpdate();
            uw.eq(FocusConsentRecord::getId, id)
                .eq(FocusConsentRecord::getTenantId, tenantId)
                .eq(FocusConsentRecord::getStatus, FocusConstants.CONSENT_RECORD_VALID)
                .eq(FocusConsentRecord::getScope, currentScope)
                .set(FocusConsentRecord::getScope, newScope)
                .set(FocusConsentRecord::getScopeWithdrawJson, withdraws.toString())
                .set(FocusConsentRecord::getUpdateTime, now);
            if (exhausted) {
                uw.set(FocusConsentRecord::getStatus, FocusConstants.CONSENT_RECORD_WITHDRAWN)
                    .set(FocusConsentRecord::getWithdrawReason, reason)
                    .set(FocusConsentRecord::getWithdrawTime, now);
            }
            int rows = consentMapper.update(null, uw);
            if (rows == 0) {
                throw new ServiceException("同意记录状态已变化，请刷新后重试", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
            }

            eventPublisher.publishEvent(
                new ConsentScopeWithdrawnEvent(tenantId, child.getId(), record.getId(), scopeBit));

            Map<String, Object> before = new LinkedHashMap<>();
            before.put("status", FocusConstants.CONSENT_RECORD_VALID);
            before.put("scope", currentScope);
            before.put("scopeBit", scopeBit);
            before.put("scopeLabel", ConsentScopes.label(scopeBit));
            before.put("expireDate", str(record.getExpireDate()));
            Map<String, Object> after = new LinkedHashMap<>();
            after.put("childId", child.getId());
            after.put("childNo", child.getChildNo());
            after.put("childName", child.getName());
            after.put("consentNo", record.getConsentNo());
            after.put("scopeBit", scopeBit);
            after.put("scopeLabel", ConsentScopes.label(scopeBit));
            after.put("scope", newScope);
            after.put("remainingScopeBits", ConsentScopes.bits(newScope));
            after.put("remainingScopeLabels", ConsentScopes.labels(newScope));
            after.put("recordStatus", exhausted ? FocusConstants.CONSENT_RECORD_WITHDRAWN : FocusConstants.CONSENT_RECORD_VALID);
            after.put("reason", reason);
            after.put("withdrawTime", nowText);
            auditRecorder.record(tenantId, "consent", "withdraw_scope", "consent", String.valueOf(record.getId()),
                record.getConsentNo(), truncateJson(JSONUtil.toJsonStr(before)),
                truncateJson(JSONUtil.toJsonStr(after)), "1", null);
            return;
        }

        // ===== 整条撤回（v1.0 兼容：scopeBit 为空） =====
        LambdaUpdateWrapper<FocusConsentRecord> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusConsentRecord::getId, id)
            .eq(FocusConsentRecord::getTenantId, tenantId)
            .eq(FocusConsentRecord::getStatus, FocusConstants.CONSENT_RECORD_VALID)
            .set(FocusConsentRecord::getStatus, FocusConstants.CONSENT_RECORD_WITHDRAWN)
            .set(FocusConsentRecord::getWithdrawReason, reason)
            .set(FocusConsentRecord::getWithdrawTime, now)
            .set(FocusConsentRecord::getUpdateTime, now);
        int rows = consentMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("仅「有效」的同意记录可撤回", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }

        eventPublisher.publishEvent(new ConsentWithdrawnEvent(tenantId, child.getId(), record.getId()));

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("status", FocusConstants.CONSENT_RECORD_VALID);
        before.put("scope", record.getScope());
        before.put("expireDate", str(record.getExpireDate()));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("childId", child.getId());
        after.put("childNo", child.getChildNo());
        after.put("childName", child.getName());
        after.put("consentNo", record.getConsentNo());
        after.put("status", FocusConstants.CONSENT_RECORD_WITHDRAWN);
        after.put("reason", reason);
        after.put("withdrawTime", nowText);
        auditRecorder.record(tenantId, "consent", "withdraw", "consent", String.valueOf(record.getId()),
            record.getConsentNo(), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 到期任务 ====================

    @Override
    public int expireOverdue() {
        List<String> tenants = jdbcTemplate.queryForList(
            "select distinct tenant_id from focus_consent_record "
                + "where status = '1' and del_flag = '0' and expire_date < curdate()",
            String.class);
        int total = 0;
        for (String tenantId : tenants) {
            Integer n = txTemplate.execute(status -> expireTenant(tenantId));
            int handled = n == null ? 0 : n;
            total += handled;
            log.info("同意到期任务 tenant={} 已过期处理 {} 条", tenantId, handled);
        }
        return total;
    }

    private int expireTenant(String tenantId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id, child_id, consent_no, expire_date from focus_consent_record "
                + "where tenant_id = ? and status = '1' and del_flag = '0' and expire_date < curdate() "
                + "order by id", tenantId);
        int n = 0;
        for (Map<String, Object> row : rows) {
            long id = ((Number) row.get("id")).longValue();
            long childId = ((Number) row.get("child_id")).longValue();
            String consentNo = (String) row.get("consent_no");
            int updated = jdbcTemplate.update(
                "update focus_consent_record set status = '3', update_time = now() "
                    + "where tenant_id = ? and id = ? and status = '1'", tenantId, id);
            if (updated == 0) {
                continue;
            }
            n++;
            eventPublisher.publishEvent(new ConsentExpiredEvent(tenantId, childId, id));
            Map<String, Object> after = new LinkedHashMap<>();
            after.put("childId", childId);
            after.put("consentNo", consentNo);
            after.put("expireDate", String.valueOf(row.get("expire_date")));
            after.put("status", FocusConstants.CONSENT_RECORD_EXPIRED);
            auditRecorder.record(tenantId, "consent", "expire", "consent", String.valueOf(id), consentNo,
                null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        }
        return n;
    }

    // ==================== 内部工具 ====================

    private FocusChild requireChild(Long id) {
        if (id == null) {
            throw new ServiceException("数据不存在", 404);
        }
        FocusChild child = childMapper.selectById(id);
        if (child == null) {
            scopeService.recordDenied(id, "数据不存在或跨租户访问被拒绝");
            throw new ServiceException("数据不存在", 404);
        }
        return child;
    }

    private void assertSignable(FocusChild child) {
        if (STATUS_ARCHIVED.equals(child.getStatus())) {
            throw new ServiceException("已归档档案只读，不可签署知情同意", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        if (STATUS_VOID.equals(child.getStatus())) {
            throw new ServiceException("已作废档案不可签署知情同意", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
    }

    private Map<Long, FocusChild> loadChildren(List<FocusConsentRecord> records) {
        if (CollUtil.isEmpty(records)) {
            return Map.of();
        }
        Set<Long> ids = records.stream().map(FocusConsentRecord::getChildId)
            .filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return childMapper.selectBatchIds(ids).stream()
            .collect(Collectors.toMap(FocusChild::getId, c -> c, (a, b) -> a));
    }

    private FocusConsentVo toVo(FocusConsentRecord r, FocusChild child, int remindDays, LocalDate today) {
        FocusConsentVo vo = BeanUtil.copyProperties(r, FocusConsentVo.class);
        if (child != null) {
            vo.setChildNo(child.getChildNo());
            vo.setChildName(child.getName());
        }
        vo.setScopeBits(scopeBits(r.getScope()));
        vo.setScopeLabels(scopeLabels(r.getScope()));
        vo.setScopeWithdrawJson(r.getScopeWithdrawJson());
        vo.setScopeWithdraws(parseWithdraws(r.getScopeWithdrawJson()));
        long daysLeft = r.getExpireDate() == null ? 0 : ChronoUnit.DAYS.between(today, r.getExpireDate());
        vo.setDaysLeft(daysLeft);
        vo.setExpiringSoon(FocusConstants.CONSENT_RECORD_VALID.equals(r.getStatus())
            && r.getExpireDate() != null && daysLeft >= 0 && daysLeft <= remindDays);
        return vo;
    }

    private FocusConsentValidVo toValidVo(FocusConsentRecord r, FocusChild child) {
        if (r == null) {
            return null;
        }
        FocusConsentValidVo vo = BeanUtil.copyProperties(r, FocusConsentValidVo.class);
        if (child != null) {
            vo.setChildNo(child.getChildNo());
            vo.setChildName(child.getName());
        }
        vo.setScopeBits(scopeBits(r.getScope()));
        vo.setScopeLabels(scopeLabels(r.getScope()));
        vo.setScopeWithdrawJson(r.getScopeWithdrawJson());
        vo.setScopeWithdraws(parseWithdraws(r.getScopeWithdrawJson()));
        long daysLeft = r.getExpireDate() == null ? 0 : ChronoUnit.DAYS.between(LocalDate.now(), r.getExpireDate());
        vo.setDaysLeft(daysLeft);
        vo.setExpiringSoon(r.getExpireDate() != null && daysLeft >= 0 && daysLeft <= remindDays());
        return vo;
    }

    private List<Integer> scopeBits(Integer scope) {
        return ConsentScopes.bits(scope);
    }

    private List<String> scopeLabels(Integer scope) {
        return ConsentScopes.labels(scope);
    }

    /** 解析 scope_withdraw_json；历史 null 或脏数据容错为空数组 */
    private JSONArray parseWithdrawArray(String json) {
        if (StrUtil.isBlank(json)) {
            return new JSONArray();
        }
        try {
            JSONArray arr = JSONUtil.parseArray(json);
            return arr == null ? new JSONArray() : arr;
        } catch (Exception e) {
            log.warn("解析 scope_withdraw_json 失败，按空数组处理: {}", e.getMessage());
            return new JSONArray();
        }
    }

    private List<Map<String, Object>> parseWithdraws(String json) {
        JSONArray arr = parseWithdrawArray(json);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Object obj : arr) {
            if (obj instanceof JSONObject jo) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.putAll(jo);
                list.add(item);
            }
        }
        return list;
    }

    private int remindDays() {
        try {
            String value = sysConfigService.selectConfigByKey(FocusConstants.CONFIG_CONSENT_REMIND_DAYS);
            if (StrUtil.isNotBlank(value)) {
                int n = Integer.parseInt(value.trim());
                if (n >= 0) {
                    return n;
                }
            }
        } catch (Exception e) {
            log.warn("读取参数 {} 失败，使用默认 {}", FocusConstants.CONFIG_CONSENT_REMIND_DAYS,
                FocusConstants.DEFAULT_CONSENT_REMIND_DAYS, e);
        }
        return FocusConstants.DEFAULT_CONSENT_REMIND_DAYS;
    }

    private String latestTemplateVersion(String tenantId) {
        List<String> vers = jdbcTemplate.query(
            "select version from focus_template where tenant_id = ? and tpl_type = '4' "
                + "and del_flag = '0' and status = '0' order by id desc limit 1",
            (rs, rowNum) -> rs.getString(1), tenantId);
        return vers.isEmpty() ? null : vers.get(0);
    }

    private TableDataInfo<FocusConsentVo> emptyPage(PageQuery pageQuery) {
        Page<FocusConsentVo> empty = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize(), 0);
        return TableDataInfo.build(empty);
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户");
        }
        return t;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private static final String STATUS_ARCHIVED = "4";
    private static final String STATUS_VOID = "0";
}
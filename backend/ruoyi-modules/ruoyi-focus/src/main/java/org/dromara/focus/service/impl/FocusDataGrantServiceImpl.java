package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusDataGrant;
import org.dromara.focus.domain.bo.FocusDataGrantBo;
import org.dromara.focus.domain.bo.FocusDataGrantCreateBo;
import org.dromara.focus.domain.bo.FocusDataGrantRevokeBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.vo.FocusDataGrantVo;
import org.dromara.focus.domain.vo.FocusGrantReadVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusDataGrantMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusDataGrantService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 跨机构只读授权服务实现（F0.4 / DS11 / AC-13 / T08）
 *
 * <p>安全要点（R17 / D5）：focus_data_grant 登记在 tenant.excludes，所有查询显式带
 * from_tenant_id / to_tenant_id；跨租户读取只在本类的 {@link #read(Long, Integer)} 一处放行：
 * 先校验授权归属当前租户、isActive、covers(scope)，再在 {@code TenantHelper.dynamic(fromTenantId)}
 * 内读取授权方数据并二次校验「向转介机构共享」同意位（bit 4），读成功 / 失败均写审计。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusDataGrantServiceImpl implements IFocusDataGrantService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final int[] SCOPE_BIT_ORDER = {1, 2, 4, 8};
    private static final Map<Integer, String> SCOPE_LABELS = Map.of(
        FocusConstants.GRANT_SCOPE_SUMMARY, "档案摘要",
        FocusConstants.GRANT_SCOPE_ASSESSMENT, "评估",
        FocusConstants.GRANT_SCOPE_PLAN, "计划",
        FocusConstants.GRANT_SCOPE_REPORT, "报告");
    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

    private final FocusDataGrantMapper grantMapper;
    private final FocusChildMapper childMapper;
    private final ChildScopeService scopeService;
    private final ConsentGuard consentGuard;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;
    private final JdbcTemplate jdbcTemplate;

    // ==================== 授权方：发出的授权 ====================

    @Override
    public TableDataInfo<FocusDataGrantVo> querySentPageList(FocusDataGrantBo bo, PageQuery pageQuery) {
        String tenantId = tenantId();
        FocusDataGrantBo q = bo == null ? new FocusDataGrantBo() : bo;
        List<Long> nameChildIds = null;
        if (StrUtil.isNotBlank(q.getChildName())) {
            List<FocusChild> children = childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                .select(FocusChild::getId)
                .like(FocusChild::getName, q.getChildName().trim()));
            nameChildIds = children.stream().map(FocusChild::getId).collect(Collectors.toList());
            if (nameChildIds.isEmpty()) {
                return emptyPage(pageQuery);
            }
        }
        LambdaQueryWrapper<FocusDataGrant> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusDataGrant::getFromTenantId, tenantId)
            .like(StrUtil.isNotBlank(q.getGrantNo()), FocusDataGrant::getGrantNo, StrUtil.trim(q.getGrantNo()))
            .eq(q.getChildId() != null, FocusDataGrant::getChildId, q.getChildId())
            .in(nameChildIds != null, FocusDataGrant::getChildId, nameChildIds)
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusDataGrant::getStatus, q.getStatus())
            .eq(StrUtil.isNotBlank(q.getToTenantId()), FocusDataGrant::getToTenantId,
                StrUtil.trim(q.getToTenantId()))
            .orderByDesc(FocusDataGrant::getCreateTime)
            .orderByDesc(FocusDataGrant::getId);
        Page<FocusDataGrant> page = grantMapper.selectPage(pageQuery.build(), lqw);

        Map<Long, FocusChild> childMap = loadOwnChildren(page.getRecords());
        Set<String> tenantIds = page.getRecords().stream().map(FocusDataGrant::getToTenantId).collect(Collectors.toSet());
        Map<String, String> tenantNames = tenantNames(tenantIds);
        Date now = new Date();
        List<FocusDataGrantVo> vos = page.getRecords().stream()
            .map(g -> toVo(g, childMap.get(g.getChildId()), null, tenantNames, now))
            .collect(Collectors.toList());
        Page<FocusDataGrantVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    // ==================== 接收方：收到的有效授权 ====================

    @Override
    public TableDataInfo<FocusDataGrantVo> queryReceivedPageList(FocusDataGrantBo bo, PageQuery pageQuery) {
        String tenantId = tenantId();
        FocusDataGrantBo q = bo == null ? new FocusDataGrantBo() : bo;
        Date now = new Date();
        LambdaQueryWrapper<FocusDataGrant> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusDataGrant::getToTenantId, tenantId)
            .eq(FocusDataGrant::getStatus, FocusConstants.GRANT_STATUS_VALID)
            .le(FocusDataGrant::getStartTime, now)
            .ge(FocusDataGrant::getExpireTime, now)
            .like(StrUtil.isNotBlank(q.getGrantNo()), FocusDataGrant::getGrantNo, StrUtil.trim(q.getGrantNo()))
            .eq(q.getChildId() != null, FocusDataGrant::getChildId, q.getChildId())
            .eq(StrUtil.isNotBlank(q.getFromTenantId()), FocusDataGrant::getFromTenantId,
                StrUtil.trim(q.getFromTenantId()))
            .orderByAsc(FocusDataGrant::getExpireTime)
            .orderByDesc(FocusDataGrant::getId);
        Page<FocusDataGrant> page = grantMapper.selectPage(pageQuery.build(), lqw);

        // 儿童姓名 / 编号来自授权方租户：仅在「已授予本机构」的授权范围内按来源租户分组读取
        Map<Long, FocusChild> childMap = loadGrantedChildren(page.getRecords());
        Set<String> tenantIds = page.getRecords().stream()
            .map(FocusDataGrant::getFromTenantId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, String> tenantNames = tenantNames(tenantIds);
        List<FocusDataGrantVo> vos = page.getRecords().stream()
            .map(g -> toVo(g, childMap.get(g.getChildId()), tenantNames.get(g.getFromTenantId()), null, now))
            .collect(Collectors.toList());
        Page<FocusDataGrantVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    // ==================== 创建授权 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(FocusDataGrantCreateBo bo) {
        requireAdmin();
        String tenantId = tenantId();
        Integer scopes = bo.getScopes();
        if (scopes == null || scopes <= 0 || (scopes & ~FocusConstants.GRANT_SCOPE_ALL) != 0) {
            throw new ServiceException("授权范围不合法（仅支持 1 档案摘要 / 2 评估 / 4 计划 / 8 报告 的组合）", 400);
        }
        Integer days = bo.getDays();
        if (days == null || days < 1 || days > 30) {
            throw new ServiceException("授权天数须在 1–30 天之间", 400);
        }
        String toTenantId = StrUtil.trim(bo.getToTenantId());
        if (StrUtil.isBlank(toTenantId)) {
            throw new ServiceException("接收机构不能为空", 400);
        }
        if (tenantId.equals(toTenantId)) {
            throw new ServiceException("接收机构不能为本机构", 400);
        }
        if (FocusConstants.MASTER_TENANT.equals(toTenantId)) {
            throw new ServiceException("接收机构不能为平台租户", 400);
        }
        if (!tenantExists(toTenantId)) {
            throw new ServiceException("接收机构不存在或已停用", 400);
        }
        FocusChild child = requireChild(bo.getChildId());
        try {
            consentGuard.check(child.getId(), FocusConstants.CONSENT_SCOPE_SHARE);
        } catch (ServiceException e) {
            if (e.getCode() == FocusErrorCode.CONSENT_SCOPE_MISSING.getCode()) {
                throw new ServiceException("监护人未勾选「向转介机构共享」同意项，无法创建跨机构授权", 40302);
            }
            throw e;
        }

        // 入库列 datetime 精度为秒，先截断毫秒避免 MySQL 四舍五入导致 start_time 略晚于当前时间被误判「尚未生效」
        long nowSec = (System.currentTimeMillis() / 1000) * 1000;
        Date now = new Date(nowSec);
        List<FocusDataGrant> actives = grantMapper.selectList(Wrappers.<FocusDataGrant>lambdaQuery()
            .eq(FocusDataGrant::getChildId, child.getId())
            .eq(FocusDataGrant::getToTenantId, toTenantId)
            .eq(FocusDataGrant::getStatus, FocusConstants.GRANT_STATUS_VALID));
        for (FocusDataGrant old : actives) {
            boolean past = old.getExpireTime() != null && !old.getExpireTime().after(now);
            if (!past) {
                throw new ServiceException("该儿童对目标机构已存在有效授权（" + old.getGrantNo() + "），请先撤销原授权",
                    FocusErrorCode.STATE_NOT_ALLOWED.getCode());
            }
            int rows = grantMapper.update(null, Wrappers.<FocusDataGrant>lambdaUpdate()
                .eq(FocusDataGrant::getId, old.getId())
                .eq(FocusDataGrant::getStatus, FocusConstants.GRANT_STATUS_VALID)
                .set(FocusDataGrant::getStatus, FocusConstants.GRANT_STATUS_EXPIRED)
                .set(FocusDataGrant::getUpdateTime, now));
            if (rows > 0) {
                old.setStatus(FocusConstants.GRANT_STATUS_EXPIRED);
                auditExpired(old);
            }
        }

        FocusDataGrant entity = new FocusDataGrant();
        entity.setGrantNo(bizNoGenerator.nextGrantNo());
        entity.setChildId(child.getId());
        entity.setFromTenantId(tenantId);
        entity.setToTenantId(toTenantId);
        entity.setScopes(scopes);
        entity.setStartTime(now);
        entity.setExpireTime(new Date(now.getTime() + days * DAY_MILLIS));
        entity.setStatus(FocusConstants.GRANT_STATUS_VALID);
        entity.setReason(StrUtil.trimToNull(bo.getReason()));
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        entity.setCreateTime(now);
        entity.setCreateBy(currentUserId());
        grantMapper.insert(entity);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("grantNo", entity.getGrantNo());
        after.put("childId", child.getId());
        after.put("childNo", child.getChildNo());
        after.put("childName", child.getName());
        after.put("toTenantId", toTenantId);
        after.put("toTenantName", tenantName(toTenantId));
        after.put("scopes", scopes);
        after.put("scopeLabels", scopeLabels(scopes));
        after.put("days", days);
        after.put("expireTime", fmt(entity.getExpireTime()));
        after.put("reason", entity.getReason());
        auditRecorder.record(tenantId, "grant", "grant", "grant", String.valueOf(entity.getId()),
            entity.getGrantNo(), null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    // ==================== 撤销授权 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revoke(Long id, FocusDataGrantRevokeBo bo) {
        requireAdmin();
        String tenantId = tenantId();
        if (id == null) {
            throw new ServiceException("授权记录不存在", 404);
        }
        FocusDataGrant grant = grantMapper.selectById(id);
        if (grant == null || !tenantId.equals(grant.getFromTenantId())) {
            throw new ServiceException("授权记录不存在", 404);
        }
        String reason = bo == null ? null : StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("撤销原因不能为空", 400);
        }
        if (!FocusConstants.GRANT_STATUS_VALID.equals(grant.getStatus())) {
            throw new ServiceException("仅「有效」的授权可撤销", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        Date now = new Date();
        int rows = grantMapper.update(null, Wrappers.<FocusDataGrant>lambdaUpdate()
            .eq(FocusDataGrant::getId, id)
            .eq(FocusDataGrant::getFromTenantId, tenantId)
            .eq(FocusDataGrant::getStatus, FocusConstants.GRANT_STATUS_VALID)
            .set(FocusDataGrant::getStatus, FocusConstants.GRANT_STATUS_REVOKED)
            .set(FocusDataGrant::getRevokeReason, reason)
            .set(FocusDataGrant::getRevokeTime, now)
            .set(FocusDataGrant::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("仅「有效」的授权可撤销", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("status", FocusConstants.GRANT_STATUS_VALID);
        before.put("scopes", grant.getScopes());
        before.put("expireTime", fmt(grant.getExpireTime()));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("grantNo", grant.getGrantNo());
        after.put("childId", grant.getChildId());
        after.put("toTenantId", grant.getToTenantId());
        after.put("status", FocusConstants.GRANT_STATUS_REVOKED);
        after.put("revokeReason", reason);
        after.put("revokeTime", fmt(now));
        auditRecorder.record(tenantId, "grant", "revoke", "grant", String.valueOf(grant.getId()),
            grant.getGrantNo(), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 跨租户只读（唯一放行点） ====================

    @Override
    public FocusGrantReadVo read(Long childId, Integer scope) {
        String tenantId = tenantId();
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        if (scope == null || !SCOPE_LABELS.containsKey(scope)) {
            throw new ServiceException("scope 不合法（仅支持 1 档案摘要 / 2 评估 / 4 计划 / 8 报告）", 400);
        }
        Date now = new Date();
        List<FocusDataGrant> grants = grantMapper.selectList(Wrappers.<FocusDataGrant>lambdaQuery()
            .eq(FocusDataGrant::getToTenantId, tenantId)
            .eq(FocusDataGrant::getChildId, childId)
            .orderByDesc(FocusDataGrant::getId));
        if (CollUtil.isEmpty(grants)) {
            auditReadFail(tenantId, childId, scope, "无跨机构授权记录");
            throw new ServiceException("跨机构授权无效或已过期", 40304);
        }
        FocusDataGrant grant = grants.get(0);
        String reject = checkActive(grant, scope, now);
        if (reject != null) {
            auditReadFail(tenantId, childId, scope, reject + "（" + grant.getGrantNo() + "）");
            throw new ServiceException("跨机构授权无效或已过期：" + reject, 40304);
        }

        ReadPayload payload;
        try {
            payload = TenantHelper.dynamic(grant.getFromTenantId(), () -> loadPayload(grant, childId, scope));
        } catch (ServiceException e) {
            if (e.getCode() == FocusErrorCode.DATA_GRANT_INVALID.getCode()) {
                auditReadFail(tenantId, childId, scope, e.getMessage() + "（" + grant.getGrantNo() + "）");
            }
            throw e;
        }

        FocusGrantReadVo vo = new FocusGrantReadVo();
        vo.setGrantNo(grant.getGrantNo());
        vo.setChildId(childId);
        vo.setChildName(payload.childName);
        vo.setFromTenantId(grant.getFromTenantId());
        vo.setFromTenantName(tenantName(grant.getFromTenantId()));
        vo.setScope(scope);
        vo.setScopeLabel(SCOPE_LABELS.get(scope));
        vo.setExpireTime(grant.getExpireTime());
        vo.setReadAt(now);
        vo.setSummary(payload.summary);
        vo.setAssessments(payload.assessments);
        vo.setPlans(payload.plans);
        vo.setReports(payload.reports);

        int resultCount;
        if (payload.summary != null) {
            resultCount = 1;
        } else if (payload.assessments != null) {
            resultCount = payload.assessments.size();
        } else if (payload.plans != null) {
            resultCount = payload.plans.size();
        } else if (payload.reports != null) {
            resultCount = payload.reports.size();
        } else {
            resultCount = 0;
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("grantId", grant.getId());
        after.put("grantNo", grant.getGrantNo());
        after.put("fromTenantId", grant.getFromTenantId());
        after.put("scope", scope);
        after.put("scopeLabel", SCOPE_LABELS.get(scope));
        after.put("resultCount", resultCount);
        auditRecorder.record(tenantId, "grant", "read_cross", "child", String.valueOf(childId),
            payload.childName, null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return vo;
    }

    /** 校验授权对当前读取是否有效；有效返回 null，否则返回拒绝原因 */
    private String checkActive(FocusDataGrant grant, int scope, Date now) {
        if (!FocusConstants.GRANT_STATUS_VALID.equals(grant.getStatus())) {
            if (FocusConstants.GRANT_STATUS_REVOKED.equals(grant.getStatus())) {
                return "授权已撤销";
            }
            if (FocusConstants.GRANT_STATUS_EXPIRED.equals(grant.getStatus())) {
                return "授权已过期";
            }
            return "授权状态无效";
        }
        if (grant.getStartTime() != null && now.before(grant.getStartTime())) {
            return "授权尚未生效";
        }
        if (grant.getExpireTime() == null || now.after(grant.getExpireTime())) {
            return "授权已过期";
        }
        int scopes = grant.getScopes() == null ? 0 : grant.getScopes();
        if ((scopes & scope) != scope) {
            return "授权范围不包含「" + SCOPE_LABELS.get(scope) + "」";
        }
        return null;
    }

    /**
     * 在授权方租户上下文内加载授权数据并二次校验同意（仅由 read() 在授权校验通过后调用）。
     */
    private ReadPayload loadPayload(FocusDataGrant grant, Long childId, int scope) {
        FocusChild child = childMapper.selectById(childId);
        if (child == null) {
            throw new ServiceException("跨机构授权无效或已过期：儿童档案不存在", FocusErrorCode.DATA_GRANT_INVALID.getCode());
        }
        if (!consentGuard.hasScope(childId, FocusConstants.CONSENT_SCOPE_SHARE)) {
            throw new ServiceException("跨机构授权无效或已过期：监护人未同意向转介机构共享",
                FocusErrorCode.DATA_GRANT_INVALID.getCode());
        }
        String fromTenantId = grant.getFromTenantId();
        ReadPayload payload = new ReadPayload();
        payload.childName = child.getName();
        if (scope == FocusConstants.GRANT_SCOPE_SUMMARY) {
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("childNo", child.getChildNo());
            summary.put("name", child.getName());
            summary.put("gender", child.getGender());
            summary.put("birthDate", child.getBirthDate() == null ? null : child.getBirthDate().toString());
            summary.put("disabilityTags", child.getDisabilityTags());
            summary.put("status", child.getStatus());
            summary.put("consentStatus", child.getConsentStatus());
            summary.put("intakeDate", child.getIntakeDate() == null ? null : child.getIntakeDate().toString());
            summary.put("className", child.getClassName());
            payload.summary = summary;
        } else if (scope == FocusConstants.GRANT_SCOPE_ASSESSMENT) {
            payload.assessments = jdbcTemplate.queryForList(
                "select id, assessment_no, assess_type, assess_date, status, total_score, dim_scores_json, "
                    + "strengths, concerns, framework_version from focus_assessment "
                    + "where tenant_id = ? and child_id = ? and del_flag = '0' and status <> '4' "
                    + "order by assess_date desc, id desc",
                fromTenantId, childId);
        } else if (scope == FocusConstants.GRANT_SCOPE_PLAN) {
            payload.plans = jdbcTemplate.queryForList(
                "select id, plan_no, plan_type, version_no, is_current, cycle_start, cycle_end, status, "
                    + "effective_at, summary from focus_iep_plan "
                    + "where tenant_id = ? and child_id = ? and del_flag = '0' order by id desc",
                fromTenantId, childId);
        } else if (scope == FocusConstants.GRANT_SCOPE_REPORT) {
            payload.reports = jdbcTemplate.queryForList(
                "select id, report_no, report_type, plan_version, period_start, period_end, status, signed_at "
                    + "from focus_report where tenant_id = ? and child_id = ? and del_flag = '0' order by id desc",
                fromTenantId, childId);
        }
        return payload;
    }

    // ==================== 到期任务 ====================

    @Override
    public int expireOverdue() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id, grant_no, from_tenant_id, to_tenant_id, child_id, expire_time from focus_data_grant "
                + "where status = '1' and del_flag = '0' and expire_time < now()");
        int n = 0;
        for (Map<String, Object> row : rows) {
            long id = ((Number) row.get("id")).longValue();
            int updated = jdbcTemplate.update(
                "update focus_data_grant set status = '3', update_time = now() where id = ? and status = '1'", id);
            if (updated == 0) {
                continue;
            }
            n++;
            Map<String, Object> after = new LinkedHashMap<>();
            after.put("childId", row.get("child_id"));
            after.put("toTenantId", row.get("to_tenant_id"));
            after.put("expireTime", String.valueOf(row.get("expire_time")));
            after.put("status", FocusConstants.GRANT_STATUS_EXPIRED);
            auditRecorder.record((String) row.get("from_tenant_id"), "grant", "expire", "grant",
                String.valueOf(id), (String) row.get("grant_no"), null,
                truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        }
        return n;
    }

    // ==================== 内部工具 ====================

    private void auditExpired(FocusDataGrant grant) {
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("childId", grant.getChildId());
        after.put("toTenantId", grant.getToTenantId());
        after.put("expireTime", fmt(grant.getExpireTime()));
        after.put("status", FocusConstants.GRANT_STATUS_EXPIRED);
        auditRecorder.record(grant.getFromTenantId(), "grant", "expire", "grant", String.valueOf(grant.getId()),
            grant.getGrantNo(), null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    private void auditReadFail(String tenantId, Long childId, int scope, String errorMsg) {
        String msg = "40304 " + errorMsg + "（scope=" + scope + "）";
        auditRecorder.record(tenantId, "grant", "read_cross", "child", String.valueOf(childId), null, null, null,
            "0", StrUtil.subPre(msg, 500));
    }

    private FocusDataGrantVo toVo(FocusDataGrant g, FocusChild child, String fromTenantName,
                                  Map<String, String> toTenantNames, Date now) {
        FocusDataGrantVo vo = BeanUtil.copyProperties(g, FocusDataGrantVo.class);
        if (child != null) {
            vo.setChildNo(child.getChildNo());
            vo.setChildName(child.getName());
        }
        vo.setFromTenantName(fromTenantName != null ? fromTenantName : tenantName(g.getFromTenantId()));
        vo.setToTenantName(toTenantNames != null ? toTenantNames.get(g.getToTenantId()) : tenantName(g.getToTenantId()));
        vo.setScopeBits(scopeBits(g.getScopes()));
        vo.setScopeLabels(scopeLabels(g.getScopes()));
        if (FocusConstants.GRANT_STATUS_VALID.equals(g.getStatus())
            && g.getExpireTime() != null && g.getExpireTime().before(now)) {
            vo.setStatus(FocusConstants.GRANT_STATUS_EXPIRED);
        }
        return vo;
    }

    private List<Integer> scopeBits(Integer scopes) {
        List<Integer> bits = new ArrayList<>();
        if (scopes == null) {
            return bits;
        }
        for (int bit : SCOPE_BIT_ORDER) {
            if ((scopes & bit) == bit) {
                bits.add(bit);
            }
        }
        return bits;
    }

    private List<String> scopeLabels(Integer scopes) {
        return scopeBits(scopes).stream().map(SCOPE_LABELS::get).collect(Collectors.toList());
    }

    private Map<Long, FocusChild> loadOwnChildren(List<FocusDataGrant> grants) {
        if (CollUtil.isEmpty(grants)) {
            return new HashMap<>();
        }
        Set<Long> ids = grants.stream().map(FocusDataGrant::getChildId)
            .filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return childMapper.selectBatchIds(ids).stream()
            .collect(Collectors.toMap(FocusChild::getId, c -> c, (a, b) -> a));
    }

    /**
     * 接收方列表所需儿童姓名：按授权来源租户分组，在对应租户上下文内仅查询已授予本机构的儿童。
     */
    private Map<Long, FocusChild> loadGrantedChildren(List<FocusDataGrant> grants) {
        Map<Long, FocusChild> result = new HashMap<>();
        if (CollUtil.isEmpty(grants)) {
            return result;
        }
        Map<String, Set<Long>> byTenant = new HashMap<>();
        for (FocusDataGrant g : grants) {
            if (StrUtil.isBlank(g.getFromTenantId()) || g.getChildId() == null) {
                continue;
            }
            byTenant.computeIfAbsent(g.getFromTenantId(), k -> new HashSet<>()).add(g.getChildId());
        }
        for (Map.Entry<String, Set<Long>> entry : byTenant.entrySet()) {
            String fromTenantId = entry.getKey();
            Set<Long> childIds = entry.getValue();
            List<FocusChild> children = TenantHelper.dynamic(fromTenantId, () -> childMapper.selectBatchIds(childIds));
            if (children != null) {
                for (FocusChild c : children) {
                    result.put(c.getId(), c);
                }
            }
        }
        return result;
    }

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

    private void requireAdmin() {
        if (!scopeService.isAdmin()) {
            throw new ServiceException("仅机构管理员可操作跨机构授权", 403);
        }
    }

    private boolean tenantExists(String tenantId) {
        Long n = jdbcTemplate.queryForObject(
            "select count(*) from sys_tenant where tenant_id = ? and del_flag = '0' and status = '0'",
            Long.class, tenantId);
        return n != null && n > 0;
    }

    private String tenantName(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            return null;
        }
        List<String> names = jdbcTemplate.query(
            "select company_name from sys_tenant where tenant_id = ? and del_flag = '0'",
            (rs, rowNum) -> rs.getString(1), tenantId);
        return names.isEmpty() ? null : names.get(0);
    }

    private Map<String, String> tenantNames(Set<String> tenantIds) {
        Map<String, String> result = new HashMap<>();
        if (CollUtil.isEmpty(tenantIds)) {
            return result;
        }
        for (String id : tenantIds) {
            if (StrUtil.isNotBlank(id)) {
                String name = tenantName(id);
                if (name != null) {
                    result.put(id, name);
                }
            }
        }
        return result;
    }

    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private TableDataInfo<FocusDataGrantVo> emptyPage(PageQuery pageQuery) {
        Page<?> origin = pageQuery.build();
        Page<FocusDataGrantVo> empty = new Page<>(origin.getCurrent(), origin.getSize(), 0);
        return TableDataInfo.build(empty);
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户");
        }
        return t;
    }

    private static String fmt(Date date) {
        return date == null ? null : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }

    private static String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private static final class ReadPayload {
        private String childName;
        private Map<String, Object> summary;
        private List<Map<String, Object>> assessments;
        private List<Map<String, Object>> plans;
        private List<Map<String, Object>> reports;
    }
}
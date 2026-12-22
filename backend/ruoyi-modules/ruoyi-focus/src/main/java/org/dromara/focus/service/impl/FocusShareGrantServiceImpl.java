package org.dromara.focus.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusDataAccessLog;
import org.dromara.focus.domain.FocusDataShareGrant;
import org.dromara.focus.domain.FocusEvalReference;
import org.dromara.focus.domain.bo.FocusShareGrantActionBo;
import org.dromara.focus.domain.bo.FocusShareGrantBo;
import org.dromara.focus.domain.event.ShareGrantRevokedEvent;
import org.dromara.focus.domain.vo.FocusDataAccessLogVo;
import org.dromara.focus.domain.vo.FocusEvalReferenceVo;
import org.dromara.focus.domain.vo.FocusShareGrantDetailVo;
import org.dromara.focus.domain.vo.FocusShareGrantVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusDataAccessLogMapper;
import org.dromara.focus.mapper.FocusDataShareGrantMapper;
import org.dromara.focus.mapper.FocusEvalReferenceMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusShareGrantService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 跨机构共享授权（F19.4 / AC-38 / T28）。
 *
 * <p>平台级表 tenant=000000，可见性按 from_tenant_id / to_tenant_id 显式校验；
 * 状态 1 有效 / 2 已撤销 / 3 已过期；接收机构确认（receiver_confirmed_at）前不可读取数据；
 * 续期需再次确认且总跨度 ≤ 30 天；撤回立即生效并失效关联 EvalReference。</p>
 */
@Service
@RequiredArgsConstructor
public class FocusShareGrantServiceImpl implements IFocusShareGrantService {

    private static final String MODULE = "shareGrant";
    private static final String OBJ_TYPE = "share_grant";
    private static final String MASTER = FocusConstants.MASTER_TENANT;
    private static final long MAX_SPAN_MS = 30L * 24 * 3600 * 1000;

    private final FocusDataShareGrantMapper grantMapper;
    private final FocusDataAccessLogMapper accessLogMapper;
    private final FocusEvalReferenceMapper evalRefMapper;
    private final FocusChildMapper childMapper;
    private final AuditRecorder auditRecorder;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public TableDataInfo<FocusShareGrantVo> queryPageList(FocusShareGrantBo bo, PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        FocusShareGrantBo q = bo == null ? new FocusShareGrantBo() : bo;
        String cur = currentTenant();
        if (StrUtil.isBlank(cur)) {
            return emptyPage(pq);
        }
        LambdaQueryWrapper<FocusDataShareGrant> lqw = Wrappers.lambdaQuery();
        if (!MASTER.equals(cur)) {
            lqw.and(w -> w.eq(FocusDataShareGrant::getFromTenantId, cur)
                .or().eq(FocusDataShareGrant::getToTenantId, cur));
            if ("out".equals(q.getDirection())) {
                lqw.eq(FocusDataShareGrant::getFromTenantId, cur);
            } else if ("in".equals(q.getDirection())) {
                lqw.eq(FocusDataShareGrant::getToTenantId, cur);
            }
        }
        Date soon = Date.from(Instant.now().plus(7, ChronoUnit.DAYS));
        lqw.like(StrUtil.isNotBlank(q.getGrantNo()), FocusDataShareGrant::getGrantNo, StrUtil.trim(q.getGrantNo()))
            .eq(q.getChildId() != null, FocusDataShareGrant::getChildId, q.getChildId())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusDataShareGrant::getStatus, q.getStatus())
            .eq(StrUtil.isNotBlank(q.getToTenantId()), FocusDataShareGrant::getToTenantId, StrUtil.trim(q.getToTenantId()))
            .eq("1".equals(q.getExpiring()), FocusDataShareGrant::getStatus, "1")
            .le("1".equals(q.getExpiring()), FocusDataShareGrant::getExpireAt, soon)
            .ge("1".equals(q.getExpiring()), FocusDataShareGrant::getExpireAt, new Date())
            .orderByDesc(FocusDataShareGrant::getCreateTime)
            .orderByDesc(FocusDataShareGrant::getId);
        Page<FocusDataShareGrant> page = grantMapper.selectPage(pq.build(), lqw);
        List<FocusShareGrantVo> vos = page.getRecords().stream().map(g -> toVo(g, cur)).collect(Collectors.toList());
        Page<FocusShareGrantVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusShareGrantDetailVo queryDetail(Long id) {
        FocusDataShareGrant g = requireVisible(id);
        String cur = currentTenant();
        FocusShareGrantDetailVo vo = new FocusShareGrantDetailVo();
        copy(toVo(g, cur), vo);
        if (Objects.equals(cur, g.getToTenantId()) && g.getReceiverConfirmedAt() != null
            && "1".equals(g.getStatus()) && g.getExpireAt() != null && g.getExpireAt().after(new Date())) {
            recordAccess(id, "detail", "接收机构查看共享授权详情");
        }
        List<FocusDataAccessLog> logs = accessLogMapper.selectList(Wrappers.<FocusDataAccessLog>lambdaQuery()
            .eq(FocusDataAccessLog::getGrantId, id)
            .orderByDesc(FocusDataAccessLog::getAccessTime)
            .orderByDesc(FocusDataAccessLog::getId));
        vo.setAccessLogs(logs.stream().map(this::toLogVo).collect(Collectors.toList()));
        List<FocusEvalReference> refs = evalRefMapper.selectList(Wrappers.<FocusEvalReference>lambdaQuery()
            .eq(FocusEvalReference::getGrantId, id)
            .orderByDesc(FocusEvalReference::getCreateTime));
        vo.setEvalRefs(refs.stream().map(this::toRefVo).collect(Collectors.toList()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusShareGrantVo confirmReceive(Long id, String note) {
        FocusDataShareGrant g = requireVisible(id);
        String cur = currentTenant();
        if (!MASTER.equals(cur) && !Objects.equals(cur, g.getToTenantId())) {
            throw new ServiceException("仅接收机构可确认接收共享授权", 403);
        }
        if (!"1".equals(g.getStatus())) {
            throw new ServiceException("授权已撤销或已过期，不可确认接收", 400);
        }
        if (g.getReceiverConfirmedAt() != null) {
            throw new ServiceException("接收机构已确认，无需重复确认", 400);
        }
        g.setReceiverConfirmedBy(currentUserId());
        g.setReceiverConfirmedAt(new Date());
        grantMapper.updateById(g);
        audit(cur, "confirm", g, null, snapshot(g), StrUtil.blankToDefault(StrUtil.trim(note), "接收机构确认共享授权"));
        return toVo(g, cur);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusShareGrantVo renew(Long id, FocusShareGrantActionBo bo) {
        FocusDataShareGrant g = requireFromOrPlatform(id);
        if (!"1".equals(g.getStatus())) {
            throw new ServiceException("仅有效授权可续期", 400);
        }
        int addDays = bo == null || bo.getAdditionalDays() == null ? 0 : bo.getAdditionalDays();
        if (addDays < 1 || addDays > 30) {
            throw new ServiceException("续期天数须为 1–30 天", 400);
        }
        Date base = g.getExpireAt() == null ? new Date() : g.getExpireAt();
        Date newExpire = Date.from(base.toInstant().plus(addDays, ChronoUnit.DAYS));
        if (g.getStartTime() != null && newExpire.getTime() - g.getStartTime().getTime() > MAX_SPAN_MS) {
            throw new ServiceException("续期后总跨度不得超过 30 天", 400);
        }
        String before = snapshot(g);
        g.setExpireAt(newExpire);
        g.setRenewCount((g.getRenewCount() == null ? 0 : g.getRenewCount()) + 1);
        g.setLastRenewAt(new Date());
        grantMapper.updateById(g);
        audit(currentTenant(), "renew", g, before, snapshot(g),
            StrUtil.blankToDefault(StrUtil.trim(bo == null ? null : bo.getReason()), "家长再次确认续期 " + addDays + " 天"));
        return toVo(g, currentTenant());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusShareGrantVo revoke(Long id, FocusShareGrantActionBo bo) {
        FocusDataShareGrant g = requireFromOrPlatform(id);
        String reason = bo == null ? null : StrUtil.trim(bo.getReason());
        if (StrUtil.isBlank(reason)) {
            throw new ServiceException("撤回原因不能为空", 400);
        }
        if ("2".equals(g.getStatus())) {
            throw new ServiceException("授权已撤销，无需重复操作", 400);
        }
        if ("3".equals(g.getStatus())) {
            throw new ServiceException("授权已过期，不可撤回", 400);
        }
        String before = snapshot(g);
        g.setStatus("2");
        g.setRevokedBy(currentUserId());
        g.setRevokeReason(reason);
        grantMapper.updateById(g);
        int invalidated = evalRefMapper.update(null, Wrappers.<FocusEvalReference>lambdaUpdate()
            .eq(FocusEvalReference::getGrantId, id)
            .eq(FocusEvalReference::getStatus, "1")
            .set(FocusEvalReference::getStatus, "2")
            .set(FocusEvalReference::getUpdateTime, new Date()));
        audit(currentTenant(), "revoke", g, before, snapshot(g), reason + "；失效评估引用 " + invalidated + " 条");
        eventPublisher.publishEvent(new ShareGrantRevokedEvent(g.getId(), g.getGrantNo(), g.getFromTenantId(),
            g.getToTenantId(), g.getChildId(), reason));
        return toVo(g, currentTenant());
    }

    @Override
    public List<FocusDataAccessLogVo> accessLogs(Long id) {
        requireVisible(id);
        List<FocusDataAccessLog> logs = accessLogMapper.selectList(Wrappers.<FocusDataAccessLog>lambdaQuery()
            .eq(FocusDataAccessLog::getGrantId, id)
            .orderByDesc(FocusDataAccessLog::getAccessTime)
            .orderByDesc(FocusDataAccessLog::getId));
        return logs.stream().map(this::toLogVo).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordAccess(Long grantId, String scopeKey, String desc) {
        FocusDataShareGrant g = grantMapper.selectById(grantId);
        if (g == null) {
            return;
        }
        FocusDataAccessLog log = new FocusDataAccessLog();
        log.setId(IdWorker.getId());
        log.setTenantId(MASTER);
        log.setGrantId(grantId);
        log.setChildId(g.getChildId());
        log.setToTenantId(g.getToTenantId());
        log.setUserId(currentUserId());
        log.setScopeKey(scopeKey);
        log.setAccessTime(new Date());
        log.setAccessDesc(StrUtil.subPre(desc, 200));
        log.setDelFlag("0");
        log.setCreateBy(currentUserId());
        log.setCreateTime(new Date());
        accessLogMapper.insert(log);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int expireOverdue() {
        Date now = new Date();
        List<FocusDataShareGrant> overdue = grantMapper.selectList(Wrappers.<FocusDataShareGrant>lambdaQuery()
            .eq(FocusDataShareGrant::getStatus, "1")
            .isNotNull(FocusDataShareGrant::getExpireAt)
            .le(FocusDataShareGrant::getExpireAt, now));
        for (FocusDataShareGrant g : overdue) {
            String before = snapshot(g);
            g.setStatus("3");
            grantMapper.updateById(g);
            int invalidated = evalRefMapper.update(null, Wrappers.<FocusEvalReference>lambdaUpdate()
                .eq(FocusEvalReference::getGrantId, g.getId())
                .eq(FocusEvalReference::getStatus, "1")
                .set(FocusEvalReference::getStatus, "2")
                .set(FocusEvalReference::getUpdateTime, now));
            audit(g.getFromTenantId(), "expire", g, before, snapshot(g), "授权到期自动失效；失效评估引用 " + invalidated + " 条");
        }
        return overdue.size();
    }

    // ==================== 内部辅助 ====================

    private FocusDataShareGrant requireVisible(Long id) {
        FocusDataShareGrant g = id == null ? null : grantMapper.selectById(id);
        if (g == null) {
            throw new ServiceException("共享授权不存在", 404);
        }
        String cur = currentTenant();
        if (!MASTER.equals(cur) && !Objects.equals(cur, g.getFromTenantId()) && !Objects.equals(cur, g.getToTenantId())) {
            throw new ServiceException("无权访问该共享授权", 403);
        }
        return g;
    }

    private FocusDataShareGrant requireFromOrPlatform(Long id) {
        FocusDataShareGrant g = requireVisible(id);
        String cur = currentTenant();
        if (!MASTER.equals(cur) && !Objects.equals(cur, g.getFromTenantId())) {
            throw new ServiceException("仅授权方机构可执行该操作", 403);
        }
        return g;
    }

    private void audit(String tenantId, String action, FocusDataShareGrant g, String before, String after, String note) {
        auditRecorder.record(StrUtil.blankToDefault(tenantId, currentTenant()), MODULE, action, OBJ_TYPE,
            String.valueOf(g.getId()), g.getGrantNo(), before, after + " 说明：" + StrUtil.blankToDefault(note, ""), "1", null);
    }

    private String snapshot(FocusDataShareGrant g) {
        return "{\"status\":\"" + g.getStatus() + "\",\"receiveConfirmed\":" + (g.getReceiverConfirmedAt() != null)
            + ",\"renewCount\":" + (g.getRenewCount() == null ? 0 : g.getRenewCount())
            + ",\"expireAt\":\"" + (g.getExpireAt() == null ? "" : g.getExpireAt().toInstant()) + "\"}";
    }

    private FocusDataAccessLogVo toLogVo(FocusDataAccessLog l) {
        FocusDataAccessLogVo v = new FocusDataAccessLogVo();
        v.setId(l.getId());
        v.setGrantId(l.getGrantId());
        v.setChildId(l.getChildId());
        v.setToTenantId(l.getToTenantId());
        v.setUserId(l.getUserId());
        v.setUserName(userName(l.getUserId()));
        v.setScopeKey(l.getScopeKey());
        v.setAccessTime(l.getAccessTime());
        v.setAccessDesc(l.getAccessDesc());
        return v;
    }

    private FocusEvalReferenceVo toRefVo(FocusEvalReference r) {
        FocusEvalReferenceVo v = new FocusEvalReferenceVo();
        v.setId(r.getId());
        v.setRefNo(r.getRefNo());
        v.setGrantId(r.getGrantId());
        v.setSourceTenantId(r.getSourceTenantId());
        v.setSourceTenantName(tenantName(r.getSourceTenantId()));
        v.setToTenantId(r.getToTenantId());
        v.setToTenantName(tenantName(r.getToTenantId()));
        v.setSourceAssessmentId(r.getSourceAssessmentId());
        v.setSourceAssessmentNo(r.getSourceAssessmentNo());
        v.setSourceDate(r.getSourceDate());
        v.setSourceScoresJson(r.getSourceScoresJson());
        v.setReferencedBy(r.getReferencedBy());
        v.setReferencedAt(r.getReferencedAt());
        v.setPurpose(r.getPurpose());
        v.setIsReassessment(r.getIsReassessment());
        v.setNewAssessmentId(r.getNewAssessmentId());
        v.setStatus(r.getStatus());
        v.setCreateTime(r.getCreateTime());
        return v;
    }

    private FocusShareGrantVo toVo(FocusDataShareGrant g, String cur) {
        FocusShareGrantVo v = new FocusShareGrantVo();
        copy(g, cur, v);
        return v;
    }

    private void copy(FocusShareGrantVo s, FocusShareGrantDetailVo d) {
        d.setId(s.getId()); d.setGrantNo(s.getGrantNo()); d.setChildId(s.getChildId()); d.setChildName(s.getChildName());
        d.setGlobalId(s.getGlobalId()); d.setFromTenantId(s.getFromTenantId()); d.setFromTenantName(s.getFromTenantName());
        d.setToTenantId(s.getToTenantId()); d.setToTenantName(s.getToTenantName()); d.setDirection(s.getDirection());
        d.setSourceReferralId(s.getSourceReferralId()); d.setScopesJson(s.getScopesJson()); d.setScopes(s.getScopes());
        d.setShareDays(s.getShareDays()); d.setStartTime(s.getStartTime()); d.setExpireAt(s.getExpireAt());
        d.setPurpose(s.getPurpose()); d.setStatus(s.getStatus()); d.setParentGuardianId(s.getParentGuardianId());
        d.setReceiverConfirmedBy(s.getReceiverConfirmedBy()); d.setReceiverConfirmedAt(s.getReceiverConfirmedAt());
        d.setRenewCount(s.getRenewCount()); d.setLastRenewAt(s.getLastRenewAt()); d.setRevokedBy(s.getRevokedBy());
        d.setRevokeReason(s.getRevokeReason()); d.setCreateTime(s.getCreateTime());
        d.setCanConfirm(s.getCanConfirm()); d.setCanRenew(s.getCanRenew()); d.setCanRevoke(s.getCanRevoke());
    }

    private void copy(FocusDataShareGrant g, String cur, FocusShareGrantVo v) {
        v.setId(g.getId());
        v.setGrantNo(g.getGrantNo());
        v.setChildId(g.getChildId());
        FocusChild child = loadChild(g.getFromTenantId(), g.getChildId());
        v.setChildName(child == null ? null : maskName(child.getName()));
        v.setGlobalId(g.getGlobalId());
        v.setFromTenantId(g.getFromTenantId());
        v.setFromTenantName(tenantName(g.getFromTenantId()));
        v.setToTenantId(g.getToTenantId());
        v.setToTenantName(tenantName(g.getToTenantId()));
        v.setDirection(Objects.equals(cur, g.getFromTenantId()) ? "out" : "in");
        v.setSourceReferralId(g.getSourceReferralId());
        v.setScopesJson(g.getScopesJson());
        v.setScopes(parseScopes(g.getScopesJson()));
        v.setShareDays(g.getShareDays());
        v.setStartTime(g.getStartTime());
        v.setExpireAt(g.getExpireAt());
        v.setPurpose(g.getPurpose());
        v.setStatus(g.getStatus());
        v.setParentGuardianId(g.getParentGuardianId());
        v.setReceiverConfirmedBy(g.getReceiverConfirmedBy());
        v.setReceiverConfirmedAt(g.getReceiverConfirmedAt());
        v.setRenewCount(g.getRenewCount() == null ? 0 : g.getRenewCount());
        v.setLastRenewAt(g.getLastRenewAt());
        v.setRevokedBy(g.getRevokedBy());
        v.setRevokeReason(g.getRevokeReason());
        v.setCreateTime(g.getCreateTime());
        boolean active = "1".equals(g.getStatus());
        boolean isFrom = Objects.equals(cur, g.getFromTenantId());
        boolean isTo = Objects.equals(cur, g.getToTenantId());
        v.setCanConfirm(isTo && active && g.getReceiverConfirmedAt() == null
            && g.getExpireAt() != null && g.getExpireAt().after(new Date()));
        v.setCanRenew((isFrom || MASTER.equals(cur)) && active);
        v.setCanRevoke((isFrom || MASTER.equals(cur)) && active);
    }

    private static List<String> parseScopes(String json) {
        if (StrUtil.isBlank(json)) {
            return Collections.emptyList();
        }
        try {
            return JSONUtil.parseArray(json).toList(String.class);
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private FocusChild loadChild(String tenantId, Long childId) {
        if (childId == null) {
            return null;
        }
        try {
            return TenantHelper.dynamic(tenantId, () -> childMapper.selectById(childId));
        } catch (Exception e) {
            return null;
        }
    }

    private String currentTenant() {
        try {
            return TenantHelper.getTenantId();
        } catch (Exception e) {
            return null;
        }
    }

    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private String tenantName(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            return null;
        }
        List<String> names = jdbcTemplate.queryForList(
            "select company_name from sys_tenant where tenant_id = ? limit 1", String.class, tenantId);
        return names.isEmpty() ? null : names.get(0);
    }

    private String userName(Long userId) {
        if (userId == null) {
            return null;
        }
        List<String> names = jdbcTemplate.queryForList(
            "select coalesce(nullif(nick_name, ''), user_name) from sys_user where user_id = ? limit 1",
            String.class, userId);
        return names.isEmpty() ? null : names.get(0);
    }

    private static String maskName(String name) {
        String v = StrUtil.trimToNull(name);
        if (v == null) {
            return null;
        }
        return v.length() <= 1 ? "*" : v.charAt(0) + "**";
    }

    private static <T> TableDataInfo<T> emptyPage(PageQuery pq) {
        Page<T> page = new Page<>(pq.getPageNum() == null ? 1 : pq.getPageNum(),
            pq.getPageSize() == null ? 10 : pq.getPageSize(), 0);
        page.setRecords(new ArrayList<>());
        return TableDataInfo.build(page);
    }
}
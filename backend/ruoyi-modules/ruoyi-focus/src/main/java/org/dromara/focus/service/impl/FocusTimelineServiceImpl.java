package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.vo.FocusGuardianGrantViewVo;
import org.dromara.focus.domain.vo.FocusTimelineAuditVo;
import org.dromara.focus.domain.vo.FocusTimelineEventVo;
import org.dromara.focus.domain.vo.FocusTimelineVo;
import org.dromara.focus.mapper.ChildTimelineMapper;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusShareGrantService;
import org.dromara.focus.service.IFocusTimelineService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 儿童 360 时间轴 + 家长授权中心管理侧只读视图（F19.2 / F19.9 / AC-62 / AC-69 / T30）。
 *
 * <p>9 类事件桶：筛查 / 评估 / 辅助检查 / IEP / 训练（含数疗）/ 家庭 / 课堂（含学校）/
 * 转介（含共享与评估复用）/ 报告；覆盖 PRD 9 类与 SDD 页面 9 类关键词。
 * 跨机构挂接档案：有有效且已确认的共享授权时按授权范围读取并写访问日志；
 * 无授权时只返回「存在跨机构记录（未共享）」占位，不泄露机构名、医生名与得分。</p>
 *
 * @author aiep-focus
 */
@Service
@RequiredArgsConstructor
public class FocusTimelineServiceImpl implements IFocusTimelineService {

    private static final String MODULE = "timeline";
    private static final String SCOPE_TIMELINE = "timeline";
    private static final int MAX_EVENTS = 300;
    private static final int DEFAULT_AUDIT_LIMIT = 30;
    private static final int MAX_AUDIT_LIMIT = 100;

    private static final List<Map<String, Object>> TYPES = buildTypes();
    private static final Map<String, String> TYPE_LABELS = Map.of(
        "screen", "筛查",
        "assessment", "评估",
        "assist", "辅助检查",
        "iep", "IEP",
        "training", "训练 / 数疗",
        "family", "家庭",
        "classroom", "课堂 / 学校",
        "referral", "转介 / 共享",
        "report", "报告"
    );
    private static final Map<String, String> SUB_TYPE_LABELS = Map.ofEntries(
        Map.entry("screen", "筛查记录"),
        Map.entry("assessment", "评估"),
        Map.entry("assist", "辅助检查"),
        Map.entry("iep", "IEP / IRP"),
        Map.entry("training", "训练记录"),
        Map.entry("dtx", "数字疗法"),
        Map.entry("home_task", "家庭任务"),
        Map.entry("family_observation", "家庭观察"),
        Map.entry("family_summary", "家庭训练周摘要"),
        Map.entry("classroom", "课堂快评"),
        Map.entry("referral", "转介闭环"),
        Map.entry("share", "共享授权"),
        Map.entry("eval_ref", "评估复用"),
        Map.entry("report", "报告"),
        Map.entry("placeholder", "跨机构占位")
    );
    private static final Map<String, String> SCOPE_LABELS = Map.of(
        "1", "报告摘要",
        "2", "报告全文",
        "3", "评估",
        "4", "计划"
    );
    private static final Map<String, String> ACCESS_SCOPE_LABELS = Map.of(
        "detail", "详情查看",
        "timeline", "360 时间轴",
        "1", "报告摘要",
        "2", "报告全文",
        "3", "评估数据",
        "4", "计划数据"
    );
    private static final Map<String, String> AUDIT_ACTION_LABELS = Map.ofEntries(
        Map.entry("view_timeline", "查看 360 时间轴"),
        Map.entry("view_guardian_grants", "查看家长授权中心"),
        Map.entry("add", "新建"),
        Map.entry("edit", "编辑"),
        Map.entry("update", "更新"),
        Map.entry("delete", "删除"),
        Map.entry("query", "查询"),
        Map.entry("sign", "签署"),
        Map.entry("withdraw", "撤回"),
        Map.entry("withdraw_scope", "单项撤回"),
        Map.entry("grant", "授权"),
        Map.entry("revoke", "撤销授权"),
        Map.entry("renew", "续期"),
        Map.entry("read_cross", "跨机构访问"),
        Map.entry("view", "查看"),
        Map.entry("export", "导出"),
        Map.entry("confirm", "确认"),
        Map.entry("review", "点评 / 审核"),
        Map.entry("create", "创建")
    );

    private final ChildTimelineMapper timelineMapper;
    private final FocusChildMapper childMapper;
    private final JdbcTemplate jdbcTemplate;
    private final IFocusShareGrantService shareGrantService;
    private final AuditRecorder auditRecorder;

    // ==================== 360 时间轴 ====================

    @Override
    public FocusTimelineVo queryTimeline(Long childId, String types, String beginTime, String endTime) {
        String cur = requireTenant();
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        FocusChild child = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getId, childId).last("limit 1"));
        if (child == null) {
            throw new ServiceException("儿童不存在或无权访问", 400);
        }
        List<String> selectedTypes = normalizeTypes(types);
        Date begin = parseTime(beginTime, false);
        Date end = parseTime(endTime, true);
        if (begin != null && end != null && begin.after(end)) {
            throw new ServiceException("开始时间不能晚于结束时间", 400);
        }

        String curTenantName = tenantName(cur);
        List<FocusTimelineEventVo> own = safeTimelineQuery(cur, childId, selectedTypes, begin, end);
        for (FocusTimelineEventVo ev : own) {
            enrichEvent(ev, false, true, curTenantName);
        }

        // 跨机构挂接档案处理
        List<PeerLink> peers = loadPeerLinks(child);
        List<FocusTimelineEventVo> crossEvents = new ArrayList<>();
        List<FocusTimelineEventVo> placeholders = new ArrayList<>();
        List<Long> logGrants = new ArrayList<>();
        List<Map<String, Object>> orgSummaries = new ArrayList<>();
        int sharedOrgCount = 0;
        int unsharedOrgCount = 0;

        for (PeerLink peer : peers) {
            Map<String, Object> grant = findActiveGrant(peer.tenantId, peer.childId, cur);
            List<String> scopes = grant == null ? List.of() : parseScopes(asStr(grant.get("scopes_json")));
            if (grant != null && !scopes.isEmpty()) {
                sharedOrgCount++;
                Set<String> allowed = allowedCrossTypes(scopes);
                List<String> effective = selectedTypes.isEmpty()
                    ? new ArrayList<>(allowed)
                    : selectedTypes.stream().filter(allowed::contains).collect(Collectors.toList());
                List<FocusTimelineEventVo> peerEvents = List.of();
                if (!effective.isEmpty()) {
                    peerEvents = safeTimelineQuery(peer.tenantId, peer.childId, effective, begin, end);
                }
                String peerName = tenantName(peer.tenantId);
                for (FocusTimelineEventVo ev : peerEvents) {
                    enrichEvent(ev, true, true, peerName);
                    crossEvents.add(ev);
                }
                if (!peerEvents.isEmpty()) {
                    logGrants.add(asLong(grant.get("id")));
                }
                Map<String, Object> org = new LinkedHashMap<>();
                org.put("shared", true);
                org.put("tenantName", peerName);
                org.put("grantNo", asStr(grant.get("grant_no")));
                org.put("expireAt", asDate(grant.get("expire_at")));
                org.put("scopes", scopes);
                org.put("scopeLabels", scopes.stream().map(s -> SCOPE_LABELS.getOrDefault(s, s)).collect(Collectors.toList()));
                org.put("eventCount", peerEvents.size());
                orgSummaries.add(org);
            } else {
                unsharedOrgCount++;
                Date phTime = peer.linkedAt != null ? peer.linkedAt : new Date();
                boolean timeInRange = (begin == null || !phTime.before(begin)) && (end == null || !phTime.after(end));
                if (timeInRange && (selectedTypes.isEmpty() || selectedTypes.contains("referral"))) {
                    FocusTimelineEventVo ph = new FocusTimelineEventVo();
                    ph.setEventId("placeholder-" + peer.linkId);
                    ph.setType("referral");
                    ph.setSubType("placeholder");
                    ph.setTitle("存在跨机构记录（未共享）");
                    ph.setSummary("该跨机构挂接档案尚未获得共享授权，不展示机构、人员与得分明细");
                    ph.setStatus("unshared");
                    ph.setCrossOrg(true);
                    ph.setShared(false);
                    ph.setPlaceholder(true);
                    ph.setReadOnly(true);
                    ph.setOccurredAt(peer.linkedAt != null ? peer.linkedAt : new Date());
                    ph.setOriginTenantId(null);
                    ph.setSourceId(peer.linkId);
                    ph.setInstitutionName(null);
                    placeholders.add(ph);
                    orgSummaries.add(new LinkedHashMap<>(Map.of("shared", false)));
                }
            }
        }

        // 去重：同一 eventId 优先保留本机构事件
        Map<String, FocusTimelineEventVo> merged = new LinkedHashMap<>();
        for (FocusTimelineEventVo ev : own) {
            merged.putIfAbsent(ev.getEventId(), ev);
        }
        for (FocusTimelineEventVo ev : crossEvents) {
            merged.putIfAbsent(ev.getEventId(), ev);
        }
        for (FocusTimelineEventVo ev : placeholders) {
            merged.putIfAbsent(ev.getEventId(), ev);
        }
        List<FocusTimelineEventVo> events = new ArrayList<>(merged.values());
        events.sort(Comparator
            .comparing(FocusTimelineEventVo::getOccurredAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(FocusTimelineEventVo::getEventId, Comparator.reverseOrder()));
        boolean truncated = events.size() > MAX_EVENTS || own.size() >= MAX_EVENTS;
        if (events.size() > MAX_EVENTS) {
            events = new ArrayList<>(events.subList(0, MAX_EVENTS));
        }

        for (FocusTimelineEventVo ev : events) {
            ev.setTypeLabel(TYPE_LABELS.getOrDefault(ev.getType(), ev.getType()));
            ev.setSubTypeLabel(SUB_TYPE_LABELS.getOrDefault(ev.getSubType(), ev.getSubType()));
            ev.setStatusLabel(placeholderStatus(ev.getSubType(), ev.getStatus()));
        }

        Map<String, Integer> typeCounts = new LinkedHashMap<>();
        for (String t : TYPE_LABELS.keySet()) {
            typeCounts.put(t, 0);
        }
        for (FocusTimelineEventVo ev : events) {
            typeCounts.merge(ev.getType(), 1, Integer::sum);
        }
        int ownCount = (int) events.stream().filter(e -> !Boolean.TRUE.equals(e.getCrossOrg())).count();
        int crossOrgCount = (int) events.stream().filter(e -> Boolean.TRUE.equals(e.getCrossOrg()) && !Boolean.TRUE.equals(e.getPlaceholder())).count();
        int placeholderCount = (int) events.stream().filter(e -> Boolean.TRUE.equals(e.getPlaceholder())).count();

        FocusTimelineVo vo = new FocusTimelineVo();
        vo.setChildId(child.getId());
        vo.setChildNo(child.getChildNo());
        vo.setChildNameMask(maskName(child.getName()));
        vo.setGender(child.getGender());
        vo.setBirthDate(child.getBirthDate());
        vo.setAge(child.getBirthDate() == null ? null : Math.max(0, Period.between(child.getBirthDate(), LocalDate.now()).getYears()));
        vo.setStatus(child.getStatus());
        vo.setStatusLabel(childStatusLabel(child.getStatus()));
        vo.setConsentStatus(child.getConsentStatus());
        vo.setConsentStatusLabel(consentStatusLabel(child.getConsentStatus()));
        vo.setGlobalId(child.getGlId());
        vo.setGlobalNo(globalNoOf(child.getGlId()));
        vo.setIndexLinked(child.getGlId() != null && vo.getGlobalNo() != null);
        vo.setTypes(TYPES);
        vo.setSelectedTypes(selectedTypes);
        vo.setBeginTime(begin);
        vo.setEndTime(end);
        vo.setEvents(events);
        vo.setTypeCounts(typeCounts);
        vo.setTotal(events.size());
        vo.setOwnCount(ownCount);
        vo.setCrossOrgCount(crossOrgCount);
        vo.setPlaceholderCount(placeholderCount);
        vo.setTruncated(truncated);
        vo.setGeneratedAt(new Date());

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("linkedOrgCount", peers.size());
        summary.put("sharedOrgCount", sharedOrgCount);
        summary.put("unsharedOrgCount", unsharedOrgCount);
        summary.put("orgs", orgSummaries);
        vo.setCrossOrgSummary(summary);

        // 已授权跨机构访问留痕（每个授权一次访问日志）
        for (Long grantId : logGrants.stream().distinct().collect(Collectors.toList())) {
            try {
                shareGrantService.recordAccess(grantId, SCOPE_TIMELINE, "查看儿童 360 时间轴跨机构共享数据");
            } catch (Exception ignore) {
                // 留痕失败不影响只读查询，审计日志仍会记录本次查看
            }
        }
        try {
            Map<String, Object> auditAfter = new LinkedHashMap<>();
            auditAfter.put("childId", String.valueOf(childId));
            auditAfter.put("types", selectedTypes);
            auditAfter.put("total", vo.getTotal());
            auditAfter.put("crossOrg", summary);
            auditRecorder.record(cur, MODULE, "view_timeline", "child", String.valueOf(childId),
                "儿童360时间轴", null, JSONUtil.toJsonStr(auditAfter), "1", null);
        } catch (Exception ignore) {
            // 审计写入不影响查询
        }
        return vo;
    }

    // ==================== 审计摘要 ====================

    @Override
    public Map<String, Object> queryChildAudit(Long childId, Integer limit) {
        String cur = requireTenant();
        FocusChild child = requireChild(childId);
        int lim = limit == null ? DEFAULT_AUDIT_LIMIT : Math.max(1, Math.min(MAX_AUDIT_LIMIT, limit));

        Set<Long> grantIds = new LinkedHashSet<>(jdbcTemplate.queryForList(
            "select id from focus_data_share_grant where child_id = ? and del_flag = '0'", Long.class, childId));
        List<PeerLink> peers = loadPeerLinks(child);
        for (PeerLink peer : peers) {
            grantIds.addAll(jdbcTemplate.queryForList(
                "select id from focus_data_share_grant where child_id = ? and from_tenant_id = ? and to_tenant_id = ? and del_flag = '0'",
                Long.class, peer.childId, peer.tenantId, cur));
        }

        List<FocusTimelineAuditVo> accessItems = new ArrayList<>();
        if (!grantIds.isEmpty()) {
            String placeholders = grantIds.stream().map(x -> "?").collect(Collectors.joining(","));
            List<Object> args = new ArrayList<>();
            args.addAll(grantIds);
            args.add(lim);
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select l.id, l.grant_id, l.to_tenant_id, l.user_id, l.scope_key, l.access_time, l.access_desc, "
                    + "u.user_name, g.grant_no, g.from_tenant_id "
                    + "from focus_data_access_log l "
                    + "left join focus_data_share_grant g on g.id = l.grant_id "
                    + "left join sys_user u on u.user_id = l.user_id "
                    + "where l.grant_id in (" + placeholders + ") and l.del_flag = '0' "
                    + "order by l.access_time desc, l.id desc limit ?", args.toArray());
            for (Map<String, Object> r : rows) {
                FocusTimelineAuditVo item = new FocusTimelineAuditVo();
                item.setId("access-" + asLong(r.get("id")));
                item.setSource("access");
                item.setModule("share");
                item.setAction("read_cross");
                item.setActionLabel("跨机构共享数据访问");
                item.setOperatorMask(maskName(asStr(r.get("user_name"))));
                item.setObjType("share_grant");
                item.setObjName(StrUtil.blankToDefault(asStr(r.get("grant_no")), "共享授权"));
                String scopeKey = asStr(r.get("scope_key"));
                String scopeLabel = ACCESS_SCOPE_LABELS.getOrDefault(scopeKey, StrUtil.blankToDefault(scopeKey, "共享数据"));
                String org = tenantName(asStr(r.get("from_tenant_id")));
                String desc = asStr(r.get("access_desc"));
                item.setSummary("访问范围：" + scopeLabel + (StrUtil.isNotBlank(org) ? "；来源机构：" + org : "")
                    + (StrUtil.isNotBlank(desc) ? "；" + desc : ""));
                item.setResult("1");
                item.setOpTime(asDate(r.get("access_time")));
                accessItems.add(item);
            }
        }

        List<FocusTimelineAuditVo> auditItems = new ArrayList<>();
        String likeId = "%" + childId + "%";
        String likeNo = StrUtil.isBlank(child.getChildNo()) ? likeId : "%" + child.getChildNo() + "%";
        List<Map<String, Object>> logs = jdbcTemplate.queryForList(
            "select id, module, action, obj_type, obj_id, obj_name, user_name, result, error_msg, reason, op_time "
                + "from focus_audit_log where tenant_id = ? and (obj_id = ? or obj_name like ? or after_json like ? or before_json like ?) "
                + "order by op_time desc, id desc limit ?",
            cur, String.valueOf(childId), likeNo, likeId, likeId, lim);
        for (Map<String, Object> r : logs) {
            FocusTimelineAuditVo item = new FocusTimelineAuditVo();
            item.setId("audit-" + asLong(r.get("id")));
            item.setSource("audit");
            item.setModule(asStr(r.get("module")));
            String action = asStr(r.get("action"));
            item.setAction(action);
            item.setActionLabel(AUDIT_ACTION_LABELS.getOrDefault(action, StrUtil.blankToDefault(action, "操作")));
            item.setOperatorMask(maskName(asStr(r.get("user_name"))));
            item.setObjType(asStr(r.get("obj_type")));
            item.setObjName(asStr(r.get("obj_name")));
            StringBuilder sb = new StringBuilder(StrUtil.blankToDefault(asStr(r.get("obj_name")), "业务操作"));
            if (StrUtil.isNotBlank(asStr(r.get("reason")))) {
                sb.append("；原因：").append(asStr(r.get("reason")));
            }
            if (StrUtil.isNotBlank(asStr(r.get("error_msg")))) {
                sb.append("；").append(asStr(r.get("error_msg")));
            }
            item.setSummary(StrUtil.subPre(sb.toString(), 200));
            item.setResult(StrUtil.blankToDefault(asStr(r.get("result")), "1"));
            item.setOpTime(asDate(r.get("op_time")));
            auditItems.add(item);
        }

        List<FocusTimelineAuditVo> merged = new ArrayList<>();
        merged.addAll(auditItems);
        merged.addAll(accessItems);
        merged.sort(Comparator.comparing(FocusTimelineAuditVo::getOpTime, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(FocusTimelineAuditVo::getId, Comparator.reverseOrder()));
        if (merged.size() > lim) {
            merged = new ArrayList<>(merged.subList(0, lim));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("childId", childId);
        out.put("childNo", child.getChildNo());
        out.put("childNameMask", maskName(child.getName()));
        out.put("total", merged.size());
        out.put("auditCount", auditItems.size());
        out.put("accessCount", accessItems.size());
        out.put("items", merged);
        return out;
    }

    // ==================== 家长授权中心（管理侧只读） ====================

    @Override
    public FocusGuardianGrantViewVo queryGuardianGrants(Long childId) {
        String cur = requireTenant();
        FocusChild child = requireChild(childId);
        Date now = new Date();

        Set<Long> grantIds = new LinkedHashSet<>(jdbcTemplate.queryForList(
            "select id from focus_data_share_grant where child_id = ? and del_flag = '0'", Long.class, childId));
        List<PeerLink> peers = loadPeerLinks(child);
        for (PeerLink peer : peers) {
            grantIds.addAll(jdbcTemplate.queryForList(
                "select id from focus_data_share_grant where child_id = ? and from_tenant_id = ? and to_tenant_id = ? and del_flag = '0'",
                Long.class, peer.childId, peer.tenantId, cur));
        }

        List<Map<String, Object>> grantRows = new ArrayList<>();
        if (!grantIds.isEmpty()) {
            String placeholders = grantIds.stream().map(x -> "?").collect(Collectors.joining(","));
            grantRows = jdbcTemplate.queryForList(
                "select id, grant_no, child_id, from_tenant_id, to_tenant_id, scopes_json, share_days, start_time, expire_at, "
                    + "purpose, status, parent_guardian_id, receiver_confirmed_by, receiver_confirmed_at, renew_count, "
                    + "last_renew_at, revoked_by, revoke_reason, create_time "
                    + "from focus_data_share_grant where id in (" + placeholders + ") and del_flag = '0' "
                    + "order by create_time desc, id desc", grantIds.toArray());
        }

        // 访问日志按授权聚合
        Map<Long, List<FocusGuardianGrantViewVo.AccessItem>> accessByGrant = new LinkedHashMap<>();
        if (!grantIds.isEmpty()) {
            String placeholders = grantIds.stream().map(x -> "?").collect(Collectors.joining(","));
            List<Map<String, Object>> logs = jdbcTemplate.queryForList(
                "select l.id, l.grant_id, l.to_tenant_id, l.user_id, l.scope_key, l.access_time, l.access_desc, u.user_name "
                    + "from focus_data_access_log l left join sys_user u on u.user_id = l.user_id "
                    + "where l.grant_id in (" + placeholders + ") and l.del_flag = '0' "
                    + "order by l.access_time desc, l.id desc", grantIds.toArray());
            for (Map<String, Object> r : logs) {
                Long gid = asLong(r.get("grant_id"));
                FocusGuardianGrantViewVo.AccessItem ai = new FocusGuardianGrantViewVo.AccessItem();
                ai.setAccessTime(asDate(r.get("access_time")));
                ai.setAccessorMask(maskName(asStr(r.get("user_name"))));
                String sk = asStr(r.get("scope_key"));
                ai.setScopeKey(sk);
                ai.setScopeLabel(ACCESS_SCOPE_LABELS.getOrDefault(sk, StrUtil.blankToDefault(sk, "共享数据")));
                ai.setAccessDesc(asStr(r.get("access_desc")));
                ai.setToTenantId(asStr(r.get("to_tenant_id")));
                ai.setToTenantName(tenantName(asStr(r.get("to_tenant_id"))));
                accessByGrant.computeIfAbsent(gid, k -> new ArrayList<>()).add(ai);
            }
        }

        List<FocusGuardianGrantViewVo.GrantItem> grants = new ArrayList<>();
        List<FocusGuardianGrantViewVo.TrailItem> trails = new ArrayList<>();
        int activeCount = 0;
        int revokedCount = 0;
        int expiredCount = 0;

        for (Map<String, Object> r : grantRows) {
            Long gid = asLong(r.get("id"));
            String rawStatus = asStr(r.get("status"));
            Date expireAt = asDate(r.get("expire_at"));
            String effectiveStatus = rawStatus;
            if ("1".equals(rawStatus) && expireAt != null && expireAt.before(now)) {
                effectiveStatus = "3";
            }
            FocusGuardianGrantViewVo.GrantItem gi = new FocusGuardianGrantViewVo.GrantItem();
            gi.setId(gid);
            gi.setGrantNo(asStr(r.get("grant_no")));
            String fromTenantId = asStr(r.get("from_tenant_id"));
            String toTenantId = asStr(r.get("to_tenant_id"));
            gi.setDirection(cur.equals(fromTenantId) ? "out" : "in");
            gi.setDirectionLabel("out".equals(gi.getDirection()) ? "本机构档案对外授权" : "本机构接收跨机构共享");
            gi.setFromTenantId(fromTenantId);
            gi.setToTenantId(toTenantId);
            gi.setFromTenantName(tenantName(fromTenantId));
            gi.setToTenantName(tenantName(toTenantId));
            List<String> scopes = parseScopes(asStr(r.get("scopes_json")));
            gi.setScopesJson(asStr(r.get("scopes_json")));
            gi.setScopeKeys(scopes);
            gi.setScopeLabels(scopes.stream().map(s -> SCOPE_LABELS.getOrDefault(s, s)).collect(Collectors.toList()));
            gi.setStartTime(asDate(r.get("start_time")));
            gi.setExpireAt(expireAt);
            long remain = 0;
            if ("1".equals(effectiveStatus) && expireAt != null) {
                remain = Math.max(0, (long) Math.ceil((expireAt.getTime() - now.getTime()) / 86400000.0));
            }
            gi.setRemainingDays((int) remain);
            gi.setStatus(effectiveStatus);
            gi.setStatusLabel("1".equals(effectiveStatus) ? "有效" : "2".equals(effectiveStatus) ? "已撤销" : "3".equals(effectiveStatus) ? "已过期" : effectiveStatus);
            gi.setPurpose(asStr(r.get("purpose")));
            Date confirmedAt = asDate(r.get("receiver_confirmed_at"));
            gi.setReceiverConfirmed(confirmedAt != null);
            gi.setReceiverConfirmedAt(confirmedAt);
            gi.setCreatedAt(asDate(r.get("create_time")));
            if ("2".equals(effectiveStatus) || asStr(r.get("revoked_by")) != null || StrUtil.isNotBlank(asStr(r.get("revoke_reason")))) {
                // 旧数据可能仅在撤销时写 revoke_reason/revoked_by，未单存 revoked_at 时用 create_time 之后的最后一个时间近似
                gi.setRevokedAt(asDate(r.get("last_renew_at")) != null ? asDate(r.get("last_renew_at")) : asDate(r.get("create_time")));
            }
            gi.setRevokeReason(asStr(r.get("revoke_reason")));
            gi.setRenewCount(r.get("renew_count") == null ? 0 : ((Number) r.get("renew_count")).intValue());
            gi.setLastRenewAt(asDate(r.get("last_renew_at")));

            List<FocusGuardianGrantViewVo.AccessItem> logs = accessByGrant.getOrDefault(gid, List.of());
            gi.setAccessCount(logs.size());
            gi.setRecentAccesses(logs.size() > 5 ? new ArrayList<>(logs.subList(0, 5)) : logs);
            if (!logs.isEmpty()) {
                FocusGuardianGrantViewVo.AccessItem last = logs.get(0);
                gi.setLastAccessAt(last.getAccessTime());
                gi.setLastAccessorMask(last.getAccessorMask());
                gi.setLastAccessScopeKey(last.getScopeKey());
                gi.setLastAccessScopeLabel(last.getScopeLabel());
            }
            grants.add(gi);

            if ("1".equals(effectiveStatus)) {
                activeCount++;
            } else if ("2".equals(effectiveStatus)) {
                revokedCount++;
            } else {
                expiredCount++;
            }

            // 留痕
            FocusGuardianGrantViewVo.TrailItem t = new FocusGuardianGrantViewVo.TrailItem();
            t.setTime(gi.getCreatedAt());
            t.setAction("grant");
            t.setActionLabel("发起共享授权");
            t.setActorMask("家长");
            t.setGrantNo(gi.getGrantNo());
            Object sd = r.get("share_days");
            String shareDaysText = sd instanceof Number ? ((Number) sd).intValue() + " 天" : (sd == null ? "—" : sd + " 天");
            t.setDetail("共享范围：" + String.join("、", gi.getScopeLabels()) + "；期限 " + shareDaysText
                + "；用途：" + StrUtil.blankToDefault(gi.getPurpose(), "—"));
            if (t.getTime() != null) {
                trails.add(t);
            }
            if (confirmedAt != null) {
                FocusGuardianGrantViewVo.TrailItem tc = new FocusGuardianGrantViewVo.TrailItem();
                tc.setTime(confirmedAt);
                tc.setAction("confirm");
                tc.setActionLabel("接收方确认接收");
                tc.setActorMask(userNameMask(asLong(r.get("receiver_confirmed_by"))));
                tc.setGrantNo(gi.getGrantNo());
                tc.setDetail("确认接收后开始计时，有效期至 " + fmtDate(expireAt));
                trails.add(tc);
            }
            if (gi.getRenewCount() != null && gi.getRenewCount() > 0) {
                FocusGuardianGrantViewVo.TrailItem tr = new FocusGuardianGrantViewVo.TrailItem();
                tr.setTime(gi.getLastRenewAt() != null ? gi.getLastRenewAt() : gi.getCreatedAt());
                tr.setAction("renew");
                tr.setActionLabel("家长续期");
                tr.setActorMask("家长");
                tr.setGrantNo(gi.getGrantNo());
                tr.setDetail("累计续期 " + gi.getRenewCount() + " 次，当前到期时间 " + fmtDate(expireAt));
                if (tr.getTime() != null) {
                    trails.add(tr);
                }
            }
            if ("2".equals(effectiveStatus)) {
                FocusGuardianGrantViewVo.TrailItem tv = new FocusGuardianGrantViewVo.TrailItem();
                tv.setTime(gi.getRevokedAt());
                tv.setAction("revoke");
                tv.setActionLabel("授权已撤回");
                tv.setActorMask(StrUtil.isNotBlank(gi.getRevokeReason()) ? "家长 / 监护人" : "系统");
                tv.setGrantNo(gi.getGrantNo());
                tv.setDetail("撤回原因：" + StrUtil.blankToDefault(gi.getRevokeReason(), "未填写"));
                if (tv.getTime() != null) {
                    trails.add(tv);
                }
            } else if ("3".equals(effectiveStatus)) {
                FocusGuardianGrantViewVo.TrailItem te = new FocusGuardianGrantViewVo.TrailItem();
                te.setTime(expireAt);
                te.setAction("expire");
                te.setActionLabel("授权到期");
                te.setActorMask("系统");
                te.setGrantNo(gi.getGrantNo());
                te.setDetail("授权到期自动失效，跨机构访问同步关闭");
                if (te.getTime() != null) {
                    trails.add(te);
                }
            }
        }
        trails.sort(Comparator.comparing(FocusGuardianGrantViewVo.TrailItem::getTime, Comparator.nullsLast(Comparator.reverseOrder())));

        FocusGuardianGrantViewVo vo = new FocusGuardianGrantViewVo();
        vo.setChildId(child.getId());
        vo.setChildNo(child.getChildNo());
        vo.setChildNameMask(maskName(child.getName()));
        vo.setGeneratedAt(now);
        vo.setTotal(grants.size());
        vo.setActiveCount(activeCount);
        vo.setRevokedCount(revokedCount);
        vo.setExpiredCount(expiredCount);
        vo.setGrants(grants);
        vo.setTrails(trails.size() > 60 ? new ArrayList<>(trails.subList(0, 60)) : trails);
        try {
            auditRecorder.record(cur, MODULE, "view_guardian_grants", "child", String.valueOf(childId),
                "家长授权中心（管理侧只读）", null,
                JSONUtil.toJsonStr(Map.of("childId", String.valueOf(childId), "total", grants.size(), "active", activeCount)),
                "1", null);
        } catch (Exception ignore) {
            // 审计失败不影响查询
        }
        return vo;
    }

    // ==================== 内部工具 ====================

    private List<FocusTimelineEventVo> safeTimelineQuery(String tenantId, Long childId, List<String> types,
                                                         Date begin, Date end) {
        try {
            List<FocusTimelineEventVo> rows = TenantHelper.ignore(() -> timelineMapper.selectTimelineEvents(
                tenantId, childId, types == null || types.isEmpty() ? null : types, begin, end, MAX_EVENTS));
            return rows == null ? new ArrayList<>() : new ArrayList<>(rows);
        } catch (Exception e) {
            throw new ServiceException("时间轴查询失败：" + e.getMessage(), 500);
        }
    }

    private void enrichEvent(FocusTimelineEventVo ev, boolean crossOrg, boolean shared, String institutionName) {
        ev.setCrossOrg(crossOrg);
        ev.setShared(shared);
        ev.setPlaceholder(false);
        ev.setInstitutionName(institutionName);
        ev.setTargetType(ev.getSubType());
        ev.setReadOnly(Boolean.TRUE);
        ev.setTargetPath(null);
        if (!crossOrg) {
            switch (StrUtil.blankToDefault(ev.getSubType(), "")) {
                case "assessment" -> {
                    ev.setTargetPath("/focus/assessment/detail?id=" + ev.getSourceId());
                    ev.setReadOnly(false);
                }
                case "iep" -> {
                    ev.setTargetPath("/focus/plan/detail?id=" + ev.getSourceId());
                    ev.setReadOnly(false);
                }
                case "training" -> {
                    ev.setTargetPath("/focus/train/session");
                    ev.setReadOnly(false);
                }
                case "report" -> {
                    ev.setTargetPath("/focus/report/detail?id=" + ev.getSourceId());
                    ev.setReadOnly(false);
                }
                case "referral" -> {
                    ev.setTargetPath("/lifecycle/loop-detail/" + ev.getSourceId());
                    ev.setReadOnly(false);
                }
                case "share", "eval_ref" -> {
                    ev.setTargetPath("/lifecycle/share");
                    ev.setReadOnly(false);
                }
                default -> {
                    // screen / assist / dtx / family / classroom 尚无独立详情页，走只读摘要
                }
            }
        }
    }

    private List<String> normalizeTypes(String raw) {
        if (StrUtil.isBlank(raw)) {
            return List.of();
        }
        Map<String, String> alias = new LinkedHashMap<>();
        for (Map<String, Object> t : TYPES) {
            String type = String.valueOf(t.get("type"));
            alias.put(type, type);
            String label = String.valueOf(t.get("label"));
            alias.put(label, type);
            alias.put(label.toLowerCase(Locale.ROOT), type);
            @SuppressWarnings("unchecked")
            List<String> aliases = (List<String>) t.get("aliases");
            for (String a : aliases) {
                alias.put(a.toLowerCase(Locale.ROOT), type);
                alias.put(a, type);
            }
        }
        Set<String> out = new LinkedHashSet<>();
        for (String part : raw.split("[,，]+")) {
            String key = part.trim();
            if (key.isEmpty()) {
                continue;
            }
            String type = alias.get(key.toLowerCase(Locale.ROOT));
            if (type == null) {
                type = alias.get(key);
            }
            if (type == null) {
                throw new ServiceException("不支持的事件类型：" + key, 400);
            }
            out.add(type);
        }
        return new ArrayList<>(out);
    }

    private static List<Map<String, Object>> buildTypes() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(type("screen", "筛查", List.of("screening", "早期筛查", "筛查记录"), "筛查记录与分析"));
        list.add(type("assessment", "评估", List.of("assess", "assessment_record", "评估记录", "复评"), "量表评估与复评"));
        list.add(type("assist", "辅助检查", List.of("exam", "辅助", "检查"), "辅助检查采集与解读"));
        list.add(type("iep", "IEP", List.of("plan", "irp", "计划", "个别化计划"), "IEP / IRP 计划与版本"));
        list.add(type("training", "训练 / 数疗", List.of("train", "dtx", "training_session", "训练记录", "数字疗法", "数疗", "处方"), "训练记录与数字疗法场次"));
        list.add(type("family", "家庭", List.of("home", "home_task", "family_observation", "家庭任务", "家庭观察", "居家"), "家庭任务与家庭观察"));
        list.add(type("classroom", "课堂 / 学校", List.of("school", "inclusive", "classroom_observation", "课堂快评", "课堂观察", "学校", "融合教育"), "课堂快评与学校观察"));
        list.add(type("referral", "转介 / 共享", List.of("share", "crossOrg", "referral_loop", "eval_ref", "转介", "转介闭环", "共享", "共享授权", "评估复用"), "转介闭环、共享授权与评估复用"));
        list.add(type("report", "报告", List.of("reports", "阶段报告", "结案报告", "评估报告", "家长版报告"), "阶段 / 结案 / 评估 / 家长版报告"));
        return list;
    }

    private static Map<String, Object> type(String type, String label, List<String> aliases, String desc) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("label", label);
        m.put("aliases", aliases);
        m.put("description", desc);
        return m;
    }

    private Date parseTime(String raw, boolean endOfDay) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String s = raw.trim();
        try {
            if (s.length() <= 10) {
                LocalDate d = LocalDate.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                LocalDateTime dt = endOfDay ? d.atTime(LocalTime.of(23, 59, 59)) : d.atStartOfDay();
                return Date.from(dt.atZone(ZoneId.systemDefault()).toInstant());
            }
            String norm = s.replace('T', ' ');
            if (norm.length() == 16) {
                norm = norm + ":00";
            }
            LocalDateTime dt = LocalDateTime.parse(norm, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return Date.from(dt.atZone(ZoneId.systemDefault()).toInstant());
        } catch (DateTimeParseException e) {
            throw new ServiceException("时间格式不正确，应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss：" + raw, 400);
        }
    }

    private FocusChild requireChild(Long childId) {
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        FocusChild child = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getId, childId).last("limit 1"));
        if (child == null) {
            throw new ServiceException("儿童不存在或无权访问", 400);
        }
        return child;
    }

    private String requireTenant() {
        String t = currentTenant();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return t;
    }

    private String currentTenant() {
        try {
            return TenantHelper.getTenantId();
        } catch (Exception e) {
            return null;
        }
    }

    private String globalNoOf(Long glId) {
        if (glId == null) {
            return null;
        }
        List<String> nos = jdbcTemplate.queryForList(
            "select global_no from focus_child_global_index where id = ? limit 1", String.class, glId);
        return nos.isEmpty() ? null : nos.get(0);
    }

    private Set<String> allowedCrossTypes(List<String> scopes) {
        Set<String> allowed = new LinkedHashSet<>();
        if (scopes.contains("1") || scopes.contains("2")) {
            allowed.add("report");
        }
        if (scopes.contains("3")) {
            allowed.add("screen");
            allowed.add("assessment");
            allowed.add("assist");
        }
        if (scopes.contains("4")) {
            allowed.add("iep");
            allowed.add("training");
            allowed.add("family");
            allowed.add("classroom");
        }
        if (!scopes.isEmpty()) {
            allowed.add("referral");
        }
        return allowed;
    }

    private List<String> parseScopes(String json) {
        if (StrUtil.isBlank(json)) {
            return List.of();
        }
        try {
            JSONArray arr = JSONUtil.parseArray(json);
            List<String> out = new ArrayList<>();
            for (Object o : arr) {
                if (o != null && StrUtil.isNotBlank(String.valueOf(o))) {
                    out.add(String.valueOf(o));
                }
            }
            return out;
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<PeerLink> loadPeerLinks(FocusChild child) {
        List<PeerLink> peers = new ArrayList<>();
        if (child.getGlId() == null) {
            return peers;
        }
        String cur = currentTenant();
        List<Map<String, Object>> links = jdbcTemplate.queryForList(
            "select id, tenant_id, child_id, linked_at from focus_child_index_link "
                + "where global_id = ? and link_status = '1' and del_flag = '0' and child_id <> ? order by id",
            child.getGlId(), child.getId());
        for (Map<String, Object> l : links) {
            String peerTenant = asStr(l.get("tenant_id"));
            Long peerChildId = asLong(l.get("child_id"));
            if (peerChildId == null || StrUtil.isBlank(peerTenant) || peerTenant.equals(cur)) {
                continue;
            }
            List<Map<String, Object>> pc = jdbcTemplate.queryForList(
                "select id, del_flag from focus_child where id = ? and tenant_id = ? limit 1", peerChildId, peerTenant);
            if (pc.isEmpty() || "1".equals(asStr(pc.get(0).get("del_flag")))) {
                continue;
            }
            PeerLink p = new PeerLink();
            p.linkId = asLong(l.get("id"));
            p.tenantId = peerTenant;
            p.childId = peerChildId;
            p.linkedAt = asDate(l.get("linked_at"));
            peers.add(p);
        }
        return peers;
    }

    private Map<String, Object> findActiveGrant(String fromTenant, Long peerChildId, String toTenant) {
        List<Map<String, Object>> gs = jdbcTemplate.queryForList(
            "select id, grant_no, scopes_json, expire_at, receiver_confirmed_at from focus_data_share_grant "
                + "where child_id = ? and from_tenant_id = ? and to_tenant_id = ? and status = '1' "
                + "and receiver_confirmed_at is not null and expire_at > now() and del_flag = '0' "
                + "order by expire_at desc, id desc limit 1",
            peerChildId, fromTenant, toTenant);
        return gs.isEmpty() ? null : gs.get(0);
    }

    private String tenantName(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            return null;
        }
        try {
            List<String> names = jdbcTemplate.queryForList(
                "select company_name from sys_tenant where tenant_id = ? limit 1", String.class, tenantId);
            if (!names.isEmpty() && StrUtil.isNotBlank(names.get(0))) {
                return names.get(0);
            }
        } catch (Exception ignore) {
            // ignore
        }
        return tenantId;
    }

    private String userNameMask(Long userId) {
        if (userId == null) {
            return "家长";
        }
        try {
            List<String> names = jdbcTemplate.queryForList(
                "select user_name from sys_user where user_id = ? limit 1", String.class, userId);
            if (!names.isEmpty() && StrUtil.isNotBlank(names.get(0))) {
                return maskName(names.get(0));
            }
        } catch (Exception ignore) {
            // ignore
        }
        return "用户**";
    }

    private static String maskName(String name) {
        String v = StrUtil.trimToNull(name);
        if (v == null) {
            return null;
        }
        return v.length() <= 1 ? "*" : v.charAt(0) + "**";
    }

    private static String fmtDate(Date d) {
        if (d == null) {
            return "—";
        }
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(d);
    }

    private static String childStatusLabel(String s) {
        return switch (s == null ? "" : s) {
            case "1" -> "在训";
            case "2" -> "暂停";
            case "3" -> "结案";
            case "4" -> "归档";
            case "0" -> "作废";
            default -> s;
        };
    }

    private static String consentStatusLabel(String s) {
        return switch (s == null ? "" : s) {
            case "0" -> "未签署";
            case "1" -> "有效";
            case "2" -> "已过期";
            case "3" -> "已撤回";
            default -> s;
        };
    }

    private static String placeholderStatus(String subType, String status) {
        String s = status == null ? "" : status;
        if ("screen".equals(subType)) {
            return switch (s) {
                case "0" -> "待分析";
                case "1" -> "分析中";
                case "2" -> "已完成";
                case "3" -> "分析失败";
                case "4" -> "已作废";
                default -> s;
            };
        }
        if ("assessment".equals(subType)) {
            return switch (s) {
                case "0" -> "待开始";
                case "1" -> "评估中";
                case "2" -> "待提交";
                case "3" -> "已完成";
                case "4" -> "已作废";
                default -> s;
            };
        }
        if ("assist".equals(subType)) {
            return switch (s) {
                case "0" -> "待采集";
                case "1" -> "采集中";
                case "2" -> "待解读";
                case "3" -> "已确认";
                case "4" -> "已作废";
                default -> s;
            };
        }
        if ("iep".equals(subType)) {
            return switch (s) {
                case "0" -> "草稿";
                case "1" -> "待审议";
                case "2" -> "待签字";
                case "3" -> "已生效";
                case "4" -> "执行中";
                case "5" -> "待复评";
                case "6" -> "已结案";
                case "7" -> "已修订";
                default -> s;
            };
        }
        if ("training".equals(subType)) {
            return switch (s) {
                case "0" -> "待开始";
                case "1" -> "进行中";
                case "2" -> "已完成";
                case "3" -> "已中断";
                default -> s;
            };
        }
        if ("dtx".equals(subType)) {
            return switch (s) {
                case "0" -> "进行中";
                case "2" -> "已完成";
                default -> s;
            };
        }
        if ("home_task".equals(subType)) {
            return switch (s) {
                case "0" -> "待打卡";
                case "1" -> "待点评";
                case "2" -> "已点评";
                case "3" -> "已过期";
                case "4" -> "已关闭";
                default -> s;
            };
        }
        if ("family_summary".equals(subType)) {
            return "本周已完成";
        }
        if ("family_observation".equals(subType)) {
            return switch (s) {
                case "0" -> "草稿";
                case "1" -> "待审核";
                case "2" -> "已审核";
                case "4" -> "已关闭";
                default -> s;
            };
        }
        if ("classroom".equals(subType)) {
            return switch (s) {
                case "0" -> "待提交";
                case "1" -> "待审核";
                case "2" -> "已确认";
                case "3" -> "已退回";
                default -> s;
            };
        }
        if ("referral".equals(subType)) {
            return switch (s) {
                case "0" -> "草稿";
                case "1" -> "待家长确认";
                case "2" -> "待接收";
                case "3" -> "已接案";
                case "4" -> "服务中";
                case "5" -> "已完成";
                case "6" -> "已关闭";
                default -> s;
            };
        }
        if ("share".equals(subType)) {
            return switch (s) {
                case "1" -> "有效";
                case "2" -> "已撤销";
                case "3" -> "已过期";
                default -> s;
            };
        }
        if ("eval_ref".equals(subType)) {
            return switch (s) {
                case "1" -> "有效";
                case "2" -> "已失效";
                default -> s;
            };
        }
        if ("report".equals(subType)) {
            return switch (s) {
                case "0" -> "草稿";
                case "1" -> "待审核";
                case "2" -> "已签发";
                case "3" -> "已作废";
                default -> s;
            };
        }
        if ("placeholder".equals(subType)) {
            return "未共享";
        }
        return s;
    }

    private static Long asLong(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.valueOf(String.valueOf(v));
        } catch (Exception e) {
            return null;
        }
    }

    private static String asStr(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private static Date asDate(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Date d) {
            return d;
        }
        if (v instanceof LocalDateTime ldt) {
            return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
        }
        try {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(String.valueOf(v));
        } catch (Exception e) {
            return null;
        }
    }

    private static class PeerLink {
        Long linkId;
        String tenantId;
        Long childId;
        Date linkedAt;
    }
}
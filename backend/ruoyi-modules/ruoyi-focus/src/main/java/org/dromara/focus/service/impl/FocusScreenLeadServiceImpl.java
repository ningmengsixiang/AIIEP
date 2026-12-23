package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusScreenLeadService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 机构筛查线索全流程（租户隔离；跨租户源报告仅在有有效共享授权时返回）。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusScreenLeadServiceImpl implements IFocusScreenLeadService {

    private static final Map<String, String> STATUS = Map.of(
        "0", "待联系", "1", "已预约", "2", "已到店", "3", "已评估", "4", "已关闭");
    private static final Map<String, String> CLOSED_REASON = Map.of(
        "1", "重复线索", "2", "无意向", "3", "已流失", "4", "超时未跟进", "5", "其他");
    private static final Map<String, String> SOURCE = Map.of("1", "筛查转介", "2", "机构转介", "3", "手动录入", "4", "活动");

    private final JdbcTemplate jdbcTemplate;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createLeadFromReferral(Map<String, Object> referral, Map<String, Object> screenRecord, Long grantId) {
        String toTenant = str(referral.get("to_tenant_id"));
        Long id = IdGeneratorUtil.nextLongId();
        String leadNo = TenantHelper.dynamic(toTenant, () -> bizNoGenerator.nextScreenLeadNo());
        Long owner = autoAssign(toTenant, null);
        Date now = new Date();
        jdbcTemplate.update("insert into focus_screen_lead (id, tenant_id, lead_no, screen_id, child_name, guardian_phone_enc, "
                + "guardian_phone_hash, source, owner_user_id, status, last_follow_at, data_source, del_flag, create_by, create_time, update_time) "
                + "values (?, ?, ?, ?, ?, ?, ?, '1', ?, '0', ?, '1', '0', ?, ?, ?)",
            id, toTenant, leadNo, screenRecord.get("id"), screenRecord.get("temp_child_name_enc"),
            screenRecord.get("temp_guardian_phone_enc"), screenRecord.get("temp_guardian_phone_hash"), owner, now,
            referral.get("parent_guardian_id"), now, now);
        auditRecorder.record(toTenant, "screenLead", "create", "screen_lead", String.valueOf(id), leadNo, null,
            StringUtilJson.of("source", "1", "screenId", screenRecord.get("id"), "ownerUserId", owner, "status", "0", "grantId", grantId),
            "1", null, "家长确认筛查转介后自动生成机构线索并分配负责人");
        return id;
    }

    @Override
    public TableDataInfo<Map<String, Object>> page(Map<String, Object> query, PageQuery pageQuery) {
        String tenantId = currentTenant();
        Map<String, Object> q = query == null ? Map.of() : query;
        StringBuilder where = new StringBuilder(" where l.tenant_id = ? and l.del_flag = '0'");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        String status = StrUtil.trimToNull(str(q.get("status")));
        if (status != null) {
            where.append(" and l.status = ?");
            args.add(status);
        }
        String source = StrUtil.trimToNull(str(q.get("source")));
        if (source != null) {
            where.append(" and l.source = ?");
            args.add(source);
        }
        Long owner = longObj(q.get("ownerUserId"));
        if (owner != null) {
            where.append(" and l.owner_user_id = ?");
            args.add(owner);
        }
        String keyword = StrUtil.trimToNull(str(q.get("keyword")));
        if (keyword != null) {
            where.append(" and (l.lead_no like ? or l.child_name like ?)");
            args.add("%" + keyword + "%");
            args.add("%" + keyword + "%");
        }
        String beginDate = StrUtil.trimToNull(str(q.get("beginDate")));
        if (beginDate != null && beginDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
            where.append(" and l.create_time >= ?");
            args.add(beginDate + " 00:00:00");
        }
        String endDate = StrUtil.trimToNull(str(q.get("endDate")));
        if (endDate != null && endDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
            where.append(" and l.create_time < date_add(?, interval 1 day)");
            args.add(endDate);
        }
        Integer total = jdbcTemplate.queryForObject("select count(*) from focus_screen_lead l" + where, Integer.class, args.toArray());
        long current = pageQuery == null || pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum();
        long size = pageQuery == null || pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize();
        if (current < 1) current = 1;
        if (size < 1 || size > 500) size = 10;
        List<Object> qargs = new ArrayList<>(args);
        qargs.add((current - 1) * size);
        qargs.add(size);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select l.*, u.nick_name as owner_name, u.user_name as owner_username from focus_screen_lead l "
                + "left join sys_user u on u.user_id = l.owner_user_id" + where + " order by l.create_time desc, l.id desc limit ?, ?",
            qargs.toArray());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            out.add(leadVo(r, false));
        }
        return new TableDataInfo<>(out, total == null ? 0 : total);
    }

    @Override
    public Map<String, Object> detail(Long leadId) {
        Map<String, Object> row = loadLead(leadId);
        Map<String, Object> out = leadVo(row, true);
        List<Map<String, Object>> follows = jdbcTemplate.queryForList(
            "select f.*, u.nick_name as operator_name from focus_screen_lead_follow f "
                + "left join sys_user u on u.user_id = f.operator_id where f.lead_id = ? and f.del_flag = '0' order by f.create_time asc, f.id asc",
            leadId);
        List<Map<String, Object>> followVos = new ArrayList<>();
        for (Map<String, Object> f : follows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.get("id"));
            m.put("fromStatus", str(f.get("from_status")));
            m.put("fromStatusLabel", STATUS.getOrDefault(str(f.get("from_status")), str(f.get("from_status"))));
            m.put("toStatus", str(f.get("to_status")));
            m.put("toStatusLabel", STATUS.getOrDefault(str(f.get("to_status")), str(f.get("to_status"))));
            m.put("note", f.get("note"));
            m.put("operatorId", f.get("operator_id"));
            m.put("operatorName", StrUtil.blankToDefault(str(f.get("operator_name")), "系统"));
            m.put("createdAt", f.get("create_time"));
            followVos.add(m);
        }
        out.put("follows", followVos);
        // 源筛查摘要：仅当当前接收机构持有有效共享授权时可读
        Map<String, Object> sourceSummary = loadSourceSummary(row);
        out.put("sourceSummaryAvailable", sourceSummary != null);
        out.put("sourceSummary", sourceSummary);
        return out;
    }

    private Map<String, Object> loadSourceSummary(Map<String, Object> lead) {
        Long screenId = longObj(lead.get("screen_id"));
        if (screenId == null) return null;
        String tenantId = currentTenant();
        List<Map<String, Object>> recs = jdbcTemplate.queryForList(
            "select * from focus_screen_record where id = ? and del_flag = '0' limit 1", screenId);
        if (recs.isEmpty()) return null;
        Map<String, Object> rec = recs.get(0);
        String fromTenant = str(rec.get("tenant_id"));
        List<Map<String, Object>> grants = jdbcTemplate.queryForList(
            "select g.* from focus_data_share_grant g join focus_cross_org_referral r on r.id = g.source_referral_id "
                + "where g.to_tenant_id = ? and g.from_tenant_id = ? and g.child_id = ? and r.source_screen_id = ? "
                + "and g.status = '1' and g.expire_at >= now() and g.del_flag = '0' order by g.expire_at desc limit 1",
            tenantId, fromTenant, rec.get("child_id"), screenId);
        if (grants.isEmpty()) return null;
        Map<String, Object> grant = grants.get(0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("screenId", rec.get("id"));
        m.put("screenNo", rec.get("screen_no"));
        m.put("childNameMask", rec.get("temp_child_name_enc"));
        m.put("status", str(rec.get("status")));
        m.put("resultLevel", rec.get("result_level"));
        m.put("resultLabel", resultLabel(str(rec.get("result_level"))));
        m.put("dimScores", parseDims(rec.get("dim_scores_json")));
        m.put("finishedAt", rec.get("analysis_finished_at"));
        m.put("nextSteps", rec.get("next_steps"));
        m.put("statement", "本筛查结果仅用于早期发展风险提示，不构成医学诊断，不能替代专业评估与医师诊断。");
        m.put("grantNo", grant.get("grant_no"));
        m.put("grantExpireAt", grant.get("expire_at"));
        m.put("scopesJson", grant.get("scopes_json"));
        return m;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> assign(Long leadId, Map<String, Object> body) {
        Map<String, Object> lead = loadLead(leadId);
        if ("4".equals(str(lead.get("status")))) {
            throw new ServiceException("已关闭线索不可分配，请先重开", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        Long owner = longObj(body == null ? null : body.get("ownerUserId"));
        if (owner == null) {
            throw new ServiceException("负责人不能为空", 400);
        }
        Integer n = jdbcTemplate.queryForObject("select count(*) from sys_user where user_id = ? and tenant_id = ? and status = '0' and del_flag = '0'",
            Integer.class, owner, currentTenant());
        if (n == null || n == 0) {
            throw new ServiceException("负责人不属于当前机构或已停用", 400);
        }
        String note = StrUtil.blankToDefault(StrUtil.trimToNull(str(body == null ? null : body.get("note"))), "手动分配线索负责人");
        Date now = new Date();
        jdbcTemplate.update("update focus_screen_lead set owner_user_id = ?, last_follow_at = ?, update_by = ?, update_time = ? "
            + "where id = ? and tenant_id = ? and del_flag = '0'", owner, now, LoginHelper.getUserId(), now, leadId, currentTenant());
        insertFollow(lead, str(lead.get("status")), str(lead.get("status")), note);
        auditRecorder.record(currentTenant(), "screenLead", "assign", "screen_lead", String.valueOf(leadId), str(lead.get("lead_no")),
            StringUtilJson.of("ownerUserId", lead.get("owner_user_id")), StringUtilJson.of("ownerUserId", owner), "1", null, note);
        return detail(leadId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> move(Long leadId, Map<String, Object> body) {
        Map<String, Object> lead = loadLead(leadId);
        String from = str(lead.get("status"));
        String to = StrUtil.trimToNull(str(body == null ? null : body.get("toStatus")));
        String note = StrUtil.trimToNull(str(body == null ? null : body.get("note")));
        if (note == null) {
            throw new ServiceException("状态推进必须填写跟进记录", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        Map<String, String> next = Map.of("0", "1", "1", "2", "2", "3");
        if (!next.containsKey(from) || !next.get(from).equals(to)) {
            throw new ServiceException("线索状态仅允许按 待联系 → 已预约 → 已到店 → 已评估 顺序推进", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        Date now = new Date();
        int upd = jdbcTemplate.update("update focus_screen_lead set status = ?, last_follow_at = ?, update_by = ?, update_time = ? "
            + "where id = ? and tenant_id = ? and status = ? and del_flag = '0'", to, now, LoginHelper.getUserId(), now, leadId, currentTenant(), from);
        if (upd == 0) {
            throw new ServiceException("线索状态已变化，请刷新后重试", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        insertFollow(lead, from, to, note);
        auditRecorder.record(currentTenant(), "screenLead", "move", "screen_lead", String.valueOf(leadId), str(lead.get("lead_no")),
            StringUtilJson.of("status", from), StringUtilJson.of("status", to, "note", note), "1", null, "线索状态推进");
        return detail(leadId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> convert(Long leadId, Map<String, Object> body) {
        Map<String, Object> lead = loadLead(leadId);
        String from = str(lead.get("status"));
        if (!"2".equals(from) && !"3".equals(from)) {
            throw new ServiceException("仅已到店或已评估线索可转建档", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        if (lead.get("converted_child_id") != null) {
            throw new ServiceException("线索已转建档，不能重复转换", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        Long childId = longObj(body == null ? null : body.get("childId"));
        if (childId == null) {
            throw new ServiceException("请选择已建档儿童", 400);
        }
        Integer n = jdbcTemplate.queryForObject("select count(*) from focus_child where id = ? and tenant_id = ?",
            Integer.class, childId, currentTenant());
        if (n == null || n == 0) {
            throw new ServiceException("目标儿童在本机构不存在，请先完成建档", 400);
        }
        String note = StrUtil.blankToDefault(StrUtil.trimToNull(str(body == null ? null : body.get("note"))), "线索转建档");
        String to = "2".equals(from) ? "3" : from;
        Date now = new Date();
        jdbcTemplate.update("update focus_screen_lead set converted_child_id = ?, status = ?, last_follow_at = ?, update_by = ?, update_time = ? "
            + "where id = ? and tenant_id = ? and del_flag = '0'", childId, to, now, LoginHelper.getUserId(), now, leadId, currentTenant());
        insertFollow(lead, from, to, note + "（儿童ID " + childId + "）");
        auditRecorder.record(currentTenant(), "screenLead", "convert", "screen_lead", String.valueOf(leadId), str(lead.get("lead_no")),
            StringUtilJson.of("status", from, "convertedChildId", lead.get("converted_child_id")),
            StringUtilJson.of("status", to, "convertedChildId", childId), "1", null, "线索转建档");
        return detail(leadId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> close(Long leadId, Map<String, Object> body) {
        Map<String, Object> lead = loadLead(leadId);
        String from = str(lead.get("status"));
        if ("4".equals(from)) {
            throw new ServiceException("线索已关闭", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        String reason = StrUtil.trimToNull(str(body == null ? null : body.get("closedReason")));
        String note = StrUtil.trimToNull(str(body == null ? null : body.get("note")));
        if (reason == null || !CLOSED_REASON.containsKey(reason)) {
            throw new ServiceException("关闭原因应为 1 重复线索 / 2 无意向 / 3 已流失 / 4 超时未跟进 / 5 其他", 400);
        }
        if (note == null) {
            throw new ServiceException("关闭线索必须填写跟进记录", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        Date now = new Date();
        jdbcTemplate.update("update focus_screen_lead set status = '4', closed_reason = ?, last_follow_at = ?, update_by = ?, update_time = ? "
            + "where id = ? and tenant_id = ? and del_flag = '0'", reason, now, LoginHelper.getUserId(), now, leadId, currentTenant());
        insertFollow(lead, from, "4", "关闭（" + CLOSED_REASON.get(reason) + "）：" + note);
        auditRecorder.record(currentTenant(), "screenLead", "close", "screen_lead", String.valueOf(leadId), str(lead.get("lead_no")),
            StringUtilJson.of("status", from), StringUtilJson.of("status", "4", "closedReason", reason, "note", note),
            "1", null, "关闭线索：" + CLOSED_REASON.get(reason));
        return detail(leadId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> reopen(Long leadId, Map<String, Object> body) {
        Map<String, Object> lead = loadLead(leadId);
        if (!"4".equals(str(lead.get("status")))) {
            throw new ServiceException("仅已关闭线索可重开", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        if (!"1".equals(str(lead.get("closed_reason")))) {
            throw new ServiceException("仅关闭原因为「重复线索」的线索可重开", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        Long closedAt = timeMillis(lead.get("last_follow_at"));
        if (closedAt == null) closedAt = timeMillis(lead.get("update_time"));
        if (closedAt == null || System.currentTimeMillis() - closedAt > 7 * 86400_000L) {
            throw new ServiceException("关闭超过 7 天的线索不允许重开", FocusErrorCode.LEAD_STATE_NOT_ALLOWED.getCode());
        }
        String note = StrUtil.blankToDefault(StrUtil.trimToNull(str(body == null ? null : body.get("note"))), "重复线索标记解除，重新开放");
        Date now = new Date();
        jdbcTemplate.update("update focus_screen_lead set status = '0', closed_reason = null, last_follow_at = ?, update_by = ?, update_time = ? "
            + "where id = ? and tenant_id = ? and status = '4' and del_flag = '0'", now, LoginHelper.getUserId(), now, leadId, currentTenant());
        insertFollow(lead, "4", "0", "重开：" + note);
        auditRecorder.record(currentTenant(), "screenLead", "reopen", "screen_lead", String.valueOf(leadId), str(lead.get("lead_no")),
            StringUtilJson.of("status", "4", "closedReason", "1"), StringUtilJson.of("status", "0", "note", note),
            "1", null, "7 天内重复线索重开");
        return detail(leadId);
    }

    @Override
    public Map<String, Object> stats() {
        String tenantId = currentTenant();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select status, count(*) as cnt from focus_screen_lead where tenant_id = ? and del_flag = '0' group by status", tenantId);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String k : List.of("0", "1", "2", "3", "4")) counts.put(k, 0L);
        long total = 0;
        for (Map<String, Object> r : rows) {
            long c = r.get("cnt") instanceof Number n ? n.longValue() : 0;
            counts.put(str(r.get("status")), c);
            total += c;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", total);
        out.put("pending", counts.get("0"));
        out.put("booked", counts.get("1"));
        out.put("arrived", counts.get("2"));
        out.put("assessed", counts.get("3"));
        out.put("closed", counts.get("4"));
        out.put("byStatus", counts);
        return out;
    }

    @Override
    public List<Map<String, Object>> ownerOptions() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select user_id, user_name, nick_name from sys_user where tenant_id = ? and status = '0' and del_flag = '0' order by user_id",
            currentTenant());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", r.get("user_id"));
            m.put("userName", r.get("user_name"));
            m.put("nickName", StrUtil.blankToDefault(str(r.get("nick_name")), str(r.get("user_name"))));
            out.add(m);
        }
        return out;
    }

    // ==================== 内部辅助 ====================

    private Long autoAssign(String tenantId, Long excludeUserId) {
        try {
            String mode = config("focus.screen.lead.assign.mode", "ROUND_ROBIN");
            List<Long> candidates = jdbcTemplate.queryForList(
                "select user_id from sys_user where tenant_id = ? and status = '0' and del_flag = '0' order by user_id", Long.class, tenantId);
            if (candidates.isEmpty()) return null;
            if ("FIXED".equalsIgnoreCase(mode)) {
                String fixed = config("focus.screen.lead.assign.user-id", "");
                if (StrUtil.isNotBlank(fixed)) {
                    try {
                        Long uid = Long.valueOf(fixed.trim());
                        if (candidates.contains(uid)) return uid;
                    } catch (Exception ignored) {}
                }
                return candidates.get(0);
            }
            Integer count = jdbcTemplate.queryForObject(
                "select count(*) from focus_screen_lead where tenant_id = ? and del_flag = '0'", Integer.class, tenantId);
            int idx = (count == null ? 0 : count) % candidates.size();
            return candidates.get(idx);
        } catch (Exception e) {
            log.warn("线索自动分配失败 tenantId={}", tenantId, e);
            return null;
        }
    }

    private String config(String key, String def) {
        try {
            List<String> v = jdbcTemplate.queryForList(
                "select config_value from sys_config where config_key = ? limit 1", String.class, key);
            return v.isEmpty() || StrUtil.isBlank(v.get(0)) ? def : v.get(0).trim();
        } catch (Exception e) {
            return def;
        }
    }

    private Map<String, Object> loadLead(Long leadId) {
        Map<String, Object> row = jdbcTemplate.queryForList(
            "select l.*, u.nick_name as owner_name, u.user_name as owner_username from focus_screen_lead l "
                + "left join sys_user u on u.user_id = l.owner_user_id where l.id = ? and l.tenant_id = ? and l.del_flag = '0' limit 1",
            leadId, currentTenant()).stream().findFirst().orElse(null);
        if (row == null) {
            throw new ServiceException("线索不存在或无权访问", 404);
        }
        return row;
    }

    private Map<String, Object> leadVo(Map<String, Object> r, boolean detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.get("id"));
        m.put("leadNo", r.get("lead_no"));
        m.put("screenId", r.get("screen_id"));
        m.put("childName", r.get("child_name"));
        m.put("phoneMask", r.get("guardian_phone_enc"));
        m.put("source", str(r.get("source")));
        m.put("sourceLabel", label(SOURCE, str(r.get("source"))));
        m.put("ownerUserId", r.get("owner_user_id"));
        m.put("ownerName", StrUtil.blankToDefault(str(r.get("owner_name")), str(r.get("owner_username"))));
        m.put("status", str(r.get("status")));
        m.put("statusLabel", label(STATUS, str(r.get("status"))));
        m.put("lastFollowAt", r.get("last_follow_at"));
        m.put("closedReason", str(r.get("closed_reason")));
        m.put("closedReasonLabel", label(CLOSED_REASON, str(r.get("closed_reason"))));
        m.put("convertedChildId", r.get("converted_child_id"));
        m.put("dataSource", str(r.get("data_source")));
        m.put("createdAt", r.get("create_time"));
        m.put("updatedAt", r.get("update_time"));
        String resultLevel = activeScreenLevel(r);
        m.put("resultLevel", resultLevel);
        m.put("resultLabel", resultLevel == null ? null : resultLabel(resultLevel));
        if (detail) {
            m.put("canAssign", !"4".equals(str(r.get("status"))));
            m.put("canMove", List.of("0", "1", "2").contains(str(r.get("status"))));
            m.put("canConvert", List.of("2", "3").contains(str(r.get("status"))) && r.get("converted_child_id") == null);
            m.put("canClose", !"4".equals(str(r.get("status"))));
            Long closedAt = timeMillis(r.get("last_follow_at") != null ? r.get("last_follow_at") : r.get("update_time"));
            m.put("canReopen", "4".equals(str(r.get("status"))) && "1".equals(str(r.get("closed_reason")))
                && closedAt != null && System.currentTimeMillis() - closedAt <= 7 * 86400_000L);
        }
        return m;
    }

    private String activeScreenLevel(Map<String, Object> lead) {
        Long screenId = longObj(lead.get("screen_id"));
        if (screenId == null) return null;
        try {
            List<String> levels = jdbcTemplate.queryForList(
                "select r.result_level from focus_screen_record r "
                    + "join focus_cross_org_referral rf on rf.source_screen_id = r.id "
                    + "join focus_data_share_grant g on g.source_referral_id = rf.id "
                    + "where r.id = ? and r.del_flag = '0' and g.to_tenant_id = ? and g.status = '1' "
                    + "and g.expire_at >= now() and g.del_flag = '0' order by g.expire_at desc limit 1",
                String.class, screenId, currentTenant());
            return levels.isEmpty() ? null : levels.get(0);
        } catch (Exception e) {
            return null;
        }
    }

    private void insertFollow(Map<String, Object> lead, String from, String to, String note) {
        Date now = new Date();
        jdbcTemplate.update("insert into focus_screen_lead_follow (id, tenant_id, lead_id, from_status, to_status, note, operator_id, "
                + "del_flag, create_by, create_time) values (?, ?, ?, ?, ?, ?, ?, '0', ?, ?)",
            IdGeneratorUtil.nextLongId(), currentTenant(), lead.get("id"), from, to, StrUtil.subPre(note, 500),
            LoginHelper.getUserId(), LoginHelper.getUserId(), now);
    }

    private String currentTenant() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("缺少机构登录租户上下文", 403);
        }
        return t;
    }

    private List<Map<String, Object>> parseDims(Object json) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (json == null || StrUtil.isBlank(String.valueOf(json))) return out;
        try {
            cn.hutool.json.JSONArray arr = cn.hutool.json.JSONUtil.parseArray(String.valueOf(json));
            for (Object o : arr) {
                if (o instanceof cn.hutool.json.JSONObject j) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("code", j.getStr("code"));
                    m.put("name", j.getStr("name"));
                    m.put("score", j.getInt("score"));
                    out.add(m);
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static String resultLabel(String level) {
        return switch (level == null ? "" : level) {
            case "1" -> "建议关注";
            case "2" -> "进一步了解";
            case "3" -> "专业评估";
            default -> level;
        };
    }

    private static String str(Object o) { return o == null ? null : String.valueOf(o); }
    private static Long longObj(Object o) {
        if (o == null || StrUtil.isBlank(String.valueOf(o))) return null;
        if (o instanceof Number n) return n.longValue();
        try { return Long.valueOf(String.valueOf(o).trim()); } catch (Exception e) { return null; }
    }

    /** 简单有序 JSON 构造（避免 Map.of null 值） */
    private static final class StringUtilJson {
        static String of(Object... kv) {
            Map<String, Object> m = new LinkedHashMap<>();
            for (int i = 0; i + 1 < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
            return cn.hutool.json.JSONUtil.toJsonStr(m);
        }
    }

    private static Long timeMillis(Object v) {
        if (v == null) return null;
        if (v instanceof Date d) return d.getTime();
        if (v instanceof LocalDateTime ldt) return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        if (v instanceof java.time.OffsetDateTime odt) return odt.toInstant().toEpochMilli();
        if (v instanceof java.time.LocalDate ld) return ld.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return null;
    }

    private static String label(Map<String, String> map, String key) {
        if (key == null) return null;
        return map.getOrDefault(key, key);
    }
}

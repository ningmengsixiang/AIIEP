package org.dromara.focus.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.support.JdbcKit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

/** 治理 / 协同 / 区域 / 开放接口（T50、T52、T53、T54）。 */
@Service
@RequiredArgsConstructor
public class GovService {
    private final JdbcTemplate jdbc;
    private final AuditRecorder audit;
    private final BizNoGenerator noGen;

    @Value("${focus.region.export-dir:${user.home}/.aiep-focus/region-export}")
    private String exportDir;

    private String tenant() { return TenantHelper.getTenantId(); }
    private long uid() { try { return LoginHelper.getUserId(); } catch (Exception e) { return 0L; } }
    private String uname() { try { return LoginHelper.getUsername(); } catch (Exception e) { return "system"; } }

    /* ================= T50 筛查模型版本 ================= */
    public List<Map<String, Object>> modelVersions() {
        return JdbcKit.rows(jdbc, "select * from focus_screen_model_version where del_flag='0' and tenant_id in (?,'000000') order by create_time desc", tenant());
    }

    public Map<String, Object> saveModelVersion(Map<String, Object> b) {
        String t = tenant(); if ("000000".equals(t)) throw new ServiceException("平台租户 000000 为只读视角", 403);
        long id = JdbcKit.lng(b, "id", 0);
        String versionNo = JdbcKit.str(b, "versionNo", "").trim();
        if (StrUtil.isBlank(versionNo)) throw new ServiceException("版本号必填", 400);
        String thresholdJson = b.get("threshold") != null ? JSONUtil.toJsonStr(b.get("threshold")) : JdbcKit.str(b, "thresholdJson", "");
        validateThreshold(thresholdJson);
        String now = JdbcKit.now();
        if (id > 0) {
            Map<String, Object> ex = JdbcKit.one(jdbc, "select * from focus_screen_model_version where id=? and del_flag='0'", id);
            if (ex == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
            if (!"0".equals(JdbcKit.str(ex, "status"))) throw new ServiceException("仅草稿版本可编辑", 400);
            if (isReferenced(id) && !Objects.equals(thresholdJson, JdbcKit.str(ex, "thresholdJson", ""))) throw FocusErrorCode.MODEL_VERSION_REFERENCED.exception();
            jdbc.update("update focus_screen_model_version set version_no=?, name=?, age_range_min=?, age_range_max=?, threshold_json=?, model_desc=?, update_by=?, update_time=? where id=?",
                versionNo, JdbcKit.str(b, "name", versionNo), JdbcKit.lng(b, "ageRangeMin", 3), JdbcKit.lng(b, "ageRangeMax", 12), thresholdJson, JdbcKit.str(b, "modelDesc", ""), uid(), now, id);
        } else {
            Long dup = jdbc.queryForObject("select count(*) from focus_screen_model_version where del_flag='0' and version_no=? and tenant_id in (?,'000000')", Long.class, versionNo, t);
            if (dup != null && dup > 0) throw new ServiceException("版本号已存在", 400);
            id = JdbcKit.id();
            jdbc.update("insert into focus_screen_model_version(id,tenant_id,version_no,name,age_range_min,age_range_max,threshold_json,model_desc,status,is_current,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?, '0','0','0',?,?)",
                id, t, versionNo, JdbcKit.str(b, "name", versionNo), JdbcKit.lng(b, "ageRangeMin", 3), JdbcKit.lng(b, "ageRangeMax", 12), thresholdJson, JdbcKit.str(b, "modelDesc", ""), uid(), now);
        }
        audit.record(t, "screen_model", "save", "model_version", String.valueOf(id), versionNo, null, thresholdJson, "1", null, null);
        return row(id);
    }

    private Map<String, Object> row(long id) { return JdbcKit.one(jdbc, "select * from focus_screen_model_version where id=?", id); }
    private boolean isReferenced(long id) {
        Long n = jdbc.queryForObject("select count(*) from focus_screen_record where model_version_id=? and del_flag='0'", Long.class, id);
        return n != null && n > 0;
    }

    void validateThreshold(String thresholdJson) {
        JSONObject th;
        try { th = JSONUtil.parseObj(StrUtil.blankToDefault(thresholdJson, "{}")); } catch (Exception e) { throw new ServiceException("阈值 JSON 格式不合法", 400); }
        double low = th.getDouble("low", th.containsKey("low") ? -1.0 : 0.0), mid = th.getDouble("mid", -1.0), high = th.getDouble("high", -1.0);
        if (th.containsKey("low") || th.containsKey("mid") || th.containsKey("high")) {
            if (low < 0 || !(low < mid && mid < high)) throw new ServiceException("阈值三档必须单调递增：low < mid < high", 400);
            if (high > 1 || (low > 1)) throw new ServiceException("阈值应为 0–1 比例", 400);
        }
    }

    public Map<String, Object> publishModelVersion(long id) {
        String t = tenant(); Map<String, Object> v = row(id);
        if (v == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        if ("1".equals(JdbcKit.str(v, "status"))) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        validateThreshold(JdbcKit.str(v, "thresholdJson", "{}"));
        String now = JdbcKit.now();
        jdbc.update("update focus_screen_model_version set is_current='0', update_by=?, update_time=? where is_current='1' and tenant_id in (?,'000000')", uid(), now, t);
        jdbc.update("update focus_screen_model_version set status='1', is_current='1', published_by=?, published_at=?, update_by=?, update_time=? where id=?", uid(), now, uid(), now, id);
        audit.record(t, "screen_model", "publish", "model_version", String.valueOf(id), JdbcKit.str(v, "versionNo"), null, "{\"status\":\"1\",\"isCurrent\":\"1\"}", "1", null, "当前版本切换");
        return row(id);
    }

    public Map<String, Object> offlineModelVersion(long id) {
        String t = tenant(); Map<String, Object> v = row(id);
        if (v == null || !"1".equals(JdbcKit.str(v, "status"))) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        String now = JdbcKit.now();
        jdbc.update("update focus_screen_model_version set status='2', is_current='0', update_by=?, update_time=? where id=?", uid(), now, id);
        audit.record(t, "screen_model", "offline", "model_version", String.valueOf(id), JdbcKit.str(v, "versionNo"), null, "{\"status\":\"2\"}", "1", null, null);
        return row(id);
    }

    public Map<String, Object> rollbackModelVersion(long id) {
        String t = tenant(); Map<String, Object> v = row(id);
        if (v == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        String now = JdbcKit.now();
        jdbc.update("update focus_screen_model_version set is_current='0', update_by=?, update_time=? where is_current='1' and tenant_id in (?,'000000')", uid(), now, t);
        jdbc.update("update focus_screen_model_version set status='1', is_current='1', rollback_from_id=?, published_by=?, published_at=?, update_by=?, update_time=? where id=?", id, uid(), now, uid(), now, id);
        audit.record(t, "screen_model", "rollback", "model_version", String.valueOf(id), JdbcKit.str(v, "versionNo"), null, "{\"rollbackFrom\":" + id + "}", "1", null, "回滚到历史版本");
        return row(id);
    }

    public void deleteModelVersion(long id) {
        Map<String, Object> v = row(id);
        if (v == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        if (isReferenced(id)) throw FocusErrorCode.MODEL_VERSION_REFERENCED.exception();
        if (!"0".equals(JdbcKit.str(v, "status"))) throw new ServiceException("仅草稿版本可删除，请先下线", 400);
        jdbc.update("update focus_screen_model_version set del_flag='1', update_by=?, update_time=? where id=?", uid(), JdbcKit.now(), id);
    }

    public Map<String, Object> currentModelVersion() {
        Map<String, Object> v = JdbcKit.one(jdbc, "select * from focus_screen_model_version where del_flag='0' and status='1' and is_current='1' and tenant_id in (?,'000000') order by published_at desc limit 1", tenant());
        return v == null ? Map.of("available", false) : v;
    }

    /** F16.7 数字疗法报告统计：只做汇总，不展示对话原文。 */
    public Map<String, Object> dtxReportSummary(Long childId, String from, String to) {
        String t = tenant();
        String f = StrUtil.blankToDefault(from, "2000-01-01"), e = StrUtil.blankToDefault(to, "2099-12-31");
        String where = " where p.tenant_id=? and p.del_flag='0' and p.create_time between ? and ?" + (childId != null ? " and p.child_id=?" : "");
        List<Object> args = new ArrayList<>(List.of(t, f + " 00:00:00", e + " 23:59:59"));
        if (childId != null) args.add(childId);
        Map<String, Object> p = JdbcKit.one(jdbc, "select count(*) as prescriptionCount, coalesce(sum(case when p.status in ('1','2') then 1 else 0 end),0) as startedCount from focus_dtx_prescription p" + where, args.toArray());
        Long sessions = jdbc.queryForObject("select count(*) from focus_dtx_session s join focus_dtx_prescription p on p.id=s.rx_id and p.tenant_id=s.tenant_id where p.tenant_id=? and s.create_time between ? and ?" + (childId != null ? " and p.child_id=?" : ""),
            Long.class, childId != null ? new Object[]{t, f + " 00:00:00", e + " 23:59:59", childId} : new Object[]{t, f + " 00:00:00", e + " 23:59:59"});
        List<Map<String, Object>> sessionsRows = JdbcKit.rows(jdbc, "select s.end_reason, s.completion_rate, s.interaction_rounds, s.ended_at from focus_dtx_session s join focus_dtx_prescription p on p.id=s.rx_id and p.tenant_id=s.tenant_id where p.tenant_id=? and s.create_time between ? and ?" + (childId != null ? " and p.child_id=?" : ""), args.toArray());
        Map<String, Integer> endDist = new LinkedHashMap<>(); int finished = 0; double rateSum = 0; int rateN = 0; int goalHits = 0;
        for (Map<String, Object> s : sessionsRows) {
            if (JdbcKit.str(s, "endedAt") != null) finished++;
            String er = JdbcKit.str(s, "endReason", "0"); endDist.merge(er, 1, Integer::sum);
            double rate = JdbcKit.dbl(s, "completionRate", -1); if (rate >= 0) { rateSum += rate; rateN++; }
            if ("1".equals(JdbcKit.str(s, "endReason")) && JdbcKit.lng(s, "interactionRounds", 0) >= 3) goalHits++;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("childId", childId); out.put("from", f); out.put("to", e);
        out.put("prescriptionCount", p == null ? 0 : JdbcKit.lng(p, "prescriptionCount", 0));
        out.put("attendanceCount", finished); out.put("sessionCount", sessions == null ? 0 : sessions);
        out.put("completionRate", sessions == null || sessions == 0 ? 0 : Math.round(100.0 * finished / sessions));
        out.put("avgCompletionRate", rateN == 0 ? 0 : Math.round(rateSum / rateN * 10.0) / 10.0);
        out.put("endReasonDistribution", endDist); out.put("goalHitCount", goalHits);
        out.put("dialogRawIncluded", false);
        out.put("notice", "报告仅汇总出勤、完成率、结束原因分布与目标命中，不展示 NPC 对话原文");
        return out;
    }

    /* ================= T52 五维协同 ================= */
    public List<Map<String, Object>> collabTeams(boolean onlyMine) {
        String t = tenant(); long u = uid();
        String sql = """
            select t.*, c.name as child_name, c.child_no,
              (select count(*) from focus_collab_member m where m.team_id=t.id and m.del_flag='0' and m.leave_at is null) as member_count
            from focus_collab_team t left join focus_child c on c.id=t.child_id
            where t.tenant_id=? and t.del_flag='0'""" + (onlyMine ? " and exists(select 1 from focus_collab_member m where m.team_id=t.id and m.del_flag='0' and m.leave_at is null and m.member_id_ref=?)" : "") + " order by t.created_at desc limit 200";
        return onlyMine ? JdbcKit.rows(jdbc, sql, t, u) : JdbcKit.rows(jdbc, sql, t);
    }

    private boolean isMember(long teamId, String tenantId, long userId) {
        Long n = jdbc.queryForObject("select count(*) from focus_collab_member where team_id=? and del_flag='0' and leave_at is null and member_id_ref=?", Long.class, teamId, userId);
        return n != null && n > 0;
    }

    public Map<String, Object> createCollabTeam(Map<String, Object> b) {
        String t = tenant(); long childId = JdbcKit.lng(b, "childId", 0);
        if (childId <= 0) throw new ServiceException("childId 必填", 400);
        Long active = jdbc.queryForObject("select count(*) from focus_collab_team where tenant_id=? and child_id=? and status='1' and del_flag='0'", Long.class, t, childId);
        if (active != null && active > 0) throw new ServiceException("同一儿童同期仅允许 1 个进行中的协同团队", 409);
        long id = JdbcKit.id(); String now = JdbcKit.now();
        jdbc.update("insert into focus_collab_team(id,tenant_id,child_id,name,status,created_by,created_at,del_flag,create_by,create_time) values(?,?,?,?, '1',?,?,'0',?,?)",
            id, t, childId, JdbcKit.str(b, "name", "五维协同团队"), uid(), now, uid(), now);
        jdbc.update("insert into focus_collab_member(id,tenant_id,team_id,role_dim,member_type,member_id_ref,scope_json,join_at,invited_by,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?,?,'0',?,?)",
            JdbcKit.id(), t, id, "1", "1", uid(), "{\"all\":true}", now, uid(), uid(), now);
        audit.record(t, "collab", "team_create", "collab_team", String.valueOf(id), JdbcKit.str(b, "name", ""), null, JSONUtil.toJsonStr(b), "1", null, null);
        return teamDetail(id);
    }

    public Map<String, Object> teamDetail(long id) {
        Map<String, Object> team = JdbcKit.one(jdbc, "select * from focus_collab_team where id=? and tenant_id=? and del_flag='0'", id, tenant());
        if (team == null) throw new ServiceException("团队不存在", 404);
        if (!"2".equals(JdbcKit.str(team, "status")) && !isMember(id, tenant(), uid())) throw new ServiceException("仅团队成员可查看协同工作台", 403);
        team.put("members", JdbcKit.rows(jdbc, "select * from focus_collab_member where team_id=? and del_flag='0' order by join_at", id));
        team.put("tasks", JdbcKit.rows(jdbc, "select * from focus_collab_task where team_id=? and del_flag='0' order by create_time desc", id));
        team.put("meetings", JdbcKit.rows(jdbc, "select * from focus_collab_meeting where team_id=? and del_flag='0' order by meeting_at desc", id));
        return team;
    }

    private String roleDimCode(String v) {
        if (v == null) return "2";
        String u = v.trim().toUpperCase();
        if (u.matches("[1-5]")) return u;
        if (u.contains("DOCTOR") || u.contains("医") || u.contains("COORD")) return "1";
        if (u.contains("TEACH") || u.contains("教") || u.contains("EDU")) return "2";
        if (u.contains("REHAB") || u.contains("THERAP") || u.contains("康")) return "3";
        if (u.contains("PARENT") || u.contains("FAMILY") || u.contains("家")) return "4";
        if (u.contains("SOCIAL") || u.contains("社")) return "5";
        return "2";
    }

    public Map<String, Object> addMember(long teamId, Map<String, Object> b) {
        String t = tenant();
        Map<String, Object> team = JdbcKit.one(jdbc, "select * from focus_collab_team where id=? and tenant_id=? and del_flag='0'", teamId, t);
        if (team == null) throw new ServiceException("团队不存在", 404);
        if (!"1".equals(JdbcKit.str(team, "status"))) throw new ServiceException("团队已解散，不能新增成员", 400);
        String memberTenant = JdbcKit.str(b, "tenantId", t);
        String memberType = memberTenant.equals(t) ? "INTERNAL" : "CROSS_TENANT";
        if ("CROSS_TENANT".equals(memberType)) {
            Long grants = jdbc.queryForObject("select count(*) from focus_data_share_grant where del_flag='0' and ((tenant_id=? and to_tenant_id=?) or (tenant_id=? and to_tenant_id=?)) and expire_at > now()",
                Long.class, t, memberTenant, memberTenant, t);
            if (grants == null || grants == 0) throw new ServiceException("跨租户成员需先取得有效共享授权", 403);
        }
        long id = JdbcKit.id(); String now = JdbcKit.now();
        long ref; try { ref = Long.parseLong(String.valueOf(b.getOrDefault("memberIdRef", "0"))); } catch (Exception ex) { ref = 0; }
        jdbc.update("insert into focus_collab_member(id,tenant_id,team_id,role_dim,member_type,member_id_ref,scope_json,join_at,invited_by,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?,?,'0',?,?)",
            id, memberTenant, teamId, roleDimCode(JdbcKit.str(b, "roleDim", "TEACHER")), "1", ref,
            JSONUtil.toJsonStr(b.getOrDefault("scope", Map.of())), now, uid(), uid(), now);
        audit.record(t, "collab", "member_add", "collab_team", String.valueOf(teamId), JdbcKit.str(team, "name"), null, JSONUtil.toJsonStr(b), "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_collab_member where id=?", id);
    }

    public void removeMember(long teamId, long memberId) {
        String t = tenant(); Map<String, Object> team = JdbcKit.one(jdbc, "select * from focus_collab_team where id=? and tenant_id=?", teamId, t);
        if (team == null) throw new ServiceException("团队不存在", 404);
        Map<String, Object> m = JdbcKit.one(jdbc, "select * from focus_collab_member where id=? and team_id=?", memberId, teamId);
        if (m == null) throw new ServiceException("成员不存在", 404);
        jdbc.update("update focus_collab_member set leave_at=?, del_flag='0', update_by=?, update_time=? where id=?", JdbcKit.now(), uid(), JdbcKit.now(), memberId);
        audit.record(t, "collab", "member_remove", "collab_member", String.valueOf(memberId), JdbcKit.str(m, "memberIdRef"), JSONUtil.toJsonStr(m), null, "1", null, "移除成员留痕（保留记录并记录离开时间）");
    }

    public Map<String, Object> dissolveTeam(long teamId, Map<String, Object> b) {
        String t = tenant(); Map<String, Object> team = JdbcKit.one(jdbc, "select * from focus_collab_team where id=? and tenant_id=?", teamId, t);
        if (team == null) throw new ServiceException("团队不存在", 404);
        jdbc.update("update focus_collab_team set status='2', update_by=?, update_time=? where id=?", uid(), JdbcKit.now(), teamId);
        jdbc.update("update focus_collab_member set leave_at=coalesce(leave_at, ?) where team_id=?", JdbcKit.now(), teamId);
        audit.record(t, "collab", "team_dissolve", "collab_team", String.valueOf(teamId), JdbcKit.str(team, "name"), null, "{\"reason\":\"" + JdbcKit.str(b, "reason", "") + "\"}", "1", null, "解散留痕");
        return teamDetail(teamId);
    }

    public Map<String, Object> addTask(long teamId, Map<String, Object> b) {
        if (!isMember(teamId, tenant(), uid())) throw new ServiceException("仅团队成员可创建任务", 403);
        long id = JdbcKit.id(); String now = JdbcKit.now();
        jdbc.update("insert into focus_collab_task(id,tenant_id,team_id,title,assignee_member_id,due_date,status,description,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?,'0',?,?)",
            id, tenant(), teamId, JdbcKit.str(b, "title", ""), JdbcKit.lng(b, "assigneeMemberId", 0) > 0 ? JdbcKit.lng(b, "assigneeMemberId", 0) : null,
            JdbcKit.str(b, "dueDate", null), JdbcKit.str(b, "status", "0"), JdbcKit.str(b, "description", ""), uid(), now);
        return JdbcKit.one(jdbc, "select * from focus_collab_task where id=?", id);
    }

    public Map<String, Object> taskStatus(long taskId, String status) {
        Map<String, Object> task = JdbcKit.one(jdbc, "select * from focus_collab_task where id=? and del_flag='0'", taskId);
        if (task == null) throw new ServiceException("任务不存在", 404);
        long teamId = JdbcKit.lng(task, "teamId", 0);
        if (!isMember(teamId, tenant(), uid())) throw new ServiceException("仅团队成员可更新任务", 403);
        jdbc.update("update focus_collab_task set status=?, update_by=?, update_time=? where id=?", status, uid(), JdbcKit.now(), taskId);
        return JdbcKit.one(jdbc, "select * from focus_collab_task where id=?", taskId);
    }

    public Map<String, Object> addMeeting(long teamId, Map<String, Object> b) {
        if (!isMember(teamId, tenant(), uid())) throw new ServiceException("仅团队成员可创建会议", 403);
        long id = JdbcKit.id(); String now = JdbcKit.now();
        jdbc.update("insert into focus_collab_meeting(id,tenant_id,team_id,meeting_at,form,participants_json,minutes,next_follow,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?,'0',?,?)",
            id, tenant(), teamId, JdbcKit.str(b, "meetingAt", now), "线下".equals(JdbcKit.str(b, "form", "线上")) || "2".equals(JdbcKit.str(b, "form", "线上")) ? "2" : "1", JSONUtil.toJsonStr(b.getOrDefault("participants", List.of())),
            JdbcKit.str(b, "minutes", ""), JdbcKit.str(b, "nextFollow", ""), uid(), now);
        return JdbcKit.one(jdbc, "select * from focus_collab_meeting where id=?", id);
    }

    /* ================= T52 指标口径数据中台 ================= */
    public List<Map<String, Object>> metrics() {
        return JdbcKit.rows(jdbc, "select * from focus_metric_definition where del_flag='0' and (tenant_id=? or tenant_id='000000') order by metric_code, version_no desc", tenant());
    }

    public Map<String, Object> saveMetric(Map<String, Object> b) {
        String t = tenant(); long id = JdbcKit.lng(b, "id", 0); String now = JdbcKit.now();
        String code = JdbcKit.str(b, "metricCode", "").trim();
        if (StrUtil.isBlank(code) || StrUtil.isBlank(JdbcKit.str(b, "name"))) throw new ServiceException("指标编码与名称必填", 400);
        String formula = b.get("formula") != null ? JSONUtil.toJsonStr(b.get("formula")) : JdbcKit.str(b, "formulaJson", "{}");
        if (id > 0) {
            Map<String, Object> ex = JdbcKit.one(jdbc, "select * from focus_metric_definition where id=? and del_flag='0'", id);
            if (ex == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
            if (!"0".equals(JdbcKit.str(ex, "status"))) throw new ServiceException("已发布口径请停用后新建版本，不可直接修改", 400);
            jdbc.update("update focus_metric_definition set metric_code=?, name=?, definition_text=?, formula_json=?, unit=?, format=?, source_hint=?, owner=?, update_by=?, update_time=? where id=?",
                code, JdbcKit.str(b, "name", ""), JdbcKit.str(b, "definitionText", ""), formula, JdbcKit.str(b, "unit", "个"),
                JdbcKit.str(b, "format", "number"), JdbcKit.str(b, "sourceHint", ""), JdbcKit.str(b, "owner", uname()), uid(), now, id);
        } else {
            String maxVer = jdbc.queryForObject("select coalesce(max(cast(version_no as unsigned)),0) from focus_metric_definition where metric_code=? and tenant_id=?", String.class, code, t);
            id = JdbcKit.id();
            jdbc.update("insert into focus_metric_definition(id,tenant_id,metric_code,name,definition_text,formula_json,unit,format,source_hint,status,version_no,owner,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?,?, '0', ?,?, '0',?,?)",
                id, t, code, JdbcKit.str(b, "name", ""), JdbcKit.str(b, "definitionText", ""), formula, JdbcKit.str(b, "unit", "个"),
                JdbcKit.str(b, "format", "number"), JdbcKit.str(b, "sourceHint", ""), String.valueOf(Integer.parseInt(maxVer == null ? "0" : maxVer) + 1),
                JdbcKit.str(b, "owner", uname()), uid(), now);
        }
        return JdbcKit.one(jdbc, "select * from focus_metric_definition where id=?", id);
    }

    public Map<String, Object> publishMetric(long id) {
        String t = tenant(); Map<String, Object> m = JdbcKit.one(jdbc, "select * from focus_metric_definition where id=? and del_flag='0'", id);
        if (m == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        if (!"0".equals(JdbcKit.str(m, "status"))) throw new ServiceException("仅草稿口径可发布", 400);
        String now = JdbcKit.now();
        // 单一口径：同编码旧发布版本自动停用
        jdbc.update("update focus_metric_definition set status='2', update_by=?, update_time=? where tenant_id=? and metric_code=? and status='1' and id<>?",
            uid(), now, t, JdbcKit.str(m, "metricCode"), id);
        jdbc.update("update focus_metric_definition set status='1', published_at=?, published_by=?, update_by=?, update_time=? where id=?", now, uid(), uid(), now, id);
        audit.record(t, "metric", "publish", "metric_definition", String.valueOf(id), JdbcKit.str(m, "name"), null, "{\"status\":\"1\"}", "1", null, "单一口径发布");
        return JdbcKit.one(jdbc, "select * from focus_metric_definition where id=?", id);
    }

    public Map<String, Object> stopMetric(long id) {
        Map<String, Object> m = JdbcKit.one(jdbc, "select * from focus_metric_definition where id=? and del_flag='0'", id);
        if (m == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        jdbc.update("update focus_metric_definition set status='2', update_by=?, update_time=? where id=?", uid(), JdbcKit.now(), id);
        audit.record(tenant(), "metric", "stop", "metric_definition", String.valueOf(id), JdbcKit.str(m, "name"), null, "{\"status\":\"2\"}", "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_metric_definition where id=?", id);
    }

    /** 仅走已发布口径，服务端白名单查询，禁止裸 SQL。 */
    public Map<String, Object> queryMetric(String metricCode, Long childId) {
        if (StrUtil.isBlank(metricCode) || !metricCode.matches("[A-Za-z0-9_]{2,60}")) throw new ServiceException("指标编码不合法（禁止裸 SQL）", 400);
        String t = tenant();
        Map<String, Object> def = JdbcKit.one(jdbc, "select * from focus_metric_definition where tenant_id in (?,'000000') and metric_code=? and status='1' and del_flag='0' order by published_at desc limit 1", t, metricCode);
        if (def == null) throw new ServiceException("指标未发布或已停用，禁止查询", 403);
        Object value; List<Map<String, Object>> breakdown = new ArrayList<>();
        switch (metricCode) {
            case "screen_count" -> value = jdbc.queryForObject("select count(*) from focus_screen_record where tenant_id=? and del_flag='0'" + (childId != null ? " and child_id=?" : ""), Long.class, childId != null ? new Object[]{t, childId} : new Object[]{t});
            case "assessment_count" -> value = jdbc.queryForObject("select count(*) from focus_assessment where tenant_id=? and del_flag='0'" + (childId != null ? " and child_id=?" : ""), Long.class, childId != null ? new Object[]{t, childId} : new Object[]{t});
            case "dtx_completion_rate" -> {
                Map<String, Object> s = dtxReportSummary(childId, null, null); value = s.get("completionRate");
            }
            case "home_task_checkin_rate" -> {
                Long total = jdbc.queryForObject("select count(*) from focus_home_task where tenant_id=? and del_flag='0'", Long.class, t);
                Long done = jdbc.queryForObject("select count(distinct task_id) from focus_home_task_checkin where tenant_id=?", Long.class, t);
                value = total == null || total == 0 ? 0 : Math.round(100.0 * (done == null ? 0 : done) / total);
            }
            case "classroom_observation_count" -> value = jdbc.queryForObject("select count(*) from focus_classroom_observation where tenant_id=? and del_flag='0'" + (childId != null ? " and child_id=?" : ""), Long.class, childId != null ? new Object[]{t, childId} : new Object[]{t});
            case "referral_count" -> value = jdbc.queryForObject("select count(*) from focus_cross_org_referral where tenant_id=? and del_flag='0'", Long.class, t);
            case "collab_team_count" -> value = jdbc.queryForObject("select count(*) from focus_collab_team where tenant_id=? and del_flag='0'", Long.class, t);
            default -> throw new ServiceException("该指标未接入计算引擎：" + metricCode, 403);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("metricCode", metricCode); out.put("name", JdbcKit.str(def, "name")); out.put("definitionText", JdbcKit.str(def, "definitionText"));
        out.put("formulaJson", JdbcKit.str(def, "formulaJson")); out.put("versionNo", JdbcKit.str(def, "versionNo")); out.put("unit", JdbcKit.str(def, "unit"));
        out.put("value", value); out.put("breakdown", breakdown); out.put("publishedOnly", true); out.put("rawSqlRejected", true);
        out.put("queriedAt", JdbcKit.now());
        return out;
    }

    /* ================= T53 区域看板 ================= */
    public Map<String, Object> regionDashboard(String from, String to) {
        String t = tenant();
        String f = StrUtil.blankToDefault(from, LocalDate.now().minusMonths(1).toString()), e = StrUtil.blankToDefault(to, LocalDate.now().toString());
        boolean platformReadonly = "000000".equals(t);
        String tf = platformReadonly ? "" : " and tenant_id=?";
        Object[] a1 = platformReadonly ? new Object[]{f + " 00:00:00", e + " 23:59:59"} : new Object[]{t, f + " 00:00:00", e + " 23:59:59"};
        Long screen = jdbc.queryForObject("select count(*) from focus_screen_record where del_flag='0' and create_time between ? and ?" + tf, Long.class, platformReadonly ? new Object[]{f + " 00:00:00", e + " 23:59:59"} : new Object[]{f + " 00:00:00", e + " 23:59:59", t});
        Long reports = jdbc.queryForObject("select count(*) from focus_report where del_flag='0' and create_time between ? and ?" + tf, Long.class, platformReadonly ? new Object[]{f + " 00:00:00", e + " 23:59:59"} : new Object[]{f + " 00:00:00", e + " 23:59:59", t});
        Long referrals = jdbc.queryForObject("select count(*) from focus_cross_org_referral where del_flag='0' and create_time between ? and ?" + tf, Long.class, platformReadonly ? new Object[]{f + " 00:00:00", e + " 23:59:59"} : new Object[]{f + " 00:00:00", e + " 23:59:59", t});
        Long accepted = jdbc.queryForObject("select count(*) from focus_cross_org_referral where del_flag='0' and status in ('3','4','5') and create_time between ? and ?" + tf, Long.class, platformReadonly ? new Object[]{f + " 00:00:00", e + " 23:59:59"} : new Object[]{f + " 00:00:00", e + " 23:59:59", t});
        Long resources = jdbc.queryForObject("select count(*) from focus_device where del_flag='0' and status='1'" + tf, Long.class, platformReadonly ? new Object[]{} : new Object[]{t});
        Long collab = jdbc.queryForObject("select count(*) from focus_collab_team where del_flag='0' and create_time between ? and ?" + tf, Long.class, platformReadonly ? new Object[]{f + " 00:00:00", e + " 23:59:59"} : new Object[]{f + " 00:00:00", e + " 23:59:59", t});
        Map<String, Object> avg = JdbcKit.one(jdbc, "select round(avg(timestampdiff(hour, create_time, update_time)),1) as avgHours from focus_cross_org_referral where del_flag='0' and status in ('3','4','5') and create_time between ? and ?" + tf,
            platformReadonly ? new Object[]{f + " 00:00:00", e + " 23:59:59"} : new Object[]{f + " 00:00:00", e + " 23:59:59", t});
        List<Map<String, Object>> closeReasons = JdbcKit.rows(jdbc, "select coalesce(close_type,'未关闭') as reason, count(*) as count from focus_cross_org_referral where del_flag='0' and close_type is not null and create_time between ? and ?" + tf + " group by close_type",
            platformReadonly ? new Object[]{f + " 00:00:00", e + " 23:59:59"} : new Object[]{f + " 00:00:00", e + " 23:59:59", t});
        long sample = (screen == null ? 0 : screen) + (referrals == null ? 0 : referrals);
        boolean suppressed = sample < 10;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("from", f); out.put("to", e); out.put("platformReadonly", platformReadonly); out.put("sampleCount", sample);
        out.put("suppressed", suppressed);
        if (suppressed) {
            out.put("suppressText", "样本不足");
            out.put("kpis", Map.of("screenCount", "样本不足", "conversionRate", "样本不足", "avgResponseHours", "样本不足", "resourceCount", "样本不足", "collabCount", "样本不足"));
            out.put("closeReasons", List.of());
        } else {
            long sc = screen == null ? 0 : screen, rf = referrals == null ? 0 : referrals, ac = accepted == null ? 0 : accepted;
            Map<String, Object> kpis = new LinkedHashMap<>();
            kpis.put("screenCount", sc); kpis.put("reportCount", reports == null ? 0 : reports);
            kpis.put("referralCount", rf); kpis.put("conversionRate", rf == 0 ? 0 : Math.round(100.0 * ac / rf) + "%");
            kpis.put("avgResponseHours", avg == null || avg.get("avgHours") == null ? 0 : avg.get("avgHours"));
            kpis.put("resourceCount", resources == null ? 0 : resources); kpis.put("collabCount", collab == null ? 0 : collab);
            out.put("kpis", kpis); out.put("closeReasons", closeReasons);
            out.put("avgResponseHours", kpis.get("avgResponseHours"));
        }
        out.put("sections", List.of("筛查量", "转化", "响应时长", "关闭原因", "资源", "协同"));
        return out;
    }

    /**
     * T53 区域指标日聚合：按租户（region_code=tenant_id）与全区域汇总行（000000）写入 focus_region_metric_daily。
     * 幂等：同一 stat_date + region_code 已存在则更新；返回写入行数。
     */
    public int aggregateRegionMetricDaily(LocalDate date) {
        LocalDate d = date == null ? LocalDate.now() : date;
        String ds = d.toString();
        return TenantHelper.ignore(() -> {
            List<String> tenants = new ArrayList<>();
            List<String> found = jdbc.queryForList(
                "select distinct tenant_id from focus_screen_record where del_flag='0' and date(create_time)=? "
                + "union select distinct tenant_id from focus_report where del_flag='0' and date(create_time)=? "
                + "union select distinct tenant_id from focus_cross_org_referral where del_flag='0' and date(create_time)=? "
                + "union select distinct tenant_id from focus_device where del_flag='0' "
                + "union select distinct tenant_id from focus_collab_team where del_flag='0' and date(create_time)=?",
                String.class, ds, ds, ds, ds);
            for (String t : found) if (StrUtil.isNotBlank(t) && !"000000".equals(t) && !tenants.contains(t)) tenants.add(t);
            int written = 0;
            Map<String, Object> sum = emptyMetric();
            for (String t : tenants) {
                Map<String, Object> m = metricForTenant(t, ds);
                String regionName = "租户 " + t;
                try {
                    List<String> names = jdbc.queryForList("select company_name from sys_tenant where tenant_id=? limit 1", String.class, t);
                    if (!names.isEmpty() && StrUtil.isNotBlank(names.get(0))) regionName = names.get(0);
                } catch (Exception ignored) {}
                upsertRegionMetric(d, t, regionName, m);
                written++;
                sum.put("screenCount", JdbcKit.lng(sum, "screenCount", 0) + JdbcKit.lng(m, "screenCount", 0));
                sum.put("reportCount", JdbcKit.lng(sum, "reportCount", 0) + JdbcKit.lng(m, "reportCount", 0));
                sum.put("referralCount", JdbcKit.lng(sum, "referralCount", 0) + JdbcKit.lng(m, "referralCount", 0));
                sum.put("acceptedCount", JdbcKit.lng(sum, "acceptedCount", 0) + JdbcKit.lng(m, "acceptedCount", 0));
                sum.put("closedCount", JdbcKit.lng(sum, "closedCount", 0) + JdbcKit.lng(m, "closedCount", 0));
                sum.put("resourceCount", JdbcKit.lng(sum, "resourceCount", 0) + JdbcKit.lng(m, "resourceCount", 0));
                sum.put("collabCount", JdbcKit.lng(sum, "collabCount", 0) + JdbcKit.lng(m, "collabCount", 0));
            }
            Map<String, Object> all = metricForDateAll(ds);
            // 汇总行直接按全库当日口径计算，避免租户级平均时长被简单平均
            upsertRegionMetric(d, "000000", "全部区域", all);
            written++;
            return written;
        });
    }

    private Map<String, Object> emptyMetric() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("screenCount", 0L); m.put("reportCount", 0L); m.put("referralCount", 0L); m.put("acceptedCount", 0L);
        m.put("closedCount", 0L); m.put("avgResponseHours", 0.0); m.put("resourceCount", 0L); m.put("collabCount", 0L);
        m.put("closeReasonJson", "{}");
        return m;
    }

    private long qLong(String sql, Object... args) {
        Long n = jdbc.queryForObject(sql, Long.class, args);
        return n == null ? 0L : n;
    }

    private double qAvgHours(String sql, Object... args) {
        Map<String, Object> row = JdbcKit.one(jdbc, sql, args);
        if (row == null) return 0.0;
        Object v = row.get("avgHours");
        if (v == null) v = row.values().stream().filter(java.util.Objects::nonNull).findFirst().orElse(null);
        return v instanceof Number ? Math.round(((Number) v).doubleValue() * 100.0) / 100.0 : 0.0;
    }

    private String closeReasonsFor(String tenantId, String ds) {
        String sql = "select coalesce(close_type,'未关闭') as reason, count(*) as c from focus_cross_org_referral where del_flag='0' and close_type is not null and date(create_time)=?"
            + (tenantId == null ? "" : " and tenant_id=?") + " group by close_type";
        List<Map<String, Object>> rows = tenantId == null ? JdbcKit.rows(jdbc, sql, ds) : JdbcKit.rows(jdbc, sql, ds, tenantId);
        JSONObject o = new JSONObject();
        for (Map<String, Object> r : rows) o.set(JdbcKit.str(r, "reason", "未关闭"), JdbcKit.lng(r, "c", 0));
        return o.toString();
    }

    private Map<String, Object> metricForTenant(String t, String ds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("screenCount", qLong("select count(*) from focus_screen_record where del_flag='0' and tenant_id=? and date(create_time)=?", t, ds));
        m.put("reportCount", qLong("select count(*) from focus_report where del_flag='0' and tenant_id=? and date(create_time)=?", t, ds));
        m.put("referralCount", qLong("select count(*) from focus_cross_org_referral where del_flag='0' and tenant_id=? and date(create_time)=?", t, ds));
        m.put("acceptedCount", qLong("select count(*) from focus_cross_org_referral where del_flag='0' and tenant_id=? and status in ('3','4','5') and date(create_time)=?", t, ds));
        m.put("closedCount", qLong("select count(*) from focus_cross_org_referral where del_flag='0' and tenant_id=? and status='5' and date(create_time)=?", t, ds));
        m.put("avgResponseHours", qAvgHours("select round(avg(timestampdiff(hour, create_time, update_time)),2) as avgHours from focus_cross_org_referral where del_flag='0' and tenant_id=? and status in ('3','4','5') and date(create_time)=?", t, ds));
        m.put("resourceCount", qLong("select count(*) from focus_device where del_flag='0' and tenant_id=? and status='1'", t));
        m.put("collabCount", qLong("select count(*) from focus_collab_team where del_flag='0' and tenant_id=? and date(create_time)=?", t, ds));
        m.put("closeReasonJson", closeReasonsFor(t, ds));
        return m;
    }

    private Map<String, Object> metricForDateAll(String ds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("screenCount", qLong("select count(*) from focus_screen_record where del_flag='0' and date(create_time)=?", ds));
        m.put("reportCount", qLong("select count(*) from focus_report where del_flag='0' and date(create_time)=?", ds));
        m.put("referralCount", qLong("select count(*) from focus_cross_org_referral where del_flag='0' and date(create_time)=?", ds));
        m.put("acceptedCount", qLong("select count(*) from focus_cross_org_referral where del_flag='0' and status in ('3','4','5') and date(create_time)=?", ds));
        m.put("closedCount", qLong("select count(*) from focus_cross_org_referral where del_flag='0' and status='5' and date(create_time)=?", ds));
        m.put("avgResponseHours", qAvgHours("select round(avg(timestampdiff(hour, create_time, update_time)),2) as avgHours from focus_cross_org_referral where del_flag='0' and status in ('3','4','5') and date(create_time)=?", ds));
        m.put("resourceCount", qLong("select count(*) from focus_device where del_flag='0' and status='1'"));
        m.put("collabCount", qLong("select count(*) from focus_collab_team where del_flag='0' and date(create_time)=?", ds));
        m.put("closeReasonJson", closeReasonsFor(null, ds));
        return m;
    }

    private void upsertRegionMetric(LocalDate d, String regionCode, String regionName, Map<String, Object> m) {
        Map<String, Object> ex = JdbcKit.one(jdbc, "select id from focus_region_metric_daily where stat_date=? and region_code=?", d.toString(), regionCode);
        if (ex == null) {
            jdbc.update("insert into focus_region_metric_daily(id,stat_date,region_code,region_name,screen_count,report_count,referral_count,accepted_count,closed_count,avg_response_hours,resource_count,collab_count,close_reason_json,create_time) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                JdbcKit.id(), d.toString(), regionCode, regionName, JdbcKit.lng(m, "screenCount", 0), JdbcKit.lng(m, "reportCount", 0),
                JdbcKit.lng(m, "referralCount", 0), JdbcKit.lng(m, "acceptedCount", 0), JdbcKit.lng(m, "closedCount", 0),
                m.getOrDefault("avgResponseHours", 0.0), JdbcKit.lng(m, "resourceCount", 0), JdbcKit.lng(m, "collabCount", 0),
                JdbcKit.str(m, "closeReasonJson", "{}"), JdbcKit.now());
        } else {
            jdbc.update("update focus_region_metric_daily set region_name=?, screen_count=?, report_count=?, referral_count=?, accepted_count=?, closed_count=?, avg_response_hours=?, resource_count=?, collab_count=?, close_reason_json=?, create_time=? where id=?",
                regionName, JdbcKit.lng(m, "screenCount", 0), JdbcKit.lng(m, "reportCount", 0), JdbcKit.lng(m, "referralCount", 0),
                JdbcKit.lng(m, "acceptedCount", 0), JdbcKit.lng(m, "closedCount", 0), m.getOrDefault("avgResponseHours", 0.0),
                JdbcKit.lng(m, "resourceCount", 0), JdbcKit.lng(m, "collabCount", 0), JdbcKit.str(m, "closeReasonJson", "{}"), JdbcKit.now(), JdbcKit.lng(ex, "id", 0));
        }
    }

    /** 脱敏导出 Excel（HTML 表格 .xls 水印）+ 15 分钟下载链接。 */
    public Map<String, Object> exportRegion(String from, String to) {
        String t = tenant(); if ("000000".equals(t)) throw new ServiceException("平台租户 000000 为只读视角，不可导出业务明细", 403);
        Map<String, Object> dash = regionDashboard(from, to);
        String wm = "济南星语儿童发展中心 " + uname() + " " + JdbcKit.now() + " 脱敏导出";
        StringBuilder html = new StringBuilder("<html><meta charset='UTF-8'><body>");
        html.append("<table border='1'><tr><td colspan='4' style='color:#999'>").append(wm).append("</td></tr>");
        html.append("<tr><th>指标</th><th>数值</th></tr>");
        if (Boolean.TRUE.equals(dash.get("suppressed"))) {
            html.append("<tr><td>样本量</td><td>样本不足</td></tr>");
        } else {
            html.append("<tr><td>筛查量</td><td>").append(dash.get("kpis")).append("</td></tr>");
        }
        html.append("<tr><td>统计区间</td><td>").append(dash.get("from")).append(" ~ ").append(dash.get("to")).append("</td></tr>");
        html.append("</table></body></html>");
        String token = IdUtil.fastSimpleUUID();
        try {
            Path dir = Paths.get(exportDir).toAbsolutePath().normalize(); Files.createDirectories(dir);
            Files.writeString(dir.resolve(token + ".xls"), html.toString(), StandardCharsets.UTF_8);
        } catch (Exception e) { throw new ServiceException("导出文件生成失败", 500); }
        TenantHelper.ignore(() -> RedisUtils.setCacheObject("focus:region:export:" + token, t, Duration.ofMinutes(15)));
        String link = "/focus/region/export/download?token=" + token;
        String expiresAt = java.time.LocalDateTime.now().plusMinutes(15).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        audit.record(t, "region", "export", "region_dashboard", t, "区域看板脱敏导出", null, "{\"token\":\"" + token + "\",\"expireMinutes\":15}", "1", null, "15 分钟有效下载链接");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("link", link); out.put("token", token); out.put("expiresAt", expiresAt); out.put("watermark", wm);
        out.put("filename", "region-dashboard-" + dash.get("from") + "-" + dash.get("to") + ".xls");
        return out;
    }

    public Map<String, Object> downloadRegionExport(String token) {
        Object cache = TenantHelper.ignore(() -> RedisUtils.getCacheObject("focus:region:export:" + token));
        if (cache == null) throw new ServiceException("导出链接已过期（15 分钟有效）或不存在", 410);
        Path p = Paths.get(exportDir).toAbsolutePath().normalize().resolve(token + ".xls");
        try { return Map.of("bytes", Files.readAllBytes(p), "name", token + ".xls"); }
        catch (Exception e) { throw new ServiceException("导出文件不存在", 404); }
    }

    /* ================= T54 情景编辑器 / 开放接口 ================= */
    public List<Map<String, Object>> editorScenes() {
        return JdbcKit.rows(jdbc, "select id,scene_code,name,version_no,scene_type,carrier,status,difficulty_json,accessibility_json,script_json,template_id,create_time,update_time from focus_dtx_scene where tenant_id=? and del_flag='0' order by scene_code, create_time desc", tenant());
    }

    public Map<String, Object> editorTemplates() {
        List<Map<String, Object>> templates = new ArrayList<>();
        templates.add(Map.of("code", "DTX-VR-001", "name", "云朵超市", "carrier", "VR/2D", "nodes", List.of("问候", "选取商品", "等待轮次", "完成提示")));
        templates.add(Map.of("code", "DTX-VR-002", "name", "小小邮差", "carrier", "VR/2D", "nodes", List.of("取件", "送达", "重试", "完成")));
        templates.add(Map.of("code", "DTX-VR-003", "name", "情绪天气站", "carrier", "VR/2D", "nodes", List.of("识别情绪", "调节策略", "放松" )));
        return Map.of("templates", templates);
    }

    private String sceneTypeCode(String v) {
        if (v == null) return "1";
        if (v.matches("[1-3]")) return v;
        if (v.contains("GAME") || v.contains("游戏")) return "2";
        if (v.contains("DIALOG") || v.contains("对话")) return "3";
        return "1";
    }
    private String carrierCode(String v) {
        if (v == null) return "1";
        if (v.matches("[1-3]")) return v;
        if (v.contains("2D") || v.contains("桌面")) return "2";
        if (v.contains("平板") || v.contains("PAD")) return "3";
        return "1";
    }

    public Map<String, Object> saveSceneDraft(Map<String, Object> b) {
        String t = tenant(); String now = JdbcKit.now();
        String sceneCode = JdbcKit.str(b, "sceneCode", "").trim();
        String name = JdbcKit.str(b, "name", "新情景").trim();
        if (StrUtil.isBlank(sceneCode)) throw new ServiceException("sceneCode 必填", 400);
        if (!sceneCode.matches("DTX-VR-[0-9]{3}")) throw new ServiceException("情景编码格式应为 DTX-VR-00x", 400);
        int maxVer = 0;
        List<Map<String, Object>> vers = JdbcKit.rows(jdbc, "select version_no from focus_dtx_scene where tenant_id=? and scene_code=? and del_flag='0'", t, sceneCode);
        for (Map<String, Object> v : vers) { String vn = JdbcKit.str(v, "versionNo", "v1").replaceAll("[^0-9]", ""); try { maxVer = Math.max(maxVer, Integer.parseInt(vn)); } catch (Exception ignored) {} }
        String version = "v" + (maxVer + 1);
        long id = JdbcKit.id();
        JSONObject script = new JSONObject();
        script.set("dialogs", b.getOrDefault("nodes", List.of()));
        script.set("voice", b.getOrDefault("voice", Map.of("enabled", true, "speed", 1.0)));
        script.set("accessibility", b.getOrDefault("accessibility", Map.of("noCountdown", true, "noRanking", true, "noPenalty", true)));
        jdbc.update("""
            insert into focus_dtx_scene(id,tenant_id,scene_code,name,version_no,scene_type,target_skills_json,carrier,age_range,duration_min,script_json,difficulty_json,completion_rule,assets_license_json,accessibility_json,sensitivity_version,status,template_id,is_simulated,del_flag,create_by,create_time)
            values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'sensitivity-v1','0',?,'1','0',?,?)
            """, id, t, sceneCode, name, version, sceneTypeCode(JdbcKit.str(b, "sceneType", "1")), JdbcKit.str(b, "targetSkills", "[]"),
            carrierCode(JdbcKit.str(b, "carrier", "VR/2D")), JdbcKit.str(b, "ageRange", "6-10"), JdbcKit.lng(b, "durationMin", 5), script.toString(),
            JSONUtil.toJsonStr(b.getOrDefault("difficulty", Map.of("level", 1))), JdbcKit.str(b, "completionRule", "完成 3 轮互动"),
            "{}", JSONUtil.toJsonStr(b.getOrDefault("accessibility", Map.of("noCountdown", true))), JdbcKit.lng(b, "templateId", 0) > 0 ? JdbcKit.lng(b, "templateId", 0) : null, uid(), now);
        audit.record(t, "dtx_editor", "draft", "dtx_scene", String.valueOf(id), sceneCode + " " + version, null, script.toString(), "1", null, "新草稿版本不影响在用版本");
        Map<String, Object> out = JdbcKit.one(jdbc, "select id,scene_code,name,version_no,status,script_json,accessibility_json,completion_rule from focus_dtx_scene where id=?", id);
        out.put("affectsInUseVersion", false);
        return out;
    }

    public Map<String, Object> previewScene(long id) {
        Map<String, Object> sc = JdbcKit.one(jdbc, "select * from focus_dtx_scene where id=? and del_flag='0'", id);
        if (sc == null) throw new ServiceException("情景不存在", 404);
        Map<String, Object> out = new LinkedHashMap<>(sc);
        out.put("previewMode", "2D 降级预览");
        out.put("noCountdown", true); out.put("noRanking", true); out.put("noPenalty", true);
        return out;
    }

    public Map<String, Object> submitScene(long id) {
        Map<String, Object> sc = JdbcKit.one(jdbc, "select * from focus_dtx_scene where id=? and tenant_id=? and del_flag='0'", id, tenant());
        if (sc == null) throw new ServiceException("情景不存在", 404);
        if (!"0".equals(JdbcKit.str(sc, "status"))) throw new ServiceException("仅草稿可提交审核", 400);
        jdbc.update("update focus_dtx_scene set status='1', review_record_json=?, update_by=?, update_time=? where id=?",
            "{\"submittedAt\":\"" + JdbcKit.now() + "\",\"submittedBy\":" + uid() + "}", uid(), JdbcKit.now(), id);
        audit.record(tenant(), "dtx_editor", "submit", "dtx_scene", String.valueOf(id), JdbcKit.str(sc, "sceneCode"), null, "{\"status\":\"1\"}", "1", null, "提交审核");
        return JdbcKit.one(jdbc, "select * from focus_dtx_scene where id=?", id);
    }

    /** 开放接口文档 JSON / Markdown 与字段映射/模板。 */
    public Map<String, Object> openApiDoc(String format) {
        List<Map<String, Object>> endpoints = List.of(
            Map.of("group", "家长端", "method", "GET", "path", "/api/parent/me", "desc", "家长账号与隐私状态"),
            Map.of("group", "教师端", "method", "POST", "path", "/api/teacher/quick", "desc", "课堂快评提交（syncKey 幂等）"),
            Map.of("group", "儿童端", "method", "POST", "path", "/focus/child-api/dtx/sessions/{id}/dialog", "desc", "数字疗法 NPC 对话"),
            Map.of("group", "管理端", "method", "GET", "path", "/focus/datahub/metric/query?metricCode=", "desc", "已发布指标口径查询"),
            Map.of("group", "开放接口", "method", "GET", "path", "/focus/platform/open-api/templates/child", "desc", "儿童档案导入模板下载"));
        List<Map<String, Object>> fields = List.of(
            Map.of("field", "childNo", "required", true, "desc", "儿童编号 C-000001"),
            Map.of("field", "name", "required", true, "desc", "儿童姓名"),
            Map.of("field", "guardianPhone", "required", true, "desc", "监护人手机号（脱敏存储）"),
            Map.of("field", "consentSigned", "required", true, "desc", "知情同意是否已签署"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("version", "2.0-draft"); out.put("status", "草案（P2）"); out.put("endpoints", endpoints); out.put("fieldMapping", fields);
        out.put("template", "child-import-template.csv");
        if ("md".equalsIgnoreCase(format)) {
            StringBuilder md = new StringBuilder("# 儿童智能评估与游戏化康复系统 OpenAPI（2.0 草案）\n\n## 接口清单\n\n| 分组 | 方法 | 路径 | 说明 |\n|---|---|---|---|\n");
            for (Map<String, Object> e : endpoints) md.append("| ").append(e.get("group")).append(" | ").append(e.get("method")).append(" | `").append(e.get("path")).append("` | ").append(e.get("desc")).append(" |\n");
            md.append("\n## 儿童档案字段映射\n\n| 字段 | 必填 | 说明 |\n|---|---|---|\n");
            for (Map<String, Object> f : fields) md.append("| ").append(f.get("field")).append(" | ").append(Boolean.TRUE.equals(f.get("required")) ? "是" : "否").append(" | ").append(f.get("desc")).append(" |\n");
            md.append("\n> 导出文件均带水印与操作人审计；正式上线前以平台发布版本为准。\n");
            out.put("markdown", md.toString());
        }
        return out;
    }

    public Map<String, Object> openApiTemplate(String type) {
        String t = tenant();
        String csv;
        if ("assessment".equalsIgnoreCase(type)) {
            csv = "childNo,assessmentType,assessDate,dimension1,dimension2,dimension3\nC-000001,INITIAL,2026-12-23,3,4,3\n";
        } else if ("dtx".equalsIgnoreCase(type)) {
            csv = "childNo,sceneCode,cycles,durationMin,startDate\nC-000001,DTX-VR-001,8,5,2026-12-23\n";
        } else {
            csv = "childNo,name,guardianPhone,consentSigned\nC-000001,示例儿童,13800000000,true\n";
        }
        return Map.of("filename", ("assessment".equalsIgnoreCase(type) ? "assessment" : "dtx".equalsIgnoreCase(type) ? "dtx" : "child") + "-import-template.csv",
            "content", "\uFEFF" + csv, "fields", openApiDoc("json").get("fieldMapping"));
    }
}

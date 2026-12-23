package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusFamilyBinding;
import org.dromara.focus.domain.FocusFamilyGuardian;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusReport;
import org.dromara.focus.domain.bo.FocusParentSignBo;
import org.dromara.focus.domain.vo.FocusParentPlanVo;
import org.dromara.focus.domain.vo.FocusParentReportVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusFamilyBindingMapper;
import org.dromara.focus.mapper.FocusFamilyGuardianMapper;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusReportMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusParentReportService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 家长端报告 / 计划只读脱敏查看、在线签字确认与家庭周摘要（T34 / F17.6 / F17.9 / AC-51 / AC-53）。
 */
@Service
@RequiredArgsConstructor
public class FocusParentReportServiceImpl implements IFocusParentReportService {

    public static final String PARENT_COMPLIANCE = "本内容为家长版摘要，仅供家庭照护参考，不构成医学诊断；如有疑问请联系机构专业人员。";
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final FocusFamilyGuardianMapper guardianMapper;
    private final FocusFamilyBindingMapper bindingMapper;
    private final FocusChildMapper childMapper;
    private final FocusReportMapper reportMapper;
    private final FocusIepPlanMapper planMapper;
    private final FocusIepGoalMapper goalMapper;
    private final JdbcTemplate jdbcTemplate;
    private final AuditRecorder auditRecorder;

    // ==================== 报告 ====================

    @Override
    public List<FocusParentReportVo> reports(Long guardianId, Long childId) {
        FocusFamilyGuardian guardian = requireGuardian(guardianId);
        List<FocusFamilyBinding> bindings = activeBindings(guardianId);
        Set<Long> bound = bindings.stream().map(FocusFamilyBinding::getChildId).collect(Collectors.toSet());
        if (bound.isEmpty()) {
            return new ArrayList<>();
        }
        if (childId != null && !bound.contains(childId)) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        Set<Long> ids = childId != null ? Set.of(childId) : bound;
        List<FocusReport> rows = TenantHelper.ignore(() -> reportMapper.selectList(
            Wrappers.<FocusReport>lambdaQuery()
                .in(FocusReport::getChildId, ids)
                .eq(FocusReport::getStatus, "2")
                .eq(FocusReport::getDelFlag, "0")
                .orderByDesc(FocusReport::getSignedAt)
                .orderByDesc(FocusReport::getId)
                .last("limit 50")));
        List<FocusParentReportVo> out = new ArrayList<>();
        for (FocusReport r : rows) {
            out.add(toReportVo(r, null, boundChild(r.getChildId())));
        }
        return out;
    }

    @Override
    public FocusParentReportVo reportDetail(Long guardianId, Long reportId) {
        requireGuardian(guardianId);
        FocusReport r = TenantHelper.ignore(() -> reportMapper.selectById(reportId));
        if (r == null || "1".equals(r.getDelFlag())) {
            throw new ServiceException("报告不存在", 404);
        }
        FocusFamilyBinding binding = requireBinding(guardianId, r.getChildId());
        if (!"2".equals(r.getStatus())) {
            throw new ServiceException("报告尚未签发，家长端不可查看", 404);
        }
        return toReportVo(r, buildReportSnapshot(r, binding), boundChild(r.getChildId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusParentReportVo signReport(Long guardianId, Long reportId, FocusParentSignBo bo) {
        FocusFamilyGuardian guardian = requireGuardian(guardianId);
        FocusReport r = TenantHelper.ignore(() -> reportMapper.selectById(reportId));
        if (r == null || "1".equals(r.getDelFlag())) {
            throw new ServiceException("报告不存在", 404);
        }
        FocusFamilyBinding binding = requirePrimary(guardianId, r.getChildId());
        if (!"2".equals(r.getStatus())) {
            throw new ServiceException("报告尚未签发，不可签字", 40904);
        }
        if (StrUtil.isNotBlank(r.getParentSignJson())) {
            throw new ServiceException("报告已签字确认，请勿重复提交", 40904);
        }
        Map<String, Object> sign = buildSign(guardian, bo);
        String before = r.getParentSignJson();
        r.setParentSignJson(JSONUtil.toJsonStr(sign));
        r.setUpdateTime(new Date());
        TenantHelper.ignore(() -> reportMapper.updateById(r));
        auditRecorder.recordParent(r.getTenantId(), "parent", "sign_report", "report", String.valueOf(r.getId()),
            r.getReportNo(), before, JSONUtil.toJsonStr(sign), "1", null,
            "家长在线签字确认报告（" + ("handwriting".equals(sign.get("method")) ? "手写签名" : "勾选确认") + "）");
        return toReportVo(r, buildReportSnapshot(r, binding), boundChild(r.getChildId()));
    }

    // ==================== 计划 ====================

    @Override
    public List<FocusParentPlanVo> plans(Long guardianId, Long childId) {
        requireGuardian(guardianId);
        Set<Long> bound = activeBindings(guardianId).stream().map(FocusFamilyBinding::getChildId).collect(Collectors.toSet());
        if (bound.isEmpty()) {
            return new ArrayList<>();
        }
        if (childId != null && !bound.contains(childId)) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        Set<Long> ids = childId != null ? Set.of(childId) : bound;
        List<FocusIepPlan> rows = TenantHelper.ignore(() -> planMapper.selectList(
            Wrappers.<FocusIepPlan>lambdaQuery()
                .in(FocusIepPlan::getChildId, ids)
                .eq(FocusIepPlan::getIsCurrent, "1")
                .eq(FocusIepPlan::getDelFlag, "0")
                .in(FocusIepPlan::getStatus, Arrays.asList("2", "3", "4", "5", "6"))
                .orderByDesc(FocusIepPlan::getUpdateTime)
                .orderByDesc(FocusIepPlan::getId)
                .last("limit 50")));
        List<FocusParentPlanVo> out = new ArrayList<>();
        for (FocusIepPlan p : rows) {
            out.add(toPlanVo(p, boundChild(p.getChildId()), true));
        }
        return out;
    }

    @Override
    public FocusParentPlanVo planDetail(Long guardianId, Long planId) {
        requireGuardian(guardianId);
        FocusIepPlan p = TenantHelper.ignore(() -> planMapper.selectById(planId));
        if (p == null || "1".equals(p.getDelFlag())) {
            throw new ServiceException("计划不存在", 404);
        }
        requireBinding(guardianId, p.getChildId());
        if (!List.of("2", "3", "4", "5", "6").contains(StrUtil.blankToDefault(p.getStatus(), ""))) {
            throw new ServiceException("计划尚未发布，家长端不可查看", 404);
        }
        return toPlanVo(p, boundChild(p.getChildId()), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusParentPlanVo signPlan(Long guardianId, Long planId, FocusParentSignBo bo) {
        FocusFamilyGuardian guardian = requireGuardian(guardianId);
        FocusIepPlan p = TenantHelper.ignore(() -> planMapper.selectById(planId));
        if (p == null || "1".equals(p.getDelFlag())) {
            throw new ServiceException("计划不存在", 404);
        }
        FocusFamilyBinding binding = requirePrimary(guardianId, p.getChildId());
        if (!List.of("2", "3", "4", "5").contains(StrUtil.blankToDefault(p.getStatus(), ""))) {
            throw new ServiceException("当前计划状态不可签字", 40904);
        }
        JSONObject record = StrUtil.isBlank(p.getSignRecordJson()) ? new JSONObject() : JSONUtil.parseObj(p.getSignRecordJson());
        if (record.containsKey("parentSign") && record.get("parentSign") != null) {
            throw new ServiceException("计划已由家长签字确认，请勿重复提交", 40904);
        }
        Map<String, Object> sign = buildSign(guardian, bo);
        String before = p.getSignRecordJson();
        record.set("parentSign", sign);
        p.setSignRecordJson(record.toString());
        p.setUpdateTime(new Date());
        TenantHelper.ignore(() -> planMapper.updateById(p));
        auditRecorder.recordParent(p.getTenantId(), "parent", "sign_plan", "plan", String.valueOf(p.getId()),
            p.getPlanNo(), before, JSONUtil.toJsonStr(sign), "1", null,
            "家长在线签字确认计划（" + ("handwriting".equals(sign.get("method")) ? "手写签名" : "勾选确认") + "）");
        return toPlanVo(p, boundChild(p.getChildId()), false);
    }

    // ==================== 家庭周摘要 ====================

    @Override
    public Map<String, Object> familySummary(Long guardianId, Long childId, LocalDate weekStart) {
        requireGuardian(guardianId);
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        FocusFamilyBinding binding = requireBinding(guardianId, childId);
        return computeSummary(childId, weekStart, binding);
    }

    private Map<String, Object> computeSummary(Long childId, LocalDate weekStart, FocusFamilyBinding binding) {
        LocalDate start = weekStart == null ? LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) : weekStart;
        LocalDate end = start.plusDays(6);
        Timestamp from = Timestamp.valueOf(start.atStartOfDay());
        Timestamp to = Timestamp.valueOf(end.plusDays(1).atStartOfDay());
        int taskCount = count("select count(*) from focus_home_task where child_id = ? and del_flag = '0' and create_time >= ? and create_time < ?", childId, from, to);
        int checkinCount = count("select count(*) from focus_home_task_checkin c join focus_home_task t on c.task_id = t.id where t.child_id = ? and c.del_flag = '0' and t.del_flag = '0' and c.checkin_at >= ? and c.checkin_at < ?", childId, from, to);
        int completedCount = count("select count(*) from focus_home_task_checkin c join focus_home_task t on c.task_id = t.id where t.child_id = ? and c.del_flag = '0' and t.del_flag = '0' and c.completion = '1' and c.checkin_at >= ? and c.checkin_at < ?", childId, from, to);
        int commentCount = count("select count(*) from focus_home_task_comment cm join focus_home_task t on cm.task_id = t.id where t.child_id = ? and cm.del_flag = '0' and t.del_flag = '0' and cm.author_id > 0 and cm.create_time >= ? and cm.create_time < ?", childId, from, to);
        int observationCount = count("select count(*) from focus_family_observation where child_id = ? and del_flag = '0' and create_time >= ? and create_time < ?", childId, from, to);
        int reviewedObservationCount = count("select count(*) from focus_family_observation where child_id = ? and del_flag = '0' and status = '2' and create_time >= ? and create_time < ?", childId, from, to);
        double rate = checkinCount == 0 ? 0.0 : Math.round(completedCount * 1000.0 / checkinCount) / 10.0;
        List<String> tags = jdbcTemplate.query(
            "select behavior_tags_json from focus_family_observation where child_id = ? and del_flag = '0' and create_time >= ? and create_time < ? and behavior_tags_json is not null",
            (rs, n) -> rs.getString(1), childId, from, to);
        Map<String, Integer> tagCounts = new HashMap<>();
        for (String json : tags) {
            if (StrUtil.isBlank(json)) continue;
            try {
                for (Object o : JSONUtil.parseArray(json)) {
                    String code = String.valueOf(o);
                    tagCounts.merge(code, 1, Integer::sum);
                }
            } catch (Exception ignored) { }
        }
        List<Map<String, Object>> topTags = tagCounts.entrySet().stream()
            .sorted((a, b) -> b.getValue() - a.getValue()).limit(3)
            .map(e -> { Map<String, Object> m = new LinkedHashMap<>(); m.put("code", e.getKey()); m.put("label", behaviorLabel(e.getKey())); m.put("count", e.getValue()); return m; })
            .toList();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("childId", childId);
        out.put("childNo", binding == null ? null : boundChild(childId).getChildNo());
        out.put("childNameMask", binding == null ? "**" : maskName(boundChild(childId).getName()));
        out.put("weekStart", start.toString());
        out.put("weekEnd", end.toString());
        out.put("taskCount", taskCount);
        out.put("checkinCount", checkinCount);
        out.put("completedCount", completedCount);
        out.put("completionRate", rate);
        out.put("commentCount", commentCount);
        out.put("observationCount", observationCount);
        out.put("reviewedObservationCount", reviewedObservationCount);
        out.put("topTags", topTags);
        out.put("summaryText", "本周共下发家庭任务 " + taskCount + " 项，打卡 " + checkinCount + " 次（全部完成 "
            + completedCount + " 次，完成率 " + rate + "%），治疗师点评 " + commentCount + " 条，家长提交观察 "
            + observationCount + " 条。");
        out.put("compliance", PARENT_COMPLIANCE);
        return out;
    }

    private int count(String sql, Object... args) {
        Integer v = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return v == null ? 0 : v;
    }

    // ==================== 通知元信息 ====================

    @Override
    public Map<String, Object> notifyMeta(Long guardianId) {
        FocusFamilyGuardian g = requireGuardian(guardianId);
        Map<String, Object> pref = parsePref(g.getNotifyPrefJson());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("guardianId", guardianId);
        out.putAll(pref);
        out.put("quietNow", isQuietNow(pref));
        out.put("serverTime", LocalDateTime.now().format(DT));
        out.put("boundChildren", activeBindings(guardianId).size());
        return out;
    }

    public static Map<String, Object> parsePref(String json) {
        Map<String, Object> pref = new LinkedHashMap<>();
        pref.put("enabled", true);
        pref.put("frequency", "daily");
        pref.put("quietStart", "21:00");
        pref.put("quietEnd", "08:00");
        pref.put("inappEnabled", true);
        pref.put("templateEnabled", true);
        if (StrUtil.isNotBlank(json)) {
            try {
                JSONObject obj = JSONUtil.parseObj(json);
                for (String key : obj.keySet()) pref.put(key, obj.get(key));
            } catch (Exception ignored) { }
        }
        return pref;
    }

    public static boolean isQuietNow(Map<String, Object> pref) {
        try {
            LocalTime now = LocalTime.now();
            LocalTime s = LocalTime.parse(String.valueOf(pref.getOrDefault("quietStart", "21:00")));
            LocalTime e = LocalTime.parse(String.valueOf(pref.getOrDefault("quietEnd", "08:00")));
            if (s.equals(e)) return false;
            if (s.isBefore(e)) return !now.isBefore(s) && now.isBefore(e);
            return !now.isBefore(s) || now.isBefore(e);
        } catch (Exception ex) {
            return false;
        }
    }

    // ==================== 内部辅助 ====================

    private Map<String, Object> buildSign(FocusFamilyGuardian guardian, FocusParentSignBo bo) {
        if (bo == null || !Boolean.TRUE.equals(bo.getConfirm())) {
            throw new ServiceException("请先勾选确认后再签字", 400);
        }
        String method = StrUtil.blankToDefault(StrUtil.trim(bo.getMethod()), "checkbox");
        if (!List.of("checkbox", "handwriting").contains(method)) {
            throw new ServiceException("签字方式不合法（checkbox / handwriting）", 400);
        }
        String fileId = StrUtil.trimToNull(bo.getSignImageFileId());
        if ("handwriting".equals(method)) {
            if (fileId == null) throw new ServiceException("手写签名须上传签字图片", 400);
            if (fileId.contains("/") || fileId.contains("\\") || fileId.contains("..") || fileId.length() > 120) {
                throw new ServiceException("签字图片标识不合法", 400);
            }
        }
        String name = StrUtil.blankToDefault(StrUtil.trimToNull(bo.getGuardianName()), guardian.getName());
        if (StrUtil.isBlank(name)) name = "监护人";
        if (name.length() > 50) throw new ServiceException("签字人姓名过长", 400);
        Map<String, Object> sign = new LinkedHashMap<>();
        sign.put("guardianId", guardian.getId());
        sign.put("guardianName", name);
        sign.put("relation", guardian.getRelation());
        sign.put("method", method);
        sign.put("methodLabel", "handwriting".equals(method) ? "手写签名" : "勾选确认");
        sign.put("signImageFileId", "handwriting".equals(method) ? fileId : null);
        sign.put("signedAt", LocalDateTime.now().format(DT));
        sign.put("confirm", true);
        return sign;
    }

    private FocusParentReportVo toReportVo(FocusReport r, Map<String, Object> snapshot, FocusChild child) {
        FocusParentReportVo vo = new FocusParentReportVo();
        vo.setId(r.getId());
        vo.setReportNo(r.getReportNo());
        vo.setChildId(r.getChildId());
        if (child != null) {
            vo.setChildNo(child.getChildNo());
            vo.setChildNameMask(maskName(child.getName()));
        }
        vo.setReportType(r.getReportType());
        vo.setReportTypeLabel(switch (StrUtil.blankToDefault(r.getReportType(), "")) {
            case "1" -> "阶段报告"; case "2" -> "结案报告"; case "3" -> "评估报告"; case "4" -> "家长版报告"; default -> "报告";
        });
        vo.setPeriodStart(r.getPeriodStart());
        vo.setPeriodEnd(r.getPeriodEnd());
        vo.setSignedAt(r.getSignedAt());
        vo.setSuggestions(r.getSuggestions());
        vo.setStatus(r.getStatus());
        vo.setStatusLabel("2".equals(r.getStatus()) ? "已签发" : "未签发");
        Map<String, Object> sign = parseMap(r.getParentSignJson());
        vo.setParentSign(sign);
        vo.setParentSigned(!sign.isEmpty());
        vo.setSnapshot(snapshot);
        vo.setCompliance(PARENT_COMPLIANCE);
        return vo;
    }

    private Map<String, Object> buildReportSnapshot(FocusReport r, FocusFamilyBinding binding) {
        Map<String, Object> out = new LinkedHashMap<>();
        FocusChild child = boundChild(r.getChildId());
        Map<String, Object> childSafe = new LinkedHashMap<>();
        if (child != null) {
            childSafe.put("childNo", child.getChildNo());
            childSafe.put("nameMask", maskName(child.getName()));
        }
        out.put("child", childSafe);
        if (StrUtil.isNotBlank(r.getSnapshotJson())) {
            try {
                JSONObject raw = JSONUtil.parseObj(r.getSnapshotJson());
                for (String key : List.of("plan", "period", "assessments", "dimensions", "radar", "goals", "training", "family", "trend", "suggestions", "compliance", "summary")) {
                    if (raw.containsKey(key)) out.put(key, raw.get(key));
                }
            } catch (Exception ignored) { }
        }
        if (!out.containsKey("summary")) {
            out.put("summary", StrUtil.blankToDefault(r.getSuggestions(), "本期无更多摘要内容，请结合专业人员解读。"));
        }
        LocalDate week = r.getPeriodEnd() == null ? null : r.getPeriodEnd().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        out.put("familySummary", computeSummary(r.getChildId(), week, binding));
        out.put("parentSign", parseMap(r.getParentSignJson()));
        out.put("compliance", PARENT_COMPLIANCE);
        return out;
    }

    private FocusParentPlanVo toPlanVo(FocusIepPlan p, FocusChild child, boolean withGoals) {
        FocusParentPlanVo vo = new FocusParentPlanVo();
        vo.setId(p.getId());
        vo.setPlanNo(p.getPlanNo());
        vo.setPlanType(p.getPlanType());
        vo.setPlanTypeLabel(switch (StrUtil.blankToDefault(p.getPlanType(), "")) {
            case "2" -> "IRP 个别化康复计划"; case "3" -> "送教上门教育康复方案"; default -> "IEP 个别化教育计划";
        });
        vo.setVersionNo(p.getVersionNo());
        vo.setChildId(p.getChildId());
        if (child != null) { vo.setChildNo(child.getChildNo()); vo.setChildNameMask(maskName(child.getName())); }
        vo.setCycleStart(p.getCycleStart());
        vo.setCycleEnd(p.getCycleEnd());
        vo.setStatus(p.getStatus());
        vo.setStatusLabel(planStatusLabel(p.getStatus()));
        vo.setSummary(p.getSummary());
        vo.setNextReviewDate(p.getNextReviewDate());
        vo.setEffectiveAt(p.getEffectiveAt());
        Map<String, Object> record = parseMap(p.getSignRecordJson());
        Map<String, Object> parentSign = record.get("parentSign") instanceof Map<?, ?> m ? castMap(m) : new LinkedHashMap<>();
        vo.setParentSign(parentSign);
        vo.setParentSigned(!parentSign.isEmpty());
        vo.setGuardianSign(record.get("guardianSign") instanceof Map<?, ?> m ? castMap(m) : null);
        vo.setOrgSign(record.get("orgSign") instanceof Map<?, ?> m ? castMap(m) : null);
        vo.setCanSign(List.of("2", "3", "4", "5").contains(StrUtil.blankToDefault(p.getStatus(), "")) && parentSign.isEmpty());
        vo.setCompliance(PARENT_COMPLIANCE);
        if (withGoals) {
            List<FocusIepGoal> goals = TenantHelper.ignore(() -> goalMapper.selectList(
                Wrappers.<FocusIepGoal>lambdaQuery().eq(FocusIepGoal::getPlanId, p.getId()).eq(FocusIepGoal::getDelFlag, "0")
                    .orderByAsc(FocusIepGoal::getSortOrder).orderByAsc(FocusIepGoal::getId)));
            List<Map<String, Object>> gs = new ArrayList<>();
            for (FocusIepGoal g : goals) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", g.getId());
                m.put("goalNo", g.getGoalNo());
                m.put("goalType", g.getGoalType());
                m.put("goalTypeLabel", "1".equals(g.getGoalType()) ? "长期目标" : "短期目标");
                m.put("dimensionCode", g.getDimensionCode());
                m.put("goalDesc", g.getGoalDesc());
                m.put("baselineValue", g.getBaselineValue());
                m.put("targetValue", g.getTargetValue());
                m.put("measureMethod", g.getMeasureMethod());
                m.put("measureMethodLabel", measureMethodLabel(g.getMeasureMethod()));
                m.put("measureFreq", g.getMeasureFreq());
                m.put("startDate", g.getStartDate());
                m.put("endDate", g.getEndDate());
                m.put("status", g.getStatus());
                m.put("statusLabel", goalStatusLabel(g.getStatus()));
                gs.add(m);
            }
            vo.setGoals(gs);
        }
        return vo;
    }

    private static Map<String, Object> castMap(Map<?, ?> m) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : m.entrySet()) out.put(String.valueOf(e.getKey()), e.getValue());
        return out;
    }

    private Map<String, Object> parseMap(String json) {
        if (StrUtil.isBlank(json)) return new LinkedHashMap<>();
        try {
            JSONObject o = JSONUtil.parseObj(json);
            return castMap(o);
        } catch (Exception e) { return new LinkedHashMap<>(); }
    }

    private FocusFamilyGuardian requireGuardian(Long guardianId) {
        FocusFamilyGuardian g = guardianId == null ? null : TenantHelper.ignore(() -> guardianMapper.selectById(guardianId));
        if (g == null || "1".equals(g.getDelFlag()) || !"1".equals(g.getStatus())) {
            throw FocusErrorCode.PARENT_ACCOUNT_INVALID.exception();
        }
        return g;
    }

    private List<FocusFamilyBinding> activeBindings(Long guardianId) {
        return TenantHelper.ignore(() -> bindingMapper.selectList(
            Wrappers.<FocusFamilyBinding>lambdaQuery().eq(FocusFamilyBinding::getGuardianId, guardianId)
                .eq(FocusFamilyBinding::getStatus, "1").eq(FocusFamilyBinding::getDelFlag, "0")));
    }

    private FocusFamilyBinding requireBinding(Long guardianId, Long childId) {
        List<FocusFamilyBinding> list = activeBindings(guardianId);
        FocusFamilyBinding b = list.stream().filter(x -> childId != null && childId.equals(x.getChildId())).findFirst().orElse(null);
        if (b == null) throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        return b;
    }

    private FocusFamilyBinding requirePrimary(Long guardianId, Long childId) {
        FocusFamilyBinding b = requireBinding(guardianId, childId);
        if (!"1".equals(b.getIsPrimary())) throw FocusErrorCode.PARENT_NOT_PRIMARY.exception();
        return b;
    }

    private FocusChild boundChild(Long childId) {
        return childId == null ? null : TenantHelper.ignore(() -> childMapper.selectById(childId));
    }

    private static String maskName(String name) {
        if (StrUtil.isBlank(name)) return "**";
        String t = name.trim();
        return t.substring(0, 1) + "**";
    }

    private static String behaviorLabel(String code) {
        return switch (code == null ? "" : code) {
            case "1" -> "注意力"; case "2" -> "情绪"; case "3" -> "配合度";
            case "4" -> "主动沟通"; case "5" -> "运动表现"; case "6" -> "其他"; default -> code;
        };
    }

    private static String planStatusLabel(String s) {
        return switch (s == null ? "" : s) {
            case "0" -> "草稿"; case "1" -> "待审议"; case "2" -> "待签字"; case "3" -> "已生效";
            case "4" -> "执行中"; case "5" -> "待复评"; case "6" -> "已结案"; case "7" -> "已修订"; default -> s;
        };
    }

    private static String measureMethodLabel(String code) {
        if (code == null) {
            return null;
        }
        return switch (code) {
            case "1" -> "观察量表";
            case "2" -> "次数记录";
            case "3" -> "测试";
            case "4" -> "其他";
            default -> code;
        };
    }

    private static String goalStatusLabel(String s) {
        return switch (s == null ? "" : s) {
            case "0" -> "未开始"; case "1" -> "进行中"; case "2" -> "已达成"; case "3" -> "未达成"; default -> s;
        };
    }
}

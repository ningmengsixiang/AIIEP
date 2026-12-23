package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusDtxRxService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 数字疗法处方：有效同意位32、IEP 生效短期目标、已上架场景快照、频次/时长≤30/周期校验与状态机。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusDtxRxServiceImpl implements IFocusDtxRxService {

    private static final Map<String, String> STATUS = Map.of("0", "草稿", "1", "执行中", "2", "已完成", "3", "已停用");
    private static final SecureRandom RND = new SecureRandom();

    private final JdbcTemplate jdbc;
    private final AuditRecorder audit;
    private final BizNoGenerator bizNo;

    @Override
    public TableDataInfo<Map<String, Object>> page(Map<String, Object> query, PageQuery pageQuery) {
        String tenantId = currentTenant();
        Map<String, Object> q = query == null ? Map.of() : query;
        StringBuilder where = new StringBuilder(" where p.tenant_id = ? and p.del_flag = '0'");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        String status = StrUtil.trimToNull(str(q.get("status")));
        if (status != null) { where.append(" and p.status = ?"); args.add(status); }
        String kw = StrUtil.trimToNull(str(q.get("keyword")));
        if (kw != null) {
            where.append(" and (p.rx_no like ? or c.name like ? or c.child_no like ?)");
            args.add("%" + kw + "%"); args.add("%" + kw + "%"); args.add("%" + kw + "%");
        }
        Long childId = longObj(q.get("childId"));
        if (childId != null) { where.append(" and p.child_id = ?"); args.add(childId); }
        Integer total = jdbc.queryForObject("select count(*) from focus_dtx_prescription p left join focus_child c on c.id = p.child_id " + where,
            Integer.class, args.toArray());
        long current = pageQuery == null || pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum();
        long size = pageQuery == null || pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize();
        if (current < 1) current = 1;
        if (size < 1 || size > 300) size = 10;
        List<Object> qa = new ArrayList<>(args);
        qa.add((current - 1) * size); qa.add(size);
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select p.*, c.name as child_name, c.child_no, u.nick_name as prescriber_name, "
                + "(select count(*) from focus_dtx_rx_scene s where s.rx_id = p.id and s.del_flag = '0') as scene_count, "
                + "(select count(*) from focus_dtx_session ss where ss.rx_id = p.id) as session_count "
                + "from focus_dtx_prescription p left join focus_child c on c.id = p.child_id "
                + "left join sys_user u on u.user_id = p.prescriber_id " + where + " order by p.id desc limit ?, ?", qa.toArray());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) out.add(vo(r, false));
        return new TableDataInfo<>(out, total == null ? 0 : total);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        Map<String, Object> r = require(id);
        Map<String, Object> out = vo(r, true);
        out.put("scenes", scenes(id));
        out.put("goals", goals(r));
        out.put("sessions", jdbc.queryForList("select id, session_id as sessionId, scene_id as sceneId, started_at as startedAt, ended_at as endedAt, "
            + "duration_sec as durationSec, duration_limit_snapshot as durationLimitSnapshot, completion_rate as completionRate, end_reason as endReason "
            + "from focus_dtx_session where tenant_id = ? and rx_id = ? order by id desc limit 10", currentTenant(), id));
        out.put("canEdit", "0".equals(str(r.get("status"))));
        out.put("canStart", "0".equals(str(r.get("status"))));
        out.put("canStop", "1".equals(str(r.get("status"))));
        out.put("canComplete", "1".equals(str(r.get("status"))));
        out.put("canPair", "1".equals(str(r.get("status"))));
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(Map<String, Object> body) {
        String tenantId = currentTenant();
        Map<String, Object> b = body == null ? Map.of() : body;
        Long childId = longObj(b.get("childId"));
        if (childId == null) throw new ServiceException("儿童不能为空", 400);
        validateChildConsent(tenantId, childId);
        Long planId = longObj(b.get("iepPlanId"));
        if (planId == null) throw new ServiceException("请选择生效的 IEP 计划", 400);
        Map<String, Object> plan = requireActivePlan(tenantId, childId, planId);
        List<Long> goalIds = parseGoalIds(b.get("goalIdsJson") != null ? b.get("goalIdsJson") : b.get("goalIds"));
        if (goalIds.isEmpty()) throw new ServiceException("至少选择一个生效的短期目标", 400);
        validateGoals(tenantId, planId, goalIds);
        int freq = intVal(b.get("frequencyPerWeek"), 3);
        if (freq < 1 || freq > 14) throw new ServiceException("每周训练次数需在 1–14 之间", 400);
        int duration = intVal(b.get("durationLimitMin"), 15);
        if (duration < 1 || duration > 30) throw new ServiceException("单次时长上限需在 1–30 分钟之间", 400);
        LocalDate start = parseDate(b.get("cycleStart"), "周期开始日期格式应为 YYYY-MM-DD");
        LocalDate end = parseDate(b.get("cycleEnd"), "周期结束日期格式应为 YYYY-MM-DD");
        if (start == null || end == null) throw new ServiceException("周期开始与结束日期不能为空", 400);
        if (end.isBefore(start)) throw new ServiceException("周期结束不能早于开始日期", 400);
        if (ChronoUnit.DAYS.between(start, end) > 90) throw new ServiceException("处方周期不能超过 90 天", 400);
        List<SceneItem> sceneItems = parseScenes(tenantId, b);
        if (sceneItems.isEmpty()) throw new ServiceException("至少选择一个已上架场景", 400);
        validateGoalRefs(sceneItems, goalIds);
        String aiFlag = StrUtil.blankToDefault(str(b.get("aiSuggestFlag")), "0");
        if (!List.of("0", "1").contains(aiFlag)) throw new ServiceException("aiSuggestFlag 不合法", 400);
        long id = IdGeneratorUtil.nextLongId();
        String rxNo = bizNo.nextDtxRxNo();
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        jdbc.update("insert into focus_dtx_prescription (id, tenant_id, rx_no, child_id, iep_plan_id, iep_version, goal_ids_json, frequency_per_week, "
                + "duration_limit_min, cycle_start, cycle_end, status, prescriber_id, ai_suggest_flag, data_source, del_flag, create_by, create_time, update_by, update_time) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '0', ?, ?, '5', '0', ?, ?, ?, ?)",
            id, tenantId, rxNo, childId, planId, plan.get("version_no"), JSONUtil.toJsonStr(goalIds), freq, duration, start.toString(), end.toString(),
            userId == null ? 0L : userId, aiFlag, userId, now, userId, now);
        insertScenes(tenantId, id, sceneItems, userId, now);
        audit.record(tenantId, "dtx", "rx_create", "dtx_prescription", String.valueOf(id), rxNo, null,
            JSONUtil.toJsonStr(Map.of("rxNo", rxNo, "childId", childId, "iepPlanId", planId, "goalIds", goalIds, "sceneCount", sceneItems.size(), "status", "0")),
            "1", null, "开具数字疗法处方草稿");
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> update(Long id, Map<String, Object> body) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        if (!"0".equals(str(old.get("status")))) throw new ServiceException("仅草稿处方可编辑", 40904);
        Map<String, Object> b = body == null ? Map.of() : body;
        Long childId = longObj(b.get("childId")) == null ? longObj(old.get("child_id")) : longObj(b.get("childId"));
        if (!Objects.equals(childId, longObj(old.get("child_id")))) throw new ServiceException("处方儿童不可变更，请新建处方", 400);
        validateChildConsent(tenantId, childId);
        Long planId = longObj(b.get("iepPlanId")) == null ? longObj(old.get("iep_plan_id")) : longObj(b.get("iepPlanId"));
        Map<String, Object> plan = requireActivePlan(tenantId, childId, planId);
        List<Long> goalIds = b.get("goalIdsJson") != null || b.get("goalIds") != null
            ? parseGoalIds(b.get("goalIdsJson") != null ? b.get("goalIdsJson") : b.get("goalIds")) : parseGoalIds(old.get("goal_ids_json"));
        if (goalIds.isEmpty()) throw new ServiceException("至少选择一个生效的短期目标", 400);
        validateGoals(tenantId, planId, goalIds);
        int freq = intVal(b.get("frequencyPerWeek"), intVal(old.get("frequency_per_week"), 3));
        if (freq < 1 || freq > 14) throw new ServiceException("每周训练次数需在 1–14 之间", 400);
        int duration = intVal(b.get("durationLimitMin"), intVal(old.get("duration_limit_min"), 15));
        if (duration < 1 || duration > 30) throw new ServiceException("单次时长上限需在 1–30 分钟之间", 400);
        LocalDate start = b.get("cycleStart") == null ? LocalDate.parse(str(old.get("cycle_start"))) : parseDate(b.get("cycleStart"), "周期开始日期格式应为 YYYY-MM-DD");
        LocalDate end = b.get("cycleEnd") == null ? LocalDate.parse(str(old.get("cycle_end"))) : parseDate(b.get("cycleEnd"), "周期结束日期格式应为 YYYY-MM-DD");
        if (end.isBefore(start)) throw new ServiceException("周期结束不能早于开始日期", 400);
        if (ChronoUnit.DAYS.between(start, end) > 90) throw new ServiceException("处方周期不能超过 90 天", 400);
        List<SceneItem> sceneItems = parseScenes(tenantId, b);
        if (sceneItems.isEmpty()) throw new ServiceException("至少选择一个已上架场景", 400);
        validateGoalRefs(sceneItems, goalIds);
        String aiFlag = StrUtil.blankToDefault(str(b.get("aiSuggestFlag")), str(old.get("ai_suggest_flag")));
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        jdbc.update("update focus_dtx_prescription set iep_plan_id = ?, iep_version = ?, goal_ids_json = ?, frequency_per_week = ?, duration_limit_min = ?, "
                + "cycle_start = ?, cycle_end = ?, ai_suggest_flag = ?, update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            planId, plan.get("version_no"), JSONUtil.toJsonStr(goalIds), freq, duration, start.toString(), end.toString(), aiFlag, userId, now, id, tenantId);
        jdbc.update("delete from focus_dtx_rx_scene where rx_id = ? and tenant_id = ?", id, tenantId);
        insertScenes(tenantId, id, sceneItems, userId, now);
        audit.record(tenantId, "dtx", "rx_edit", "dtx_prescription", String.valueOf(id), str(old.get("rx_no")), null,
            JSONUtil.toJsonStr(Map.of("goalIds", goalIds, "sceneCount", sceneItems.size(), "durationLimitMin", duration)), "1", null, "编辑处方草稿");
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> start(Long id) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        if (!"0".equals(str(old.get("status")))) throw new ServiceException("仅草稿处方可开始执行", 40904);
        validateChildConsent(tenantId, longObj(old.get("child_id")));
        Date now = new Date();
        jdbc.update("update focus_dtx_prescription set status = '1', update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            LoginHelper.getUserId(), now, id, tenantId);
        audit.record(tenantId, "dtx", "rx_start", "dtx_prescription", String.valueOf(id), str(old.get("rx_no")),
            JSONUtil.toJsonStr(Map.of("status", "0")), JSONUtil.toJsonStr(Map.of("status", "1")), "1", null, "处方开始执行");
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> stop(Long id, Map<String, Object> body) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        if (!"1".equals(str(old.get("status")))) throw new ServiceException("仅执行中处方可停用", 40904);
        String reason = StrUtil.trimToNull(str(body == null ? null : body.get("reason")));
        if (reason == null) throw new ServiceException("停用原因不能为空", 400);
        if (reason.length() > 500) reason = reason.substring(0, 500);
        jdbc.update("update focus_dtx_prescription set status = '3', stop_reason = ?, update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            reason, LoginHelper.getUserId(), new Date(), id, tenantId);
        audit.record(tenantId, "dtx", "rx_stop", "dtx_prescription", String.valueOf(id), str(old.get("rx_no")),
            JSONUtil.toJsonStr(Map.of("status", "1")), JSONUtil.toJsonStr(Map.of("status", "3", "reason", reason)), "1", null, reason);
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> complete(Long id) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        if (!"1".equals(str(old.get("status")))) throw new ServiceException("仅执行中处方可完成", 40904);
        jdbc.update("update focus_dtx_prescription set status = '2', update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            LoginHelper.getUserId(), new Date(), id, tenantId);
        audit.record(tenantId, "dtx", "rx_complete", "dtx_prescription", String.valueOf(id), str(old.get("rx_no")),
            JSONUtil.toJsonStr(Map.of("status", "1")), JSONUtil.toJsonStr(Map.of("status", "2")), "1", null, "处方完成");
        return detail(id);
    }

    @Override
    public Map<String, Object> createPairCode(Long id) {
        String tenantId = currentTenant();
        Map<String, Object> rx = require(id);
        if (!"1".equals(str(rx.get("status")))) throw new ServiceException("仅执行中处方可生成配对码", 40904);
        String code = null;
        for (int i = 0; i < 20; i++) {
            String c = String.format("%06d", RND.nextInt(1000000));
            if (StrUtil.isBlank(TenantHelper.ignore(() -> RedisUtils.getCacheObject("focus:dtx:pair:" + c)))) { code = c; break; }
        }
        if (code == null) throw new ServiceException("配对码生成失败，请重试", 500);
        final String pairCode = code;
        JSONObject payload = new JSONObject();
        payload.set("tenantId", tenantId);
        payload.set("rxId", id);
        payload.set("childId", rx.get("child_id"));
        long expireAt = System.currentTimeMillis() + 10 * 60 * 1000L;
        payload.set("expireAt", expireAt);
        TenantHelper.ignore(() -> RedisUtils.setCacheObject("focus:dtx:pair:" + pairCode, payload.toString(), Duration.ofMinutes(10)));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("pairCode", pairCode);
        out.put("expireSeconds", 600);
        out.put("expireAt", expireAt);
        out.put("rxId", id);
        out.put("rxNo", str(rx.get("rx_no")));
        out.put("childId", rx.get("child_id"));
        out.put("childName", str(rx.get("child_name")));
        out.put("scenes", scenes(id));
        audit.record(tenantId, "dtx", "rx_pair_code", "dtx_prescription", String.valueOf(id), str(rx.get("rx_no")), null,
            JSONUtil.toJsonStr(Map.of("expireSeconds", 600)), "1", null, "生成儿童端配对码");
        return out;
    }

    private void validateChildConsent(String tenantId, Long childId) {
        Map<String, Object> child = jdbc.queryForList("select * from focus_child where id = ? and tenant_id = ? and del_flag = '0'", childId, tenantId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("儿童不存在或无权访问", 404));
        if ("0".equals(str(child.get("status")))) throw new ServiceException("儿童档案已作废", 400);
        Integer c = jdbc.queryForObject("select count(*) from focus_consent_record where tenant_id = ? and child_id = ? and status = '1' and del_flag = '0' "
            + "and (scope & 32) = 32 and (expire_date is null or expire_date >= curdate())", Integer.class, tenantId, childId);
        if (c == null || c == 0) throw new ServiceException("儿童未签署数字疗法与 AI 对话同意（scope 位 32）", 40303);
    }

    private Map<String, Object> requireActivePlan(String tenantId, Long childId, Long planId) {
        Map<String, Object> plan = jdbc.queryForList("select * from focus_iep_plan where id = ? and tenant_id = ? and child_id = ? and del_flag = '0'",
                planId, tenantId, childId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("IEP 计划不存在或不属于该儿童", 400));
        if (!"1".equals(str(plan.get("is_current"))) || !List.of("3", "4", "5").contains(str(plan.get("status")))) {
            throw new ServiceException("仅当前生效 / 执行中的 IEP 计划可开具数字疗法处方", 400);
        }
        return plan;
    }

    private void validateGoals(String tenantId, Long planId, List<Long> goalIds) {
        for (Long gid : goalIds) {
            Map<String, Object> g = jdbc.queryForList("select * from focus_iep_goal where id = ? and tenant_id = ? and plan_id = ? and del_flag = '0'",
                    gid, tenantId, planId)
                .stream().findFirst().orElseThrow(() -> new ServiceException("短期目标不存在或不属于所选计划：" + gid, 400));
            if (!"2".equals(str(g.get("goal_type")))) throw new ServiceException("处方仅可选择短期目标（goal_type=2）", 400);
            if (!List.of("1", "2", "3").contains(str(g.get("status")))) throw new ServiceException("所选短期目标已失效：" + gid, 400);
        }
    }

    private List<SceneItem> parseScenes(String tenantId, Map<String, Object> b) {
        List<SceneItem> list = new ArrayList<>();
        Object raw = b.get("scenes") != null ? b.get("scenes") : b.get("sceneIds");
        if (raw == null) return list;
        JSONArray arr;
        if (raw instanceof JSONArray a) arr = a;
        else if (raw instanceof List<?> l) arr = JSONUtil.parseArray(l);
        else if (raw instanceof String s) {
            try { arr = JSONUtil.parseArray(s); } catch (Exception e) { throw new ServiceException("场景列表格式不合法", 400); }
        } else throw new ServiceException("场景列表格式不合法", 400);
        Set<Long> seen = new LinkedHashSet<>();
        int idx = 1;
        for (Object o : arr) {
            Long sceneId; Long goalId = null; String params = null;
            if (o instanceof Map<?, ?> m) {
                sceneId = longObj(m.get("sceneId"));
                goalId = longObj(m.get("targetGoalId"));
                if (m.get("paramsJson") != null) params = jsonOf(m.get("paramsJson"));
            } else {
                sceneId = longObj(o);
            }
            if (sceneId == null) throw new ServiceException("场景 ID 不能为空", 400);
            if (!seen.add(sceneId)) throw new ServiceException("同一处方不可重复选择场景：" + sceneId, 400);
            Map<String, Object> sc = jdbc.queryForList("select * from focus_dtx_scene where id = ? and tenant_id = ? and status = '2' and del_flag = '0'",
                    sceneId, tenantId)
                .stream().findFirst().orElseThrow(() -> new ServiceException("场景不存在或未上架：" + sceneId, 400));
            list.add(new SceneItem(sceneId, str(sc.get("version_no")), idx++, goalId, params));
        }
        return list;
    }

    private void validateGoalRefs(List<SceneItem> items, List<Long> goalIds) {
        for (SceneItem it : items) {
            if (it.targetGoalId() != null && !goalIds.contains(it.targetGoalId())) {
                throw new ServiceException("场景关联目标不在处方目标列表中", 400);
            }
        }
    }

    private void insertScenes(String tenantId, Long rxId, List<SceneItem> items, Long userId, Date now) {
        for (SceneItem it : items) {
            jdbc.update("insert into focus_dtx_rx_scene (id, tenant_id, rx_id, scene_id, scene_version, sort_order, target_goal_id, params_json, del_flag, create_by, create_time, update_by, update_time) "
                    + "values (?, ?, ?, ?, ?, ?, ?, ?, '0', ?, ?, ?, ?)",
                IdGeneratorUtil.nextLongId(), tenantId, rxId, it.sceneId(), it.sceneVersion(), it.sortOrder(), it.targetGoalId(),
                it.paramsJson() == null ? "{}" : it.paramsJson(), userId, now, userId, now);
        }
    }

    private List<Map<String, Object>> scenes(Long rxId) {
        List<Map<String, Object>> rows = jdbc.queryForList("select s.*, sc.scene_code, sc.name as scene_name, sc.scene_type, sc.duration_min, sc.script_json, sc.accessibility_json "
            + "from focus_dtx_rx_scene s join focus_dtx_scene sc on sc.id = s.scene_id where s.rx_id = ? and s.del_flag = '0' order by s.sort_order asc", rxId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.get("id"));
            m.put("sceneId", r.get("scene_id"));
            m.put("sceneCode", str(r.get("scene_code")));
            m.put("sceneName", str(r.get("scene_name")));
            m.put("sceneType", str(r.get("scene_type")));
            m.put("sceneVersion", str(r.get("scene_version")));
            m.put("sortOrder", r.get("sort_order"));
            m.put("targetGoalId", r.get("target_goal_id"));
            m.put("paramsJson", parseObj(r.get("params_json")));
            m.put("durationMin", r.get("duration_min"));
            m.put("scriptJson", parseAny(r.get("script_json")));
            m.put("accessibilityJson", parseObj(r.get("accessibility_json")));
            out.add(m);
        }
        return out;
    }

    private List<Map<String, Object>> goals(Map<String, Object> rx) {
        List<Long> ids = parseGoalIds(rx.get("goal_ids_json"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Long gid : ids) {
            jdbc.queryForList("select id, goal_no, goal_desc, dimension_code, baseline_value, target_value, status from focus_iep_goal where id = ? and tenant_id = ?",
                gid, currentTenant()).stream().findFirst().ifPresent(g -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", g.get("id"));
                    m.put("goalNo", g.get("goal_no"));
                    m.put("goalDesc", g.get("goal_desc"));
                    m.put("dimensionCode", g.get("dimension_code"));
                    m.put("baselineValue", g.get("baseline_value"));
                    m.put("targetValue", g.get("target_value"));
                    m.put("status", g.get("status"));
                    out.add(m);
                });
        }
        return out;
    }

    private Map<String, Object> vo(Map<String, Object> r, boolean detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.get("id"));
        m.put("rxNo", str(r.get("rx_no")));
        m.put("childId", r.get("child_id"));
        m.put("childName", str(r.get("child_name")));
        m.put("childNo", str(r.get("child_no")));
        m.put("iepPlanId", r.get("iep_plan_id"));
        m.put("iepVersion", r.get("iep_version"));
        m.put("goalIdsJson", parseAny(r.get("goal_ids_json")));
        m.put("frequencyPerWeek", r.get("frequency_per_week"));
        m.put("durationLimitMin", r.get("duration_limit_min"));
        m.put("cycleStart", str(r.get("cycle_start")));
        m.put("cycleEnd", str(r.get("cycle_end")));
        m.put("status", str(r.get("status")));
        m.put("statusLabel", STATUS.getOrDefault(str(r.get("status")), ""));
        m.put("prescriberId", r.get("prescriber_id"));
        m.put("prescriberName", str(r.get("prescriber_name")));
        m.put("stopReason", str(r.get("stop_reason")));
        m.put("aiSuggestFlag", str(r.get("ai_suggest_flag")));
        m.put("createdAt", r.get("create_time"));
        m.put("updatedAt", r.get("update_time"));
        m.put("sceneCount", r.get("scene_count"));
        m.put("sessionCount", r.get("session_count"));
        if (detail) {
            m.put("dataSource", str(r.get("data_source")));
        }
        return m;
    }

    private Map<String, Object> require(Long id) {
        String tenantId = currentTenant();
        return jdbc.queryForList("select p.*, c.name as child_name, c.child_no, u.nick_name as prescriber_name, "
                + "(select count(*) from focus_dtx_rx_scene s where s.rx_id = p.id and s.del_flag = '0') as scene_count, "
                + "(select count(*) from focus_dtx_session ss where ss.rx_id = p.id) as session_count "
                + "from focus_dtx_prescription p left join focus_child c on c.id = p.child_id "
                + "left join sys_user u on u.user_id = p.prescriber_id where p.id = ? and p.tenant_id = ? and p.del_flag = '0'", id, tenantId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("处方不存在或无权访问", 404));
    }

    private String currentTenant() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) throw new ServiceException("缺少机构登录租户上下文", 403);
        return t;
    }

    private static String requireText(Object v, String msg) {
        String s = StrUtil.trimToNull(str(v));
        if (s == null) throw new ServiceException(msg, 400);
        return s;
    }

    private static String jsonOf(Object v) {
        if (v == null) return null;
        if (v instanceof String s) return s.trim().startsWith("[") || s.trim().startsWith("{") ? s : JSONUtil.toJsonStr(s);
        return JSONUtil.toJsonStr(v);
    }

    private static JSONObject parseObj(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try { return s.startsWith("{") ? JSONUtil.parseObj(s) : null; } catch (Exception e) { return null; }
    }

    private static Object parseAny(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            if (s.startsWith("[")) return JSONUtil.parseArray(s).toList(Object.class);
            if (s.startsWith("{")) return JSONUtil.parseObj(s).toBean(Map.class);
            return s;
        } catch (Exception e) { return null; }
    }

    private static List<Long> parseGoalIds(Object v) {
        List<Long> out = new ArrayList<>();
        if (v == null) return out;
        if (v instanceof JSONArray a) { for (Object o : a) { Long id = longObj(o); if (id != null && !out.contains(id)) out.add(id); } return out; }
        if (v instanceof List<?> l) { for (Object o : l) { Long id = longObj(o); if (id != null && !out.contains(id)) out.add(id); } return out; }
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return out;
        try {
            JSONArray a = JSONUtil.parseArray(s);
            for (Object o : a) { Long id = longObj(o); if (id != null && !out.contains(id)) out.add(id); }
        } catch (Exception e) { throw new ServiceException("目标列表格式不合法", 400); }
        return out;
    }

    private static LocalDate parseDate(Object v, String msg) {
        String s = StrUtil.trimToNull(str(v));
        if (s == null) return null;
        try { return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s); }
        catch (Exception e) { throw new ServiceException(msg, 400); }
    }

    private static String str(Object v) { return v == null ? null : String.valueOf(v); }
    private static Integer intVal(Object v, int def) {
        if (v == null) return def;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(v).trim()); } catch (Exception e) { return def; }
    }
    private static Long longObj(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }
    private record SceneItem(Long sceneId, String sceneVersion, int sortOrder, Long targetGoalId, String paramsJson) {}
}

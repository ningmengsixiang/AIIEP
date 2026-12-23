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
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusDtxSessionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 数字疗法场次：儿童端配对码换 2 小时 token、幂等开始/完成、服务端时长截断、管理端列表与导出。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusDtxSessionServiceImpl implements IFocusDtxSessionService {

    private static final Map<String, String> END_REASON = Map.of("1", "正常完成", "2", "达到时长上限", "3", "一键中止", "4", "安全词", "5", "异常中断");
    private static final String PAIR_PREFIX = "focus:dtx:pair:";
    private static final String TOKEN_PREFIX = "focus:dtx:child:token:";

    private final JdbcTemplate jdbc;
    private final AuditRecorder audit;

    @Override
    public TableDataInfo<Map<String, Object>> page(Map<String, Object> query, PageQuery pageQuery) {
        String tenantId = currentTenant();
        Map<String, Object> q = query == null ? Map.of() : query;
        StringBuilder where = new StringBuilder(" where s.tenant_id = ?");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        Long rxId = longObj(q.get("rxId"));
        if (rxId != null) { where.append(" and s.rx_id = ?"); args.add(rxId); }
        Long childId = longObj(q.get("childId"));
        if (childId != null) { where.append(" and s.child_id = ?"); args.add(childId); }
        Long sceneId = longObj(q.get("sceneId"));
        if (sceneId != null) { where.append(" and s.scene_id = ?"); args.add(sceneId); }
        String endReason = StrUtil.trimToNull(str(q.get("endReason")));
        if (endReason != null) { where.append(" and s.end_reason = ?"); args.add(endReason); }
        String beginDate = StrUtil.trimToNull(str(q.get("beginDate")));
        if (beginDate != null) { where.append(" and s.started_at >= ?"); args.add(beginDate + " 00:00:00"); }
        String endDate = StrUtil.trimToNull(str(q.get("endDate")));
        if (endDate != null) { where.append(" and s.started_at < date_add(?, interval 1 day)"); args.add(endDate); }
        Integer total = jdbc.queryForObject("select count(*) from focus_dtx_session s " + where, Integer.class, args.toArray());
        long current = pageQuery == null || pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum();
        long size = pageQuery == null || pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize();
        if (current < 1) current = 1;
        if (size < 1 || size > 300) size = 10;
        List<Object> qa = new ArrayList<>(args);
        qa.add((current - 1) * size); qa.add(size);
        List<Map<String, Object>> rows = jdbc.queryForList(baseSelect() + where + " order by s.id desc limit ?, ?", qa.toArray());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) out.add(vo(r));
        return new TableDataInfo<>(out, total == null ? 0 : total);
    }

    @Override
    public List<Map<String, Object>> exportRows(Map<String, Object> query) {
        String tenantId = currentTenant();
        Map<String, Object> q = query == null ? Map.of() : query;
        StringBuilder where = new StringBuilder(" where s.tenant_id = ?");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        Long rxId = longObj(q.get("rxId"));
        if (rxId != null) { where.append(" and s.rx_id = ?"); args.add(rxId); }
        Long childId = longObj(q.get("childId"));
        if (childId != null) { where.append(" and s.child_id = ?"); args.add(childId); }
        String endReason = StrUtil.trimToNull(str(q.get("endReason")));
        if (endReason != null) { where.append(" and s.end_reason = ?"); args.add(endReason); }
        String beginDate = StrUtil.trimToNull(str(q.get("beginDate")));
        if (beginDate != null) { where.append(" and s.started_at >= ?"); args.add(beginDate + " 00:00:00"); }
        String endDate = StrUtil.trimToNull(str(q.get("endDate")));
        if (endDate != null) { where.append(" and s.started_at < date_add(?, interval 1 day)"); args.add(endDate); }
        List<Map<String, Object>> rows = jdbc.queryForList(baseSelect() + where + " order by s.id desc limit 5000", args.toArray());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) out.add(vo(r));
        return out;
    }

    @Override
    public Map<String, Object> detail(Long id) {
        Map<String, Object> r = jdbc.queryForList(baseSelect() + " where s.id = ? and s.tenant_id = ?", id, currentTenant())
            .stream().findFirst().orElseThrow(() -> new ServiceException("场次不存在或无权访问", 404));
        Map<String, Object> out = vo(r);
        out.put("safetyConfirmJson", parseAny(r.get("safety_confirm_json")));
        out.put("targetHitsJson", parseAny(r.get("target_hits_json")));
        return out;
    }

    @Override
    public Map<String, Object> pair(String pairCode) {
        String code = StrUtil.trimToNull(pairCode);
        if (code == null || !code.matches("\\d{6}")) throw new ServiceException("配对码格式不正确", 400);
        String key = PAIR_PREFIX + code;
        String raw = redisGet(key);
        if (StrUtil.isBlank(raw)) throw new ServiceException("配对码无效、已使用或已过期，请让老师重新生成", 400);
        JSONObject obj;
        try { obj = JSONUtil.parseObj(raw); } catch (Exception e) { redisDelete(key); throw new ServiceException("配对码无效，请让老师重新生成", 400); }
        long expireAt = obj.getLong("expireAt", 0L);
        if (expireAt <= System.currentTimeMillis()) { redisDelete(key); throw new ServiceException("配对码已过期，请让老师重新生成", 400); }
        Long rxId = obj.getLong("rxId");
        String tenantId = obj.getStr("tenantId");
        if (rxId == null || StrUtil.isBlank(tenantId)) throw new ServiceException("配对码数据异常", 400);
        Map<String, Object> rx = jdbc.queryForList("select p.*, c.name as child_name from focus_dtx_prescription p left join focus_child c on c.id = p.child_id where p.id = ? and p.tenant_id = ? and p.del_flag = '0'", rxId, tenantId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("处方不存在或已失效", 404));
        if (!"1".equals(str(rx.get("status")))) throw new ServiceException("处方未处于执行中，无法配对", 40904);
        redisDelete(key);
        String token = UUID.randomUUID().toString().replace("-", "");
        long tokenExpireAt = System.currentTimeMillis() + 2 * 60 * 60 * 1000L;
        JSONObject t = new JSONObject();
        t.set("tenantId", tenantId);
        t.set("rxId", rxId);
        t.set("childId", rx.get("child_id"));
        t.set("expireAt", tokenExpireAt);
        redisSet(TOKEN_PREFIX + token, t.toString(), Duration.ofHours(2));
        audit.record(tenantId, "dtx", "child_pair", "dtx_prescription", String.valueOf(rxId), str(rx.get("rx_no")), null,
            JSONUtil.toJsonStr(Map.of("childId", rx.get("child_id"), "expireHours", 2)), "1", null, "儿童端配对码换取会话 token");
        return context(token);
    }

    @Override
    public Map<String, Object> context(String token) {
        JSONObject ctx = requireToken(token);
        String tenantId = ctx.getStr("tenantId");
        Long rxId = ctx.getLong("rxId");
        Map<String, Object> rx = jdbc.queryForList("select p.*, c.name as child_name from focus_dtx_prescription p left join focus_child c on c.id = p.child_id where p.id = ? and p.tenant_id = ? and p.del_flag = '0'", rxId, tenantId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("处方不存在或已失效", 404));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("token", token);
        out.put("expiresAt", ctx.getLong("expireAt"));
        out.put("expiresIn", Math.max(1, (ctx.getLong("expireAt") - System.currentTimeMillis()) / 1000));
        out.put("rxId", rxId);
        out.put("rxNo", str(rx.get("rx_no")));
        out.put("childId", rx.get("child_id"));
        out.put("childName", maskName(str(rx.get("child_name"))));
        out.put("frequencyPerWeek", rx.get("frequency_per_week"));
        out.put("durationLimitMin", rx.get("duration_limit_min"));
        out.put("status", str(rx.get("status")));
        out.put("scenes", rxScenes(tenantId, rxId));
        return out;
    }

    @Override
    public Map<String, Object> start(String token, Map<String, Object> body) {
        JSONObject ctx = requireToken(token);
        String tenantId = ctx.getStr("tenantId");
        Long rxId = ctx.getLong("rxId");
        Long childId = ctx.getLong("childId");
        Map<String, Object> b = body == null ? Map.of() : body;
        String sessionId = StrUtil.trimToNull(str(b.get("sessionId")));
        if (sessionId == null) throw new ServiceException("端侧会话 ID（sessionId）不能为空", 400);
        if (sessionId.length() > 64) throw new ServiceException("sessionId 长度不能超过 64", 400);
        if (StrUtil.isBlank(redisGet(TOKEN_PREFIX + token))) throw new ServiceException("配对会话已过期，请重新配对", 401);
        Map<String, Object> existing = findSession(tenantId, childId, sessionId);
        if (existing != null) return sessionVo(existing);
        Map<String, Object> rx = jdbc.queryForList("select * from focus_dtx_prescription where id = ? and tenant_id = ? and del_flag = '0'", rxId, tenantId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("处方不存在", 404));
        if (!"1".equals(str(rx.get("status")))) throw new ServiceException("处方不在执行中，无法开始训练", 40904);
        Long sceneId = longObj(b.get("sceneId"));
        if (sceneId == null) throw new ServiceException("sceneId 不能为空", 400);
        Map<String, Object> rxScene = jdbc.queryForList("select s.*, sc.name as scene_name from focus_dtx_rx_scene s join focus_dtx_scene sc on sc.id = s.scene_id where s.rx_id = ? and s.scene_id = ? and s.tenant_id = ? and s.del_flag = '0'", rxId, sceneId, tenantId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("场景不在本处方内", 400));
        JSONObject confirm = parseObjObj(b.get("safetyConfirm"));
        boolean adult = confirm != null && (Boolean.TRUE.equals(confirm.get("adultAccompany")) || "true".equals(String.valueOf(confirm.get("adultAccompany"))));
        boolean motion = confirm != null && (Boolean.TRUE.equals(confirm.get("motionHint")) || Boolean.TRUE.equals(confirm.get("motionNotice")) || "true".equals(String.valueOf(confirm.get("motionHint"))) || "true".equals(String.valueOf(confirm.get("motionNotice"))));
        if (!adult || !motion) throw new ServiceException("开始前需完成成人陪同与晕动提示确认", 400);
        String deviceMode = StrUtil.blankToDefault(str(b.get("deviceMode")), "1");
        if (!List.of("1", "2", "3").contains(deviceMode)) throw new ServiceException("设备模式不合法", 400);
        int limitSec = intVal(rx.get("duration_limit_min"), 15) * 60;
        long id = IdGeneratorUtil.nextLongId();
        LocalDateTime now = LocalDateTime.now();
        jdbc.update("insert into focus_dtx_session (id, tenant_id, session_id, rx_id, child_id, scene_id, scene_version, started_at, duration_sec, duration_limit_snapshot, "
                + "completion_rate, interaction_rounds, initiative_count, safety_confirm_json, device_mode, sync_status, data_source, create_by, create_time, update_by, update_time) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, 0, ?, 0, 0, 0, ?, ?, '1', '5', ?, ?, ?, ?)",
            id, tenantId, sessionId, rxId, childId, sceneId, str(rxScene.get("scene_version")), Timestamp.valueOf(now), limitSec,
            JSONUtil.toJsonStr(confirm), deviceMode, childId, now, childId, now);
        // T40：所有数字疗法场次 100% 登记对话抽检摘要（0 轮起步，随对话更新）
        jdbc.update("insert into focus_dtx_dialog_summary (id, tenant_id, session_id, turn_count, summary_text, safety_flag, engine_type, model_version, reviewed_flag, ai_flag, del_flag, create_by, create_time, update_by, update_time) "
                + "values (?, ?, ?, 0, '本场次已登记 100% 抽检；对话尚未开始。', '0', '1', 'preset-dtx-v1', '0', '0', '0', ?, ?, ?, ?)",
            IdGeneratorUtil.nextLongId(), tenantId, sessionId, childId, now, childId, now);
        audit.record(tenantId, "dtx", "session_start", "dtx_session", sessionId, str(rx.get("rx_no")), null,
            JSONUtil.toJsonStr(Map.of("rxId", rxId, "sceneId", sceneId, "deviceMode", deviceMode, "durationLimitSnapshot", limitSec, "sampleRate", "100%")), "1", null, "儿童端开始数字疗法场次");
        Map<String, Object> saved = findSession(tenantId, childId, sessionId);
        Map<String, Object> out = sessionVo(saved == null ? Map.of() : saved);
        out.put("sceneName", str(rxScene.get("scene_name")));
        out.put("sceneVersion", str(rxScene.get("scene_version")));
        return out;
    }

    @Override
    public Map<String, Object> finish(String token, String sessionId, Map<String, Object> body) {
        return finishInternal(token, sessionId, body, null);
    }

    @Override
    public Map<String, Object> abort(String token, String sessionId, Map<String, Object> body) {
        return finishInternal(token, sessionId, body, "3");
    }

    private Map<String, Object> finishInternal(String token, String sessionId, Map<String, Object> body, String forcedEndReason) {
        JSONObject ctx = requireToken(token);
        String tenantId = ctx.getStr("tenantId");
        Long childId = ctx.getLong("childId");
        Map<String, Object> s = findSession(tenantId, childId, sessionId);
        if (s == null) throw new ServiceException("场次不存在或不属于当前会话", 404);
        if (s.get("ended_at") != null) return sessionVo(s);
        Map<String, Object> b = body == null ? Map.of() : body;
        int limit = intVal(s.get("duration_limit_snapshot"), 900);
        int raw = Math.max(0, intVal(b.get("durationSec"), 0));
        int serverDuration = Math.min(raw, limit);
        boolean truncated = raw > limit;
        String endReason = forcedEndReason != null ? forcedEndReason : StrUtil.blankToDefault(str(b.get("endReason")), "1");
        if (!END_REASON.containsKey(endReason)) throw new ServiceException("结束原因不合法", 400);
        if (truncated && "1".equals(endReason)) endReason = "2";
        int rounds = Math.max(0, intVal(b.get("interactionRounds"), 0));
        int initiative = Math.max(0, intVal(b.get("initiativeCount"), 0));
        Integer avgRt = b.get("avgReactionMs") == null ? null : Math.max(0, intVal(b.get("avgReactionMs"), 0));
        BigDecimal rate = BigDecimal.ZERO;
        if (b.get("completionRate") != null) {
            try { rate = new BigDecimal(String.valueOf(b.get("completionRate"))); } catch (Exception e) { rate = BigDecimal.ZERO; }
            if (rate.compareTo(BigDecimal.ZERO) < 0) rate = BigDecimal.ZERO;
            if (rate.compareTo(new BigDecimal("100")) > 0) rate = new BigDecimal("100");
            rate = rate.setScale(2, RoundingMode.HALF_UP);
        }
        String hits = b.get("targetHits") == null && b.get("targetHitsJson") == null ? "[]" : jsonOf(b.get("targetHits") != null ? b.get("targetHits") : b.get("targetHitsJson"));
        LocalDateTime now = LocalDateTime.now();
        jdbc.update("update focus_dtx_session set ended_at = ?, duration_sec = ?, completion_rate = ?, interaction_rounds = ?, target_hits_json = ?, avg_reaction_ms = ?, "
                + "initiative_count = ?, end_reason = ?, sync_status = '1', update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            Timestamp.valueOf(now), serverDuration, rate, rounds, hits, avgRt, initiative, endReason, childId, now, s.get("id"), tenantId);
        audit.record(tenantId, "dtx", "session_" + (forcedEndReason != null ? "abort" : "finish"), "dtx_session", sessionId, str(s.get("rx_no")), null,
            JSONUtil.toJsonStr(Map.of("durationSec", serverDuration, "rawDurationSec", raw, "truncated", truncated, "endReason", endReason,
                "completionRate", rate, "interactionRounds", rounds)), "1", null, truncated ? "场次回传服务端时长截断" : null);
        return sessionVo(findSession(tenantId, childId, sessionId));
    }

    @Override
    public Map<String, Object> safety(String token, Map<String, Object> body) {
        JSONObject ctx = requireToken(token);
        String tenantId = ctx.getStr("tenantId");
        Long rxId = ctx.getLong("rxId");
        Long childId = ctx.getLong("childId");
        Map<String, Object> b = body == null ? Map.of() : body;
        String sessionId = StrUtil.trimToNull(str(b.get("sessionId")));
        String keyword = StrUtil.blankToDefault(StrUtil.trim(str(b.get("keyword"))), "safety_word");
        if (sessionId != null && findSession(tenantId, childId, sessionId) != null) {
            jdbc.update("update focus_dtx_dialog_summary set safety_flag = '3', update_time = now() where tenant_id = ? and session_id = ?", tenantId, sessionId);
        }
        String rxNo = jdbc.queryForList("select rx_no from focus_dtx_prescription where id = ? and tenant_id = ?", String.class, rxId, tenantId).stream().findFirst().orElse(null);
        audit.record(tenantId, "dtx", "safety_event", "dtx_session", StrUtil.blankToDefault(sessionId, String.valueOf(rxId)), rxNo, null,
            JSONUtil.toJsonStr(Map.of("rxId", rxId, "childId", childId, "keyword", keyword, "safetyFlag", "3")), "1", null, "安全词触发：" + keyword);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("safetyFlag", "3");
        out.put("action", "pause_and_adult");
        out.put("message", "我们先暂停一下，请老师或家长来陪你。");
        out.put("auditRecorded", true);
        return out;
    }

    private JSONObject requireToken(String token) {
        if (StrUtil.isBlank(token)) throw new ServiceException("缺少儿童端会话 token", 401);
        String raw = redisGet(TOKEN_PREFIX + token.trim());
        if (StrUtil.isBlank(raw)) throw new ServiceException("会话 token 无效或已过期，请重新配对", 401);
        JSONObject ctx;
        try { ctx = JSONUtil.parseObj(raw); } catch (Exception e) { throw new ServiceException("会话 token 异常", 401); }
        if (ctx.getLong("expireAt", 0L) <= System.currentTimeMillis()) {
            redisDelete(TOKEN_PREFIX + token.trim());
            throw new ServiceException("会话 token 已过期，请重新配对", 401);
        }
        return ctx;
    }

    private Map<String, Object> findSession(String tenantId, Long childId, String sessionId) {
        return jdbc.queryForList(baseSelect() + " where s.tenant_id = ? and s.child_id = ? and s.session_id = ?", tenantId, childId, sessionId)
            .stream().findFirst().orElse(null);
    }

    private String baseSelect() {
        return "select s.*, p.rx_no, c.name as child_name, sc.scene_code, sc.name as scene_name "
            + "from focus_dtx_session s left join focus_dtx_prescription p on p.id = s.rx_id "
            + "left join focus_child c on c.id = s.child_id left join focus_dtx_scene sc on sc.id = s.scene_id ";
    }

    private Map<String, Object> sessionVo(Map<String, Object> s) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (s == null || s.isEmpty()) return m;
        m.put("id", s.get("id"));
        m.put("sessionId", str(s.get("session_id")));
        m.put("rxId", s.get("rx_id"));
        m.put("rxNo", str(s.get("rx_no")));
        m.put("childId", s.get("child_id"));
        m.put("sceneId", s.get("scene_id"));
        m.put("sceneCode", str(s.get("scene_code")));
        m.put("sceneName", str(s.get("scene_name")));
        m.put("sceneVersion", str(s.get("scene_version")));
        m.put("startedAt", s.get("started_at"));
        m.put("endedAt", s.get("ended_at"));
        m.put("durationSec", s.get("duration_sec"));
        m.put("durationLimitSnapshot", s.get("duration_limit_snapshot"));
        m.put("completionRate", s.get("completion_rate"));
        m.put("interactionRounds", s.get("interaction_rounds"));
        m.put("avgReactionMs", s.get("avg_reaction_ms"));
        m.put("initiativeCount", s.get("initiative_count"));
        m.put("endReason", str(s.get("end_reason")));
        String er = str(s.get("end_reason"));
        m.put("endReasonLabel", er == null ? "" : END_REASON.getOrDefault(er, ""));
        m.put("deviceMode", str(s.get("device_mode")));
        m.put("truncated", "2".equals(str(s.get("end_reason"))) && intVal(s.get("duration_sec"), 0) >= intVal(s.get("duration_limit_snapshot"), 0));
        return m;
    }

    private Map<String, Object> vo(Map<String, Object> s) {
        Map<String, Object> m = sessionVo(s);
        m.put("childName", str(s.get("child_name")));
        m.put("tenantId", str(s.get("tenant_id")));
        m.put("dataSource", str(s.get("data_source")));
        m.put("syncStatus", str(s.get("sync_status")));
        m.put("safetyConfirmJson", parseAny(s.get("safety_confirm_json")));
        m.put("targetHitsJson", parseAny(s.get("target_hits_json")));
        return m;
    }

    private List<Map<String, Object>> rxScenes(String tenantId, Long rxId) {
        List<Map<String, Object>> rows = jdbc.queryForList("select s.*, sc.scene_code, sc.name as scene_name, sc.scene_type, sc.duration_min, sc.script_json, sc.accessibility_json "
            + "from focus_dtx_rx_scene s join focus_dtx_scene sc on sc.id = s.scene_id where s.rx_id = ? and s.tenant_id = ? and s.del_flag = '0' order by s.sort_order asc", rxId, tenantId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("sceneId", r.get("scene_id"));
            m.put("sceneCode", str(r.get("scene_code")));
            m.put("sceneName", str(r.get("scene_name")));
            m.put("sceneType", str(r.get("scene_type")));
            m.put("sceneVersion", str(r.get("scene_version")));
            m.put("sortOrder", r.get("sort_order"));
            m.put("targetGoalId", r.get("target_goal_id"));
            m.put("paramsJson", parseAny(r.get("params_json")));
            m.put("durationMin", r.get("duration_min"));
            m.put("scriptJson", parseAny(r.get("script_json")));
            m.put("accessibilityJson", parseAny(r.get("accessibility_json")));
            out.add(m);
        }
        return out;
    }

    private static String maskName(String name) {
        if (StrUtil.isBlank(name)) return "";
        return name.substring(0, 1) + "**";
    }

    private static JSONObject parseObjObj(Object v) {
        if (v == null) return null;
        if (v instanceof JSONObject j) return j;
        if (v instanceof Map<?, ?> m) return JSONUtil.parseObj(m);
        try { return JSONUtil.parseObj(String.valueOf(v)); } catch (Exception e) { return null; }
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

    private static String jsonOf(Object v) {
        if (v == null) return null;
        if (v instanceof String s) return s.trim().startsWith("[") || s.trim().startsWith("{") ? s : JSONUtil.toJsonStr(s);
        return JSONUtil.toJsonStr(v);
    }

    private static String redisGet(String key) {
        return TenantHelper.ignore(() -> RedisUtils.getCacheObject(key));
    }

    private static void redisSet(String key, Object value, Duration ttl) {
        TenantHelper.ignore(() -> RedisUtils.setCacheObject(key, value, ttl));
    }

    private static void redisDelete(String key) {
        TenantHelper.ignore(() -> RedisUtils.deleteObject(key));
    }

    private String currentTenant() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) throw new ServiceException("缺少机构登录租户上下文", 403);
        return t;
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
}

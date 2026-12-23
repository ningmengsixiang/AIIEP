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
import org.dromara.focus.integration.DtxNpcEngine;
import org.dromara.focus.integration.DtxNpcEngineRouter;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.DtxSafetyGuard;
import org.dromara.focus.service.IFocusDtxDialogService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** T40：儿童端 NPC 对话（预置话术 + 安全守护 + 摘要登记）与管理端对话抽检/标记/整改通知。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusDtxDialogServiceImpl implements IFocusDtxDialogService {

    private static final String TOKEN_PREFIX = "focus:dtx:child:token:";
    private static final String STATE_PREFIX = "focus:dtx:dialog:";
    private static final String SAFETY_FALLBACK = "我们先休息一下，老师会来陪你。";
    private static final Map<String, String> SAFETY_LABEL = Map.of("0", "正常", "1", "敏感词", "2", "家长求助", "3", "需人工介入");

    private final JdbcTemplate jdbc;
    private final AuditRecorder audit;
    private final DtxSafetyGuard safetyGuard;
    private final DtxNpcEngineRouter engineRouter;

    @Override
    public Map<String, Object> dialog(String token, String sessionId, Map<String, Object> body) {
        JSONObject ctx = requireToken(token);
        String tenantId = ctx.getStr("tenantId");
        Long childId = ctx.getLong("childId");
        Map<String, Object> session = jdbc.queryForList(
                "select s.*, p.rx_no, c.name as child_name, sc.scene_code, sc.name as scene_name, sc.version_no as scene_version, sc.script_json, sc.sensitivity_version "
                    + "from focus_dtx_session s left join focus_dtx_prescription p on p.id = s.rx_id "
                    + "left join focus_child c on c.id = s.child_id left join focus_dtx_scene sc on sc.id = s.scene_id "
                    + "where s.tenant_id = ? and s.child_id = ? and s.session_id = ?", tenantId, childId, sessionId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("场次不存在或不属于当前会话", 404));
        if (session.get("ended_at") != null) throw new ServiceException("场次已结束，无法继续对话", 40904);
        Map<String, Object> b = body == null ? Map.of() : body;
        String message = StrUtil.trim(str(first(b, "message", "inputText", "text")));
        if (StrUtil.isBlank(message)) throw new ServiceException("对话内容不能为空", 400);
        if (message.length() > 300) throw new ServiceException("单轮对话内容不能超过 300 字", 400);
        String emotion = StrUtil.trimToNull(str(b.get("emotion")));
        if (emotion != null) emotion = emotion.toLowerCase();
        if (emotion != null && !List.of("happy", "sad", "angry", "anxious", "calm", "neutral", "tired").contains(emotion)) emotion = "neutral";
        String sceneCode = str(session.get("scene_code"));
        String sceneName = str(session.get("scene_name"));
        String childName = str(session.get("child_name"));
        String childCall = StrUtil.isBlank(childName) ? "小朋友" : childName.substring(0, 1) + "小朋友";
        String rxNo = str(session.get("rx_no"));
        Long sceneId = longObj(session.get("scene_id"));
        List<Map<String, Object>> dialogs = loadDialogs(session.get("script_json"));

        String stateKey = STATE_PREFIX + tenantId + ":" + sessionId;
        JSONObject state = parseState(redisGet(stateKey));
        int turns = state.getInt("turns", 0);

        DtxSafetyGuard.Result safety = safetyGuard.check(message);
        String reply;
        String intent;
        String templateId;
        String engineType = "1";
        String modelVersion = "preset-dtx-v1";
        boolean aiFlag = false;
        boolean fallback = false;
        if (safety.hit()) {
            reply = SAFETY_FALLBACK;
            intent = "safety";
            templateId = "SAFETY-FALLBACK";
            fallback = true;
            increment(state.getJSONObject("intents"), "safety");
            state.set("safetyHits", state.getInt("safetyHits", 0) + 1);
        } else {
            DtxNpcEngine.NpcTurn turn = engineRouter.reply(dialogs, turns, message, emotion, childCall, sceneName, sceneCode);
            reply = turn.reply();
            intent = turn.intent();
            templateId = turn.templateId();
            engineType = turn.engineType();
            modelVersion = turn.modelVersion();
            aiFlag = turn.aiFlag();
            fallback = turn.fallback();
            increment(state.getJSONObject("intents"), StrUtil.blankToDefault(intent, "dialog"));
        }
        increment(state.getJSONObject("emotions"), emotion == null ? "neutral" : emotion);
        turns++;
        state.set("turns", turns);
        redisSet(stateKey, state.toString(), Duration.ofHours(24));

        String safetyFlag = safety.hit() ? "1" : "0";
        Map<String, Object> summary = upsertSummary(tenantId, sessionId, turns, buildSummary(state, turns), safetyFlag, engineType, modelVersion, aiFlag, childId);
        if (safety.hit()) {
            audit.record(tenantId, "dtx", "dialog_safety", "dtx_dialog_summary", String.valueOf(summary.get("id")), StrUtil.blankToDefault(rxNo, sessionId), null,
                JSONUtil.toJsonStr(Map.of("sessionId", sessionId, "category", safety.category(), "label", safety.label(), "keyword", safety.keyword(),
                    "safetyFlag", "1", "templateId", "SAFETY-FALLBACK", "turn", turns)), "1", null,
                "对话安全守护命中：" + safety.label() + "「" + safety.keyword() + "」");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sessionId", sessionId);
        out.put("turnCount", turns);
        out.put("reply", reply);
        out.put("emotion", emotion == null ? "neutral" : emotion);
        out.put("intent", intent);
        out.put("templateId", templateId);
        out.put("engineType", engineType);
        out.put("engineConfigured", engineRouter.configuredEngine());
        out.put("modelVersion", modelVersion);
        out.put("aiFlag", aiFlag ? "1" : "0");
        out.put("aiNotice", aiFlag ? "AI 生成内容，仅供专业参考" : "预置话术模板回复");
        out.put("safetyFlag", safetyFlag);
        out.put("safetyHit", safety.hit());
        out.put("safetyCategory", safety.hit() ? safety.category() : null);
        out.put("safetyCategoryLabel", safety.hit() ? safety.label() : null);
        out.put("matchedKeyword", safety.hit() ? safety.keyword() : null);
        out.put("safetyAction", safety.hit() ? "pause_and_adult" : null);
        out.put("fallback", fallback);
        out.put("turnCountPersisted", summary.get("turnCount"));
        out.put("sceneCode", sceneCode);
        out.put("sceneName", sceneName);
        out.put("sceneVersion", str(session.get("scene_version")));
        out.put("sensitivityVersion", str(session.get("sensitivity_version")));
        return out;
    }

    @Override
    public TableDataInfo<Map<String, Object>> reviewPage(Map<String, Object> query, PageQuery pageQuery) {
        String tenantId = currentTenant();
        Map<String, Object> q = query == null ? Map.of() : query;
        StringBuilder where = new StringBuilder(" where d.tenant_id = ? and d.del_flag = '0'");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        String safetyFlag = StrUtil.trimToNull(str(q.get("safetyFlag")));
        if (safetyFlag != null) { where.append(" and d.safety_flag = ?"); args.add(safetyFlag); }
        String reviewedFlag = StrUtil.trimToNull(str(q.get("reviewedFlag")));
        if (reviewedFlag != null) { where.append(" and d.reviewed_flag = ?"); args.add(reviewedFlag); }
        String keyword = StrUtil.trimToNull(str(q.get("keyword")));
        if (keyword != null) {
            where.append(" and (s.session_id like ? or p.rx_no like ? or c.name like ? or sc.name like ?)");
            String like = "%" + keyword + "%";
            args.add(like); args.add(like); args.add(like); args.add(like);
        }
        String safetyOnly = StrUtil.trimToNull(str(q.get("safetyFirst")));
        if ("1".equals(safetyOnly)) where.append(" and d.safety_flag <> '0'");
        Integer total = jdbc.queryForObject("select count(*) from focus_dtx_dialog_summary d " + joins() + where, Integer.class, args.toArray());
        long current = pageQuery == null || pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum();
        long size = pageQuery == null || pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize();
        if (current < 1) current = 1;
        if (size < 1 || size > 300) size = 10;
        List<Object> qa = new ArrayList<>(args);
        qa.add((current - 1) * size); qa.add(size);
        List<Map<String, Object>> rows = jdbc.queryForList(selectBase() + where
            + " order by (d.safety_flag in ('1','2','3')) desc, (d.reviewed_flag = '0') desc, d.update_time desc, d.id desc limit ?, ?", qa.toArray());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) out.add(reviewVo(r, false));
        return new TableDataInfo<>(out, total == null ? 0 : total);
    }

    @Override
    public Map<String, Object> reviewDetail(Long id) {
        Map<String, Object> r = jdbc.queryForList(selectBase() + " where d.id = ? and d.tenant_id = ? and d.del_flag = '0'", id, currentTenant())
            .stream().findFirst().orElseThrow(() -> new ServiceException("抽检记录不存在或无权访问", 404));
        Map<String, Object> out = reviewVo(r, true);
        out.put("sceneCode", str(r.get("scene_code")));
        out.put("sceneVersion", str(r.get("scene_version")));
        out.put("sensitivityVersion", str(r.get("sensitivity_version")));
        out.put("npcScriptVersion", StrUtil.blankToDefault(str(r.get("scene_code")), "DTX") + " " + ver(str(r.get("scene_version"))) + " / preset-dtx-v1");
        out.put("engineLabel", "1".equals(str(r.get("engine_type"))) ? "预置话术（PRESET）" : "大模型（LLM）");
        out.put("safetyFlagLabel", SAFETY_LABEL.getOrDefault(str(r.get("safety_flag")), "正常"));
        out.put("reviewedLabel", "1".equals(str(r.get("reviewed_flag"))) ? "已抽检" : "待抽检");
        out.put("rawDialogStored", false);
        out.put("notice", "仅展示脱敏会话摘要与安全命中，不展示对话原文；对话原文不落库。");
        return out;
    }

    @Override
    public Map<String, Object> markReview(Long id, Map<String, Object> body) {
        String tenantId = currentTenant();
        Map<String, Object> r = jdbc.queryForList(selectBase() + " where d.id = ? and d.tenant_id = ? and d.del_flag = '0'", id, tenantId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("抽检记录不存在或无权访问", 404));
        if ("1".equals(str(r.get("reviewed_flag")))) throw new ServiceException("该对话摘要已抽检，不可重复标记", 40904);
        Map<String, Object> b = body == null ? Map.of() : body;
        String result = StrUtil.trimToNull(str(first(b, "result", "reviewStatus", "status")));
        if (!"1".equals(result) && !"2".equals(result)) throw new ServiceException("抽检结论只能为 1 合格 或 2 需整改", 400);
        String remark = StrUtil.trimToNull(str(b.get("remark")));
        if ("2".equals(result) && remark == null) throw new ServiceException("标记需整改时必须填写整改意见", 400);
        if (remark != null && remark.length() > 500) throw new ServiceException("整改意见不能超过 500 字", 400);
        Long userId = LoginHelper.getUserId();
        LocalDateTime now = LocalDateTime.now();
        int updated = jdbc.update("update focus_dtx_dialog_summary set reviewed_flag = '1', reviewer_id = ?, review_time = ?, update_by = ?, update_time = ? "
            + "where id = ? and tenant_id = ? and reviewed_flag = '0'", userId, now, userId, now, id, tenantId);
        if (updated == 0) throw new ServiceException("该对话摘要已抽检，不可重复标记", 40904);
        String safetyFlag = str(r.get("safety_flag"));
        String engineType = str(r.get("engine_type"));
        String npcVersion = StrUtil.blankToDefault(str(r.get("scene_code")), "DTX") + " " + ver(str(r.get("scene_version"))) + " / preset-dtx-v1";
        String summaryText = StrUtil.blankToDefault(str(r.get("summary_text")), "");
        String inputDigest = StrUtil.subPre("对话摘要ID=" + id + "；场次=" + str(r.get("session_id")) + "；安全标记=" + safetyFlag + "；轮次=" + r.get("turn_count") + "；摘要=" + summaryText, 500);
        Long noticeId = null;
        if ("2".equals(result)) {
            noticeId = IdGeneratorUtil.nextLongId();
            String content = "质量负责人：数字疗法对话抽检发现需整改项。\n抽检记录ID：" + id + "\n场次ID：" + str(r.get("session_id"))
                + "\n场景：" + StrUtil.blankToDefault(str(r.get("scene_name")), "-") + "（" + npcVersion + "）\n整改意见：" + remark + "\n请组织复查并反馈整改结果。";
            jdbc.update("insert into sys_notice (notice_id, tenant_id, notice_title, notice_type, notice_content, status, create_by, create_time) values (?, ?, ?, '2', ?, '0', ?, ?)",
                noticeId, tenantId, "数字疗法对话抽检整改通知", content, userId, now);
        }
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("summaryId", id);
        output.put("sessionId", r.get("session_id"));
        output.put("rxNo", r.get("rx_no"));
        output.put("sceneCode", r.get("scene_code"));
        output.put("npcScriptVersion", npcVersion);
        output.put("safetyFlag", safetyFlag);
        output.put("result", result);
        output.put("resultLabel", "1".equals(result) ? "合格" : "需整改");
        output.put("remark", remark);
        output.put("noticeId", noticeId);
        output.put("notifyTarget", "2".equals(result) ? "质量负责人" : null);
        output.put("reviewerId", userId);
        output.put("reviewTime", now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        Long logId = IdGeneratorUtil.nextLongId();
        jdbc.update("insert into focus_ai_generation_log (id, tenant_id, user_id, scene, input_digest, output_json, model_version, adopted, adopted_time, "
                + "sample_flag, review_status, reviewer_id, review_time, create_by, create_time, update_by, update_time) "
                + "values (?, ?, ?, '4', ?, ?, ?, '1', ?, '1', ?, ?, ?, ?, ?, ?, ?)",
            logId, tenantId, userId, inputDigest, JSONUtil.toJsonStr(output),
            "1".equals(engineType) ? "preset-dtx-v1" : "llm-gateway-reserved", now, result, userId, now, userId, now, userId, now);
        audit.record(tenantId, "dtx", "review_mark", "dtx_dialog_summary", String.valueOf(id), StrUtil.blankToDefault(str(r.get("session_id")), ""), null,
            JSONUtil.toJsonStr(Map.of("result", result, "remark", remark == null ? "" : remark, "safetyFlag", safetyFlag, "logId", logId,
                "noticeId", noticeId == null ? "" : noticeId)), "1", null,
            "2".equals(result) ? "对话抽检需整改：" + remark : "对话抽检标记合格");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", id);
        out.put("reviewedFlag", "1");
        out.put("result", result);
        out.put("resultLabel", "1".equals(result) ? "合格" : "需整改");
        out.put("remark", remark);
        out.put("reviewerId", userId);
        out.put("reviewTime", now);
        out.put("logId", logId);
        out.put("noticeId", noticeId);
        out.put("notified", noticeId != null);
        return out;
    }

    // ---------- helpers ----------

    private Map<String, Object> upsertSummary(String tenantId, String sessionId, int turns, String summaryText, String safetyFlag,
                                              String engineType, String modelVersion, boolean aiFlag, Long operatorId) {
        List<Map<String, Object>> existing = jdbc.queryForList(
            "select id, safety_flag, engine_type, model_version, ai_flag from focus_dtx_dialog_summary where tenant_id = ? and session_id = ? order by id desc limit 1", tenantId, sessionId);
        LocalDateTime now = LocalDateTime.now();
        if (existing.isEmpty()) {
            long id = IdGeneratorUtil.nextLongId();
            jdbc.update("insert into focus_dtx_dialog_summary (id, tenant_id, session_id, turn_count, summary_text, safety_flag, engine_type, model_version, reviewed_flag, ai_flag, del_flag, create_by, create_time, update_by, update_time) "
                    + "values (?, ?, ?, ?, ?, ?, ?, ?, '0', ?, '0', ?, ?, ?, ?)",
                id, tenantId, sessionId, turns, StrUtil.subPre(summaryText, 1000), safetyFlag, engineType, modelVersion, aiFlag ? "1" : "0", operatorId, now, operatorId, now);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("id", id); out.put("turnCount", turns);
            return out;
        }
        Map<String, Object> e = existing.get(0);
        long id = longObj(e.get("id"));
        String mergedFlag = mergeSafetyFlag(str(e.get("safety_flag")), safetyFlag);
        boolean ai = "1".equals(str(e.get("ai_flag"))) || aiFlag;
        jdbc.update("update focus_dtx_dialog_summary set turn_count = ?, summary_text = ?, safety_flag = ?, engine_type = ?, model_version = ?, ai_flag = ?, update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            turns, StrUtil.subPre(summaryText, 1000), mergedFlag, engineType, modelVersion, ai ? "1" : "0", operatorId, now, id, tenantId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", id); out.put("turnCount", turns);
        return out;
    }

    private String mergeSafetyFlag(String oldFlag, String newFlag) {
        int oldRank = safetyRank(oldFlag);
        int newRank = safetyRank(newFlag);
        return oldRank >= newRank ? StrUtil.blankToDefault(oldFlag, "0") : StrUtil.blankToDefault(newFlag, "0");
    }

    private static int safetyRank(String f) {
        if ("3".equals(f)) return 3;
        if ("2".equals(f)) return 2;
        if ("1".equals(f)) return 1;
        return 0;
    }

    private String buildSummary(JSONObject state, int turns) {
        return "对话共 " + turns + " 轮；意图分布：" + mapText(state.getJSONObject("intents"))
            + "；情绪分布：" + mapText(state.getJSONObject("emotions"))
            + "；安全命中 " + state.getInt("safetyHits", 0) + " 次；仅保留摘要，不存储对话原文。";
    }

    private static String mapText(JSONObject obj) {
        if (obj == null || obj.isEmpty()) return "无";
        StringBuilder sb = new StringBuilder();
        for (String k : obj.keySet()) {
            if (sb.length() > 0) sb.append("、");
            sb.append(k).append(" ").append(obj.getInt(k, 0)).append(" 次");
        }
        return sb.toString();
    }

    private static void increment(JSONObject obj, String key) {
        if (obj == null) return;
        obj.set(key, obj.getInt(key, 0) + 1);
    }

    private JSONObject parseState(String raw) {
        JSONObject s = new JSONObject();
        s.set("turns", 0); s.set("intents", new JSONObject()); s.set("emotions", new JSONObject()); s.set("safetyHits", 0);
        if (StrUtil.isBlank(raw)) return s;
        try {
            JSONObject p = JSONUtil.parseObj(raw);
            s.set("turns", p.getInt("turns", 0));
            s.set("intents", p.getJSONObject("intents") == null ? new JSONObject() : p.getJSONObject("intents"));
            s.set("emotions", p.getJSONObject("emotions") == null ? new JSONObject() : p.getJSONObject("emotions"));
            s.set("safetyHits", p.getInt("safetyHits", 0));
        } catch (Exception ignored) { }
        return s;
    }

    private List<Map<String, Object>> loadDialogs(Object scriptJson) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (scriptJson == null) return out;
        try {
            JSONObject obj = scriptJson instanceof JSONObject j ? j : JSONUtil.parseObj(String.valueOf(scriptJson));
            JSONArray arr = obj.getJSONArray("dialogs");
            if (arr == null) return out;
            for (Object o : arr) if (o instanceof Map<?, ?> m) out.add(JSONUtil.parseObj(m));
        } catch (Exception ignored) { }
        return out;
    }

    private String selectBase() {
        return "select d.*, s.session_id, s.rx_id, s.child_id, s.scene_id, s.started_at, s.ended_at, s.duration_sec, s.end_reason, "
            + "c.name as child_name, p.rx_no, sc.scene_code, sc.name as scene_name, sc.version_no as scene_version, sc.sensitivity_version, su.user_name as reviewer_name "
            + "from focus_dtx_dialog_summary d left join focus_dtx_session s on s.session_id = d.session_id and s.tenant_id = d.tenant_id "
            + "left join focus_child c on c.id = s.child_id left join focus_dtx_prescription p on p.id = s.rx_id "
            + "left join focus_dtx_scene sc on sc.id = s.scene_id left join sys_user su on su.user_id = d.reviewer_id ";
    }

    private String joins() {
        return "left join focus_dtx_session s on s.session_id = d.session_id and s.tenant_id = d.tenant_id "
            + "left join focus_child c on c.id = s.child_id left join focus_dtx_prescription p on p.id = s.rx_id "
            + "left join focus_dtx_scene sc on sc.id = s.scene_id ";
    }

    private Map<String, Object> reviewVo(Map<String, Object> r, boolean detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.get("id"));
        m.put("sessionId", str(r.get("session_id")));
        m.put("rxId", r.get("rx_id"));
        m.put("rxNo", str(r.get("rx_no")));
        m.put("childId", r.get("child_id"));
        m.put("childName", maskName(str(r.get("child_name"))));
        m.put("sceneId", r.get("scene_id"));
        m.put("sceneName", str(r.get("scene_name")));
        m.put("turnCount", r.get("turn_count"));
        m.put("summaryText", str(r.get("summary_text")));
        m.put("safetyFlag", str(r.get("safety_flag")));
        m.put("safetyFlagLabel", SAFETY_LABEL.getOrDefault(str(r.get("safety_flag")), "正常"));
        m.put("engineType", str(r.get("engine_type")));
        m.put("modelVersion", str(r.get("model_version")));
        m.put("reviewedFlag", str(r.get("reviewed_flag")));
        m.put("reviewedLabel", "1".equals(str(r.get("reviewed_flag"))) ? "已抽检" : "待抽检");
        m.put("aiFlag", str(r.get("ai_flag")));
        m.put("reviewerId", r.get("reviewer_id"));
        m.put("reviewerName", str(r.get("reviewer_name")));
        m.put("reviewTime", r.get("review_time"));
        m.put("startedAt", r.get("started_at"));
        m.put("endedAt", r.get("ended_at"));
        m.put("durationSec", r.get("duration_sec"));
        m.put("endReason", str(r.get("end_reason")));
        m.put("updatedAt", r.get("update_time"));
        if (detail) {
            m.put("rawDialogStored", false);
            m.put("sampleRate", "100%");
        }
        return m;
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

    private static String maskName(String name) {
        if (StrUtil.isBlank(name)) return "";
        return name.substring(0, 1) + "**";
    }

    private String currentTenant() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) throw new ServiceException("缺少机构登录租户上下文", 403);
        return t;
    }

    private static Object first(Map<String, Object> m, String... keys) {
        for (String k : keys) if (m.get(k) != null) return m.get(k);
        return null;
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

    private static String ver(String v) {
        if (StrUtil.isBlank(v)) return "v1";
        return v.startsWith("v") || v.startsWith("V") ? v : "v" + v;
    }

    private static String str(Object v) { return v == null ? null : String.valueOf(v); }
    private static Long longObj(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }
}

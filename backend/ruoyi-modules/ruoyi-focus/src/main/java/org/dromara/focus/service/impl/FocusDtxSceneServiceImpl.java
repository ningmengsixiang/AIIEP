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
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusDtxSceneService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 数字疗法场景库：草稿 / 待审 / 上架（审核人≠创建人）/ 下架 / 新版本；无障碍四项必填。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusDtxSceneServiceImpl implements IFocusDtxSceneService {

    private static final Map<String, String> STATUS = Map.of("0", "草稿", "1", "待审", "2", "已上架", "3", "已下架");
    private static final Map<String, String> TYPE = Map.of("1", "VR社交情景", "2", "互动游戏化", "3", "大模型对话");
    private static final Map<String, String> CARRIER = Map.of("1", "WebXR", "2", "桌面降级", "3", "平板");

    private final JdbcTemplate jdbc;
    private final AuditRecorder audit;

    @Override
    public TableDataInfo<Map<String, Object>> page(Map<String, Object> query, PageQuery pageQuery) {
        String tenantId = currentTenant();
        Map<String, Object> q = query == null ? Map.of() : query;
        StringBuilder where = new StringBuilder(" where tenant_id = ? and del_flag = '0'");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        String status = StrUtil.trimToNull(str(q.get("status")));
        if (status != null) { where.append(" and status = ?"); args.add(status); }
        String type = StrUtil.trimToNull(str(q.get("sceneType")));
        if (type != null) { where.append(" and scene_type = ?"); args.add(type); }
        String carrier = StrUtil.trimToNull(str(q.get("carrier")));
        if (carrier != null) { where.append(" and carrier = ?"); args.add(carrier); }
        String kw = StrUtil.trimToNull(str(q.get("keyword")));
        if (kw != null) { where.append(" and (scene_code like ? or name like ?)"); args.add("%" + kw + "%"); args.add("%" + kw + "%"); }
        Integer total = jdbc.queryForObject("select count(*) from focus_dtx_scene" + where, Integer.class, args.toArray());
        long current = pageQuery == null || pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum();
        long size = pageQuery == null || pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize();
        if (current < 1) current = 1;
        if (size < 1 || size > 300) size = 10;
        List<Object> qa = new ArrayList<>(args);
        qa.add((current - 1) * size); qa.add(size);
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select * from focus_dtx_scene" + where + " order by scene_code asc, id desc limit ?, ?", qa.toArray());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) out.add(vo(r, false));
        return new TableDataInfo<>(out, total == null ? 0 : total);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        return vo(require(id), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(Map<String, Object> body) {
        String tenantId = currentTenant();
        Map<String, Object> b = body == null ? Map.of() : body;
        String code = requireText(b.get("sceneCode"), "场景编码不能为空");
        if (!code.matches("DTX-[A-Z0-9]{2,}-[0-9]{3,}")) throw new ServiceException("场景编码格式应为 DTX-XX-001", 400);
        String name = requireText(b.get("name"), "场景名称不能为空");
        String version = StrUtil.blankToDefault(str(b.get("versionNo")), "v1");
        if (!version.matches("v\\d+(\\.\\d+)?")) throw new ServiceException("版本号格式应为 v1 / v1.1", 400);
        Integer exists = jdbc.queryForObject("select count(*) from focus_dtx_scene where tenant_id = ? and scene_code = ? and version_no = ?",
            Integer.class, tenantId, code, version);
        if (exists != null && exists > 0) throw new ServiceException("同场景编码与版本已存在", 40904);
        String type = StrUtil.blankToDefault(str(b.get("sceneType")), "1");
        if (!TYPE.containsKey(type)) throw new ServiceException("场景类型不合法", 400);
        String carrier = StrUtil.blankToDefault(str(b.get("carrier")), "1");
        if (!CARRIER.containsKey(carrier)) throw new ServiceException("载体不合法", 400);
        JSONObject acc = validateAccessibility(b.get("accessibilityJson"));
        JSONObject script = toJsonObj(b.get("scriptJson"));
        if (script == null || script.isEmpty()) throw new ServiceException("场景脚本 scriptJson 不能为空", 400);
        validateScript(script);
        long id = IdGeneratorUtil.nextLongId();
        Date now = new Date();
        jdbc.update("insert into focus_dtx_scene (id, tenant_id, scene_code, name, version_no, scene_type, target_skills_json, carrier, "
                + "age_range, duration_min, script_json, difficulty_json, completion_rule, assets_license_json, accessibility_json, "
                + "sensitivity_version, status, review_record_json, is_simulated, del_flag, create_by, create_time, update_by, update_time) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '0', null, '0', '0', ?, ?, ?, ?)",
            id, tenantId, code, name, version, type, jsonOf(b.get("targetSkillsJson")), carrier,
            StrUtil.blankToDefault(str(b.get("ageRange")), "3-12"), intVal(b.get("durationMin")) == null ? 15 : intVal(b.get("durationMin")),
            JSONUtil.toJsonStr(script), jsonOf(b.get("difficultyJson")), StrUtil.subPre(str(b.get("completionRule")), 500),
            jsonOf(b.get("assetsLicenseJson")), JSONUtil.toJsonStr(acc), StrUtil.blankToDefault(str(b.get("sensitivityVersion")), "v1"),
            LoginHelper.getUserId(), now, LoginHelper.getUserId(), now);
        audit.record(tenantId, "dtx", "scene_create", "dtx_scene", String.valueOf(id), code, null,
            JSONUtil.toJsonStr(Map.of("sceneCode", code, "versionNo", version, "name", name, "status", "0")), "1", null, "新建数字疗法场景草稿");
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> update(Long id, Map<String, Object> body) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        assertEditable(old, "仅草稿 / 待审 / 已下架场景可编辑，已上架场景请使用新版本");
        Map<String, Object> b = body == null ? Map.of() : body;
        String name = requireText(b.get("name"), "场景名称不能为空");
        String type = StrUtil.blankToDefault(str(b.get("sceneType")), str(old.get("scene_type")));
        if (!TYPE.containsKey(type)) throw new ServiceException("场景类型不合法", 400);
        String carrier = StrUtil.blankToDefault(str(b.get("carrier")), str(old.get("carrier")));
        if (!CARRIER.containsKey(carrier)) throw new ServiceException("载体不合法", 400);
        JSONObject acc = b.get("accessibilityJson") == null ? validateAccessibility(old.get("accessibility_json")) : validateAccessibility(b.get("accessibilityJson"));
        JSONObject script = b.get("scriptJson") == null ? toJsonObj(old.get("script_json")) : toJsonObj(b.get("scriptJson"));
        if (script == null || script.isEmpty()) throw new ServiceException("场景脚本 scriptJson 不能为空", 400);
        validateScript(script);
        jdbc.update("update focus_dtx_scene set name = ?, scene_type = ?, carrier = ?, age_range = ?, duration_min = ?, target_skills_json = ?, "
                + "script_json = ?, difficulty_json = ?, completion_rule = ?, assets_license_json = ?, accessibility_json = ?, sensitivity_version = ?, "
                + "status = '0', update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            name, type, carrier, StrUtil.blankToDefault(str(b.get("ageRange")), str(old.get("age_range"))),
            intVal(b.get("durationMin")) == null ? old.get("duration_min") : intVal(b.get("durationMin")),
            b.get("targetSkillsJson") == null ? old.get("target_skills_json") : jsonOf(b.get("targetSkillsJson")),
            JSONUtil.toJsonStr(script), b.get("difficultyJson") == null ? old.get("difficulty_json") : jsonOf(b.get("difficultyJson")),
            b.get("completionRule") == null ? old.get("completion_rule") : StrUtil.subPre(str(b.get("completionRule")), 500),
            b.get("assetsLicenseJson") == null ? old.get("assets_license_json") : jsonOf(b.get("assetsLicenseJson")),
            JSONUtil.toJsonStr(acc), StrUtil.blankToDefault(str(b.get("sensitivityVersion")), str(old.get("sensitivity_version"))),
            LoginHelper.getUserId(), new Date(), id, tenantId);
        audit.record(tenantId, "dtx", "scene_edit", "dtx_scene", String.valueOf(id), str(old.get("scene_code")),
            JSONUtil.toJsonStr(Map.of("status", str(old.get("status")), "name", str(old.get("name")))), JSONUtil.toJsonStr(Map.of("status", "0", "name", name)), "1", null, "编辑场景内容重置草稿");
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submit(Long id) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        String st = str(old.get("status"));
        if (!List.of("0", "3").contains(st)) throw new ServiceException("仅草稿或已下架场景可提交审核", 40904);
        validateAccessibility(old.get("accessibility_json"));
        validateScript(toJsonObj(old.get("script_json")));
        jdbc.update("update focus_dtx_scene set status = '1', update_by = ?, update_time = ? where id = ? and tenant_id = ?", LoginHelper.getUserId(), new Date(), id, tenantId);
        audit.record(tenantId, "dtx", "scene_submit", "dtx_scene", String.valueOf(id), str(old.get("scene_code")), null,
            JSONUtil.toJsonStr(Map.of("fromStatus", st, "toStatus", "1")), "1", null, "提交场景内容合规审查");
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> approve(Long id, Map<String, Object> body) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        if (!"1".equals(str(old.get("status")))) throw new ServiceException("仅待审场景可审核上架", 40904);
        Long creator = longObj(old.get("create_by"));
        Long reviewer = LoginHelper.getUserId();
        if (creator != null && creator.equals(reviewer)) throw new ServiceException("审核人不能是场景创建人", 40904);
        validateAccessibility(old.get("accessibility_json"));
        Date now = new Date();
        Map<String, Object> review = new LinkedHashMap<>();
        review.put("reviewerId", reviewer);
        review.put("reviewResult", "approved");
        review.put("reviewNote", str(body == null ? null : body.get("note")));
        review.put("reviewTime", now.toString());
        // 同编码旧版本自动下架，保证同一场景仅一个已上架版本
        String code = str(old.get("scene_code"));
        jdbc.update("update focus_dtx_scene set status = '3', update_time = ? where tenant_id = ? and scene_code = ? and status = '2' and id <> ?",
            now, tenantId, code, id);
        jdbc.update("update focus_dtx_scene set status = '2', review_record_json = ?, sensitivity_version = 'v1', update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            JSONUtil.toJsonStr(review), reviewer, now, id, tenantId);
        audit.record(tenantId, "dtx", "scene_approve", "dtx_scene", String.valueOf(id), code, null,
            JSONUtil.toJsonStr(review), "1", null, "场景合规审查通过并上架");
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> offline(Long id, Map<String, Object> body) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        if (!"2".equals(str(old.get("status")))) throw new ServiceException("仅已上架场景可下架", 40904);
        String reason = StrUtil.trimToNull(str(body == null ? null : body.get("reason")));
        jdbc.update("update focus_dtx_scene set status = '3', review_record_json = json_set(coalesce(review_record_json, JSON_OBJECT()), '$.offlineReason', ?, '$.offlineTime', ?), "
                + "update_by = ?, update_time = ? where id = ? and tenant_id = ?",
            StrUtil.blankToDefault(reason, "运营下架"), new Date().toString(), LoginHelper.getUserId(), new Date(), id, tenantId);
        audit.record(tenantId, "dtx", "scene_offline", "dtx_scene", String.valueOf(id), str(old.get("scene_code")), null,
            JSONUtil.toJsonStr(Map.of("status", "3", "reason", StrUtil.blankToDefault(reason, "运营下架"))), "1", null, reason);
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> newVersion(Long id) {
        String tenantId = currentTenant();
        Map<String, Object> old = require(id);
        String code = str(old.get("scene_code"));
        String nextVer = nextVersion(str(old.get("version_no")));
        Integer exists = jdbc.queryForObject("select count(*) from focus_dtx_scene where tenant_id = ? and scene_code = ? and version_no = ?",
            Integer.class, tenantId, code, nextVer);
        if (exists != null && exists > 0) throw new ServiceException("新版本已存在", 40904);
        long nid = IdGeneratorUtil.nextLongId();
        Date now = new Date();
        jdbc.update("insert into focus_dtx_scene (id, tenant_id, scene_code, name, version_no, scene_type, target_skills_json, carrier, age_range, duration_min, "
                + "script_json, difficulty_json, completion_rule, assets_license_json, accessibility_json, sensitivity_version, status, review_record_json, "
                + "is_simulated, del_flag, create_by, create_time, update_by, update_time) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '0', null, ?, '0', ?, ?, ?, ?)",
            nid, tenantId, code, old.get("name"), nextVer, old.get("scene_type"), old.get("target_skills_json"), old.get("carrier"),
            old.get("age_range"), old.get("duration_min"), old.get("script_json"), old.get("difficulty_json"), old.get("completion_rule"),
            old.get("assets_license_json"), old.get("accessibility_json"), old.get("sensitivity_version"), old.get("is_simulated"),
            LoginHelper.getUserId(), now, LoginHelper.getUserId(), now);
        audit.record(tenantId, "dtx", "scene_new_version", "dtx_scene", String.valueOf(nid), code, null,
            JSONUtil.toJsonStr(Map.of("fromId", id, "versionNo", nextVer, "status", "0")), "1", null, "基于已上架场景创建新版本草稿");
        return detail(nid);
    }

    @Override
    public List<Map<String, Object>> publishedScenes(String tenantId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select * from focus_dtx_scene where tenant_id = ? and status = '2' and del_flag = '0' order by scene_code asc", tenantId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) out.add(vo(r, true));
        return out;
    }

    private Map<String, Object> vo(Map<String, Object> r, boolean detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.get("id"));
        m.put("sceneCode", str(r.get("scene_code")));
        m.put("name", str(r.get("name")));
        m.put("versionNo", str(r.get("version_no")));
        m.put("sceneType", str(r.get("scene_type")));
        m.put("sceneTypeLabel", TYPE.getOrDefault(str(r.get("scene_type")), ""));
        m.put("carrier", str(r.get("carrier")));
        m.put("carrierLabel", CARRIER.getOrDefault(str(r.get("carrier")), ""));
        m.put("ageRange", str(r.get("age_range")));
        m.put("durationMin", r.get("duration_min"));
        m.put("completionRule", str(r.get("completion_rule")));
        m.put("sensitivityVersion", str(r.get("sensitivity_version")));
        m.put("status", str(r.get("status")));
        m.put("statusLabel", STATUS.getOrDefault(str(r.get("status")), ""));
        m.put("isSimulated", str(r.get("is_simulated")));
        m.put("reviewRecord", parseObj(r.get("review_record_json")));
        m.put("reviewNote", parseObj(r.get("review_record_json")) == null ? null : parseObj(r.get("review_record_json")).getStr("reviewNote"));
        m.put("createdBy", r.get("create_by"));
        m.put("createdAt", r.get("create_time"));
        m.put("updatedAt", r.get("update_time"));
        JSONObject acc = parseObj(r.get("accessibility_json"));
        m.put("accessibilityJson", acc == null ? null : acc.toBean(Map.class));
        m.put("accessibilityReady", acc != null && acc.containsKey("voicePrompt") && acc.containsKey("iconPrompt")
            && acc.containsKey("noCountdown") && acc.containsKey("pauseAllowed"));
        if (detail) {
            m.put("targetSkillsJson", toObj(r.get("target_skills_json")));
            m.put("scriptJson", toObj(r.get("script_json")));
            m.put("difficultyJson", toObj(r.get("difficulty_json")));
            m.put("assetsLicenseJson", toObj(r.get("assets_license_json")));
            m.put("canEdit", List.of("0", "1", "3").contains(str(r.get("status"))));
            m.put("canSubmit", List.of("0", "3").contains(str(r.get("status"))));
            m.put("canApprove", "1".equals(str(r.get("status"))) && !java.util.Objects.equals(longObj(r.get("create_by")), LoginHelper.getUserId()));
            m.put("canOffline", "2".equals(str(r.get("status"))));
            m.put("canNewVersion", !"0".equals(str(r.get("status"))));
        }
        return m;
    }

    private void assertEditable(Map<String, Object> r, String msg) {
        if ("2".equals(str(r.get("status")))) throw new ServiceException(msg, 40904);
    }

    private void validateScript(JSONObject script) {
        if (script == null) throw new ServiceException("场景脚本不能为空", 400);
        if (!script.containsKey("nodes") || script.getJSONArray("nodes") == null || script.getJSONArray("nodes").isEmpty()) {
            throw new ServiceException("场景脚本至少包含一个节点 nodes", 400);
        }
        JSONArray dialogs = script.getJSONArray("dialogs");
        if (dialogs == null || dialogs.isEmpty()) throw new ServiceException("场景脚本至少包含一条 NPC 对话模板 dialogs", 400);
        for (Object d : dialogs) {
            if (!(d instanceof JSONObject j) || StrUtil.isBlank(j.getStr("intent")) || StrUtil.isBlank(j.getStr("reply"))) {
                throw new ServiceException("对话模板需包含 intent 与回复 reply", 400);
            }
        }
    }

    private JSONObject validateAccessibility(Object raw) {
        JSONObject acc = toJsonObj(raw);
        if (acc == null) throw new ServiceException("无障碍配置 accessibilityJson 必填（四项布尔）", 400);
        for (String k : List.of("voicePrompt", "iconPrompt", "noCountdown", "pauseAllowed")) {
            if (!acc.containsKey(k) || !(acc.get(k) instanceof Boolean)) throw new ServiceException("无障碍配置缺少布尔项：" + k, 400);
        }
        if (Boolean.FALSE.equals(acc.get("noCountdown"))) throw new ServiceException("数字疗法场景必须无倒计时（noCountdown=true）", 400);
        return acc;
    }

    private String nextVersion(String v) {
        try {
            if (v != null && v.matches("v\\d+")) return "v" + (Integer.parseInt(v.substring(1)) + 1);
            if (v != null && v.matches("v\\d+\\.\\d+")) return "v" + Integer.parseInt(v.substring(1)) + ".1";
        } catch (Exception ignored) {}
        return v + ".1";
    }

    private Map<String, Object> require(Long id) {
        return jdbc.queryForList("select * from focus_dtx_scene where id = ? and tenant_id = ? and del_flag = '0'", id, currentTenant())
            .stream().findFirst().orElseThrow(() -> new ServiceException("场景不存在或无权访问", 404));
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

    private static JSONObject toJsonObj(Object v) {
        if (v == null) return null;
        if (v instanceof JSONObject j) return j;
        if (v instanceof Map<?, ?> m) return JSONUtil.parseObj(m);
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try { return JSONUtil.parseObj(s); } catch (Exception e) { throw new ServiceException("JSON 格式不合法", 400); }
    }

    private static Object toObj(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            if (s.startsWith("[")) return JSONUtil.parseArray(s).toList(Object.class);
            if (s.startsWith("{")) return JSONUtil.parseObj(s).toBean(Map.class);
            return s;
        } catch (Exception e) {
            throw new ServiceException("JSON 格式不合法", 400);
        }
    }

    private static JSONObject parseObj(Object v) {
        return toJsonObj(v);
    }

    private static String str(Object v) { return v == null ? null : String.valueOf(v); }
    private static Integer intVal(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }
    private static Long longObj(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }
}

package org.dromara.focus.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfGState;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.support.JdbcKit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

/** 融合教育（T42–T45 / T51）：学校教师范围、教师快评、策略卡/模板、工具包、资源教室排课、巡回指导。 */
@Service
@RequiredArgsConstructor
public class InclusiveService {
    private final JdbcTemplate jdbc;
    private final BizNoGenerator noGen;
    private final AuditRecorder audit;

    private String tenant() { return TenantHelper.getTenantId(); }
    private long uid() { try { return LoginHelper.getUserId(); } catch (Exception e) { return 0L; } }
    private String uname() { try { return LoginHelper.getUsername(); } catch (Exception e) { return "系统"; } }

    /* ================= T42 负责学生 / InclusiveScope / 教师账号 ================= */
    public List<Map<String, Object>> scopeStudents(long teacherId, String tenantId) {
        List<Map<String, Object>> rows = JdbcKit.rows(jdbc, """
            select s.id, s.teacher_id, s.child_id, s.class_name, s.school_tenant_id, s.status,
                   c.child_no, c.name as child_name, c.class_name as child_class
            from focus_inclusive_student s left join focus_child c on c.id=s.child_id
            where s.del_flag='0' and s.school_tenant_id=? and s.teacher_id=? and s.status='0' order by s.class_name, c.name
            """, tenantId, teacherId);
        TenantHelper.ignore(() -> audit.record(tenantId, "inclusive", "scope_resolve", "teacher", String.valueOf(teacherId),
            "负责学生范围", null, "{\"count\":" + rows.size() + "}", "1", null, "DS25 InclusiveScope 解析"));
        return rows;
    }

    public List<Map<String, Object>> adminStudents(String keyword) {
        String t = tenant();
        String kw = "%" + (keyword == null ? "" : keyword) + "%";
        return JdbcKit.rows(jdbc, """
            select s.id, s.teacher_id, s.child_id, s.class_name, s.school_tenant_id, s.status, s.create_time,
                   c.child_no, c.name as child_name, coalesce(u.nick_name,u.user_name) as teacher_name
            from focus_inclusive_student s left join focus_child c on c.id=s.child_id
            left join sys_user u on u.user_id=s.teacher_id
            where s.tenant_id=? and s.del_flag='0' and (c.name like ? or c.child_no like ? or s.class_name like ?) order by s.create_time desc
            """, t, kw, kw, kw);
    }

    public List<Map<String, Object>> teachers() {
        String t = tenant();
        return JdbcKit.rows(jdbc, """
            select distinct u.user_id, u.user_name, coalesce(u.nick_name,u.user_name) as nick_name, r.role_key, r.role_name
            from sys_user u join sys_user_role ur on ur.user_id=u.user_id join sys_role r on r.role_id=ur.role_id
            where u.tenant_id=? and u.del_flag='0' and r.role_key in ('focus_resource_teacher','focus_class_teacher','focus_itinerant_teacher','focus_teacher','focus_therapist','admin')
            order by u.user_id
            """, t);
    }

    public Map<String, Object> assignStudent(Map<String, Object> b) {
        String t = tenant();
        long childId = JdbcKit.lng(b, "childId", 0);
        long teacherId = JdbcKit.lng(b, "teacherId", uid());
        if (childId <= 0 || teacherId <= 0) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        if (JdbcKit.one(jdbc, "select id from focus_child where id=? and tenant_id=? and del_flag='0'", childId, t) == null)
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        Map<String, Object> ex = JdbcKit.one(jdbc, "select id from focus_inclusive_student where school_tenant_id=? and teacher_id=? and child_id=? and del_flag='0'", t, teacherId, childId);
        if (ex != null) {
            jdbc.update("update focus_inclusive_student set class_name=?, status='0', update_by=?, update_time=? where id=?",
                JdbcKit.str(b, "className", ""), uid(), JdbcKit.now(), JdbcKit.lng(ex, "id", 0));
            return JdbcKit.one(jdbc, "select * from focus_inclusive_student where id=?", JdbcKit.lng(ex, "id", 0));
        }
        long id = JdbcKit.id();
        jdbc.update("insert into focus_inclusive_student(id,tenant_id,school_tenant_id,teacher_id,child_id,class_name,status,del_flag,create_by,create_time) values(?,?,?,?,?,?,'0','0',?,?)",
            id, t, t, teacherId, childId, JdbcKit.str(b, "className", ""), uid(), JdbcKit.now());
        audit.record(t, "inclusive", "student_assign", "child", String.valueOf(childId), "负责学生配置", null,
            JSONUtil.toJsonStr(b), "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_inclusive_student where id=?", id);
    }

    public void removeStudent(long id) {
        jdbc.update("update focus_inclusive_student set del_flag='1', update_by=?, update_time=? where id=? and tenant_id=?", uid(), JdbcKit.now(), id, tenant());
    }

    /** 教师 H5 登录：账号必须属于指定学校租户且具有融合教育教师角色，否则 40310。 */
    public Map<String, Object> teacherLogin(Map<String, Object> b) {
        String t = JdbcKit.str(b, "tenantId", "").trim();
        String u = JdbcKit.str(b, "username", "").trim();
        String p = JdbcKit.str(b, "password", "");
        if (StrUtil.hasBlank(t, u, p)) throw FocusErrorCode.TEACHER_TENANT_DENIED.exception();
        Map<String, Object> user = JdbcKit.one(jdbc, """
            select u.user_id, u.user_name, u.nick_name, u.password, u.tenant_id, u.status, u.dept_id
            from sys_user u where u.user_name=? and u.tenant_id=? and u.del_flag='0' limit 1
            """, u, t);
        // 明确区分跨租户账号：用户名存在但租户不一致 -> 40310
        if (user == null || !t.equals(JdbcKit.str(user, "tenantId")) || !"0".equals(JdbcKit.str(user, "status", "0")))
            throw FocusErrorCode.TEACHER_TENANT_DENIED.exception();
        List<Map<String, Object>> roles = JdbcKit.rows(jdbc, """
            select r.role_key, r.role_name from sys_user_role ur join sys_role r on r.role_id=ur.role_id
            where ur.user_id=? and r.role_key in ('focus_resource_teacher','focus_class_teacher','focus_itinerant_teacher','focus_teacher')
            """, JdbcKit.lng(user, "userId", 0));
        if (roles.isEmpty()) throw FocusErrorCode.TEACHER_TENANT_DENIED.exception();
        String hash = JdbcKit.str(user, "password");
        if (hash == null || !BCrypt.checkpw(p, hash)) throw FocusErrorCode.TEACHER_TENANT_DENIED.exception();
        String token = UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> session = new LinkedHashMap<>();
        session.put("userId", JdbcKit.lng(user, "userId", 0));
        session.put("tenantId", t);
        session.put("username", u);
        session.put("nickName", JdbcKit.str(user, "nickName", u));
        session.put("roles", roles.stream().map(r -> JdbcKit.str(r, "roleKey")).toList());
        TenantHelper.ignore(() -> RedisUtils.setCacheObject("focus:teacher:token:" + token, JSONUtil.toJsonStr(session), Duration.ofDays(7)));
        Map<String, Object> out = new LinkedHashMap<>(session);
        out.put("token", token);
        return out;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> requireTeacher(String token) {
        if (StrUtil.isBlank(token)) throw FocusErrorCode.TEACHER_TENANT_DENIED.exception();
        Object cache = TenantHelper.ignore(() -> RedisUtils.getCacheObject("focus:teacher:token:" + token));
        if (cache == null) throw FocusErrorCode.TEACHER_TENANT_DENIED.exception();
        return JSONUtil.parseObj(String.valueOf(cache));
    }

    /* ================= T43 课堂快评 ================= */
    public List<Map<String, Object>> teacherStudents(Map<String, Object> teacher) {
        return scopeStudents(JdbcKit.lng(teacher, "userId", 0), JdbcKit.str(teacher, "tenantId"));
    }

    public Map<String, Object> quickSave(Map<String, Object> teacher, Map<String, Object> b) {
        long uid = JdbcKit.lng(teacher, "userId", 0);
        String t = JdbcKit.str(teacher, "tenantId");
        String syncKey = JdbcKit.str(b, "syncKey", "");
        if (StrUtil.isNotBlank(syncKey)) {
            Map<String, Object> ex = JdbcKit.one(jdbc, "select * from focus_classroom_observation where tenant_id=? and sync_key=? and del_flag='0'", t, syncKey);
            if (ex != null) return ex;
        }
        long childId = JdbcKit.lng(b, "childId", 0);
        if (JdbcKit.one(jdbc, "select id from focus_inclusive_student where school_tenant_id=? and teacher_id=? and child_id=? and status='0' and del_flag='0'", t, uid, childId) == null)
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        int[] scores = new int[5]; String[] keys = {"scoreAttention", "scoreEmotion", "scorePeer", "scoreTask", "scoreRule"};
        for (int i = 0; i < 5; i++) {
            int v = (int) JdbcKit.lng(b, keys[i], 0);
            if (v < 1 || v > 5) throw new ServiceException("五项课堂快评均为 1–5 必填", 400);
            scores[i] = v;
        }
        String sceneRaw = JdbcKit.str(b, "scene", "1");
        String scene = switch (sceneRaw) { case "1", "课堂" -> "1"; case "2", "课间" -> "2"; case "3", "活动", "户外" -> "3"; default -> "1"; };
        String tags = "";
        if (b.get("tags") instanceof java.util.Collection<?> tc) tags = tc.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
        else if (b.get("tags") != null) tags = String.valueOf(b.get("tags"));
        if (tags.length() > 180) tags = tags.substring(0, 180);
        String mode = "2".equals(JdbcKit.str(b, "mode", "online")) || "offline".equalsIgnoreCase(JdbcKit.str(b, "mode", "online")) ? "2" : "1";
        String note = JdbcKit.str(b, "note", "");
        long id = JdbcKit.id();
        String obsNo = noGen.nextClassroomObsNo();
        String now = JdbcKit.now();
        jdbc.update("""
            insert into focus_classroom_observation(id,tenant_id,obs_no,child_id,school_tenant_id,observer_id,scene,score_attention,score_emotion,score_peer,score_task,score_rule,note,observed_at,mode,status,sync_key,submitted_at,data_source,del_flag,create_by,create_time)
            values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'5','0',?,?)
            """, id, t, obsNo, childId, t, uid, scene, scores[0], scores[1], scores[2], scores[3], scores[4], note,
            JdbcKit.str(b, "observedAt", now), mode, "1", StrUtil.sub(syncKey, 0, 64), now, uid, now);
        // 镜像只读观察记录 source=5
        jdbc.update("""
            insert into focus_observation(id,tenant_id,child_id,scene,tags,content,obs_time,recorder_id,data_source,remark,del_flag,create_by,create_time,mirror_from_type,mirror_from_id)
            values(?,?,?,?,?,?,?,?,?,?, '0',?,?,'5',?)
            """, JdbcKit.id(), t, childId, scene, tags, "课堂快评 " + obsNo + "：专注" + scores[0] + "/情绪" + scores[1] + "/同伴" + scores[2] + "/任务" + scores[3] + "/规则" + scores[4] + "；" + note,
            now, uid, "5", "只读镜像，源自课堂快评", uid, now, id);
        audit.record(t, "inclusive", "quick_submit", "classroom_observation", obsNo, "课堂快评", null, JSONUtil.toJsonStr(b), "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_classroom_observation where id=?", id);
    }

    public List<Map<String, Object>> teacherObservations(Map<String, Object> teacher) {
        return JdbcKit.rows(jdbc, """
            select o.*, c.name as child_name, c.child_no from focus_classroom_observation o left join focus_child c on c.id=o.child_id
            where o.tenant_id=? and o.observer_id=? and o.del_flag='0' order by o.create_time desc limit 200
            """, JdbcKit.str(teacher, "tenantId"), JdbcKit.lng(teacher, "userId", 0));
    }

    public List<Map<String, Object>> adminObservations(String keyword, String status) {
        String t = tenant(); String kw = "%" + (keyword == null ? "" : keyword) + "%";
        return JdbcKit.rows(jdbc, """
            select o.*, c.name as child_name, c.child_no, c.class_name as child_class, coalesce(u.nick_name,u.user_name) as observer_name
            from focus_classroom_observation o left join focus_child c on c.id=o.child_id left join sys_user u on u.user_id=o.observer_id
            where o.tenant_id=? and o.del_flag='0' and (o.obs_no like ? or c.name like ? or c.child_no like ?)
              and (? = '' or o.status = ?) order by o.create_time desc limit 300
            """, t, kw, kw, kw, status == null ? "" : status, status == null ? "" : status);
    }

    public Map<String, Object> observationDetail(long id) {
        Map<String, Object> row = JdbcKit.one(jdbc, """
            select o.*, c.name as child_name, c.child_no, coalesce(u.nick_name,u.user_name) as observer_name
            from focus_classroom_observation o left join focus_child c on c.id=o.child_id left join sys_user u on u.user_id=o.observer_id
            where o.id=? and o.tenant_id=?
            """, id, tenant());
        if (row == null) throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        row.put("mirror", JdbcKit.one(jdbc, "select * from focus_observation where mirror_from_type='5' and mirror_from_id=? and tenant_id=?", id, tenant()));
        return row;
    }

    public Map<String, Object> reviewObservation(long id, Map<String, Object> b) {
        String t = tenant();
        Map<String, Object> ex = JdbcKit.one(jdbc, "select * from focus_classroom_observation where id=? and tenant_id=?", id, t);
        if (ex == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        jdbc.update("update focus_classroom_observation set status='3', reviewer_id=?, review_comment=?, update_by=?, update_time=? where id=?",
            uid(), JdbcKit.str(b, "reviewComment", ""), uid(), JdbcKit.now(), id);
        audit.record(t, "inclusive", "obs_review", "classroom_observation", String.valueOf(id), JdbcKit.str(ex, "obsNo"), null, JSONUtil.toJsonStr(b), "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_classroom_observation where id=?", id);
    }

    /* ================= T44 策略卡 / 模板 / 工具包 ================= */
    private Map<String, Object> cardRow(long id) {
        return JdbcKit.one(jdbc, """
            select s.*, c.name as child_name, c.child_no, coalesce(u.nick_name,u.user_name) as confirmed_name
            from focus_support_strategy_card s left join focus_child c on c.id=s.child_id left join sys_user u on u.user_id=s.confirmed_by
            where s.id=? and s.tenant_id=?
            """, id, tenant());
    }

    public List<Map<String, Object>> cards(String keyword, String status, Boolean teacherConfirmed) {
        String t = tenant(); String kw = "%" + (keyword == null ? "" : keyword) + "%";
        String extra = Boolean.TRUE.equals(teacherConfirmed) ? " and s.status='1'" : "";
        return JdbcKit.rows(jdbc, """
            select s.*, c.name as child_name, c.child_no, coalesce(u.nick_name,u.user_name) as confirmed_name
            from focus_support_strategy_card s left join focus_child c on c.id=s.child_id left join sys_user u on u.user_id=s.confirmed_by
            where s.tenant_id=? and s.del_flag='0' and (s.card_no like ? or c.name like ? or s.visual_support like ?)
              and (? = '' or s.status = ?)""" + extra + " order by s.create_time desc limit 300",
            t, kw, kw, kw, status == null ? "" : status, status == null ? "" : status);
    }

    private long insertCard(String t, long childId, long goalId, long templateId, String source, String aiFlag, Map<String, Object> b) {
        long id = JdbcKit.id();
        String no = noGen.nextStrategyCardNo();
        jdbc.update("""
            insert into focus_support_strategy_card(id,tenant_id,card_no,child_id,goal_id,created_by,source,template_id,visual_support,task_breakdown,seat_env,reinforcement,exit_criteria,quick_eval_suggest,status,ai_flag,version_no,del_flag,create_by,create_time)
            values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,'0',?, 1,'0',?,?)
            """, id, t, no, childId, goalId > 0 ? goalId : null, uid(), source, templateId > 0 ? templateId : null,
            JdbcKit.str(b, "visualSupport", "视觉日程卡：把当前任务与下一步用图卡呈现"),
            JdbcKit.str(b, "taskBreakdown", "将任务拆为 3 个可完成的小步骤，每步完成后口头确认"),
            JdbcKit.str(b, "seatEnv", "安排前排靠教师座位，减少走廊与窗户干扰"),
            JdbcKit.str(b, "reinforcement", "完成后即时给予具体表扬与代币贴纸"),
            JdbcKit.str(b, "exitCriteria", "连续 3 次独立完成 80% 步骤"),
            JdbcKit.str(b, "quickEvalSuggest", "下节课用课堂快评 5 项复评并记录变化"),
            aiFlag, uid(), JdbcKit.now());
        return id;
    }

    public Map<String, Object> generateFromGoal(Map<String, Object> b) {
        String t = tenant(); long childId = JdbcKit.lng(b, "childId", 0); long goalId = JdbcKit.lng(b, "goalId", 0);
        if (childId <= 0 || goalId <= 0) throw new ServiceException("childId 与 goalId 必填", 400);
        Map<String, Object> goal = JdbcKit.one(jdbc, "select * from focus_iep_goal where id=? and del_flag='0'", goalId);
        if (goal == null) throw new ServiceException("目标不存在", 404);
        Map<String, Object> req = new LinkedHashMap<>(b);
        if (StrUtil.isBlank(JdbcKit.str(req, "visualSupport"))) req.put("visualSupport", "围绕目标「" + JdbcKit.str(goal, "goalDesc", "IEP 目标") + "」制作视觉提示卡");
        if (StrUtil.isBlank(JdbcKit.str(req, "exitCriteria"))) req.put("exitCriteria", "达成目标：" + JdbcKit.str(goal, "targetValue", "80%") + "（基线 " + JdbcKit.str(goal, "baselineValue", "-") + "）");
        long id = insertCard(t, childId, goalId, 0, "1", "0", req);
        audit.record(t, "inclusive", "strategy_generate_goal", "strategy_card", String.valueOf(id), "策略卡生成", null, JSONUtil.toJsonStr(req), "1", null, null);
        return cardRow(id);
    }

    public Map<String, Object> generateFromTemplate(Map<String, Object> b) {
        String t = tenant(); long childId = JdbcKit.lng(b, "childId", 0); long tplId = JdbcKit.lng(b, "templateId", 0);
        Map<String, Object> tpl = JdbcKit.one(jdbc, "select * from focus_strategy_template where id=? and del_flag='0' and status='0'", tplId);
        if (tpl == null) throw new ServiceException("模板不存在或已下架", 404);
        Map<String, Object> req = new LinkedHashMap<>(b);
        JSONObject steps = JSONUtil.parseObj(StrUtil.blankToDefault(JdbcKit.str(tpl, "stepsJson"), "{}"));
        if (StrUtil.isBlank(JdbcKit.str(req, "taskBreakdown"))) req.put("taskBreakdown", steps.getStr("taskBreakdown", JdbcKit.str(tpl, "title", "任务分解")));
        if (StrUtil.isBlank(JdbcKit.str(req, "seatEnv"))) req.put("seatEnv", JdbcKit.str(tpl, "sceneDesc", "减少环境干扰"));
        if (StrUtil.isBlank(JdbcKit.str(req, "reinforcement"))) req.put("reinforcement", steps.getStr("reinforcement", "即时具体表扬"));
        if (StrUtil.isBlank(JdbcKit.str(req, "visualSupport"))) req.put("visualSupport", steps.getStr("visualSupport", "视觉支持卡"));
        long id = insertCard(t, childId, JdbcKit.lng(b, "goalId", 0), tplId, "2", "0", req);
        return cardRow(id);
    }

    public Map<String, Object> aiDraft(Map<String, Object> b) {
        String t = tenant(); long childId = JdbcKit.lng(b, "childId", 0);
        if (childId <= 0) throw new ServiceException("childId 必填", 400);
        Map<String, Object> child = JdbcKit.one(jdbc, "select * from focus_child where id=? and tenant_id=?", childId, t);
        if (child == null) throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        Map<String, Object> req = new LinkedHashMap<>(b);
        req.putIfAbsent("visualSupport", "AI 草稿：为「" + JdbcKit.str(child, "name", "儿童") + "」生成图文日程与情绪温度计");
        req.putIfAbsent("taskBreakdown", "AI 草稿：按 1-2-3 步拆解任务，每步配自检勾选");
        req.putIfAbsent("seatEnv", "AI 草稿：座位靠近示范同伴，桌面仅保留当前学具");
        req.putIfAbsent("reinforcement", "AI 草稿：完成后 10 秒内给予代币与具体行为表扬");
        req.putIfAbsent("exitCriteria", "AI 草稿：连续 3 次独立完成率达到 80%");
        req.putIfAbsent("quickEvalSuggest", "AI 草稿：课后用课堂快评复评专注/任务两维度");
        long id = insertCard(t, childId, JdbcKit.lng(b, "goalId", 0), 0, "3", "1", req);
        JSONObject log = new JSONObject(); log.set("cardId", id); log.set("childId", childId); log.set("aiMark", "AI草稿");
        jdbc.update("insert into focus_ai_generation_log(id,tenant_id,user_id,scene,input_digest,output_json,model_version,adopted,create_by,create_time) values(?,?,?,?,?,?,?, '0', ?, ?)",
            JdbcKit.id(), t, uid(), "1", "child:" + childId, log.toString(), "preset-strategy-v1", uid(), JdbcKit.now());
        return cardRow(id);
    }

    public Map<String, Object> confirmCard(long id) {
        String t = tenant(); Map<String, Object> c = cardRow(id);
        if (c == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        if ("1".equals(JdbcKit.str(c, "status"))) return c;
        if ("2".equals(JdbcKit.str(c, "status"))) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        long childId = JdbcKit.lng(c, "childId", 0), goalId = JdbcKit.lng(c, "goalId", 0);
        if (goalId > 0) {
            Long other = jdbc.queryForObject("select count(*) from focus_support_strategy_card where tenant_id=? and child_id=? and goal_id=? and status='1' and del_flag='0' and id<>?", Long.class, t, childId, goalId, id);
            if (other != null && other > 0) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        }
        jdbc.update("update focus_support_strategy_card set status='1', confirmed_by=?, confirmed_at=?, update_by=?, update_time=? where id=?",
            uid(), JdbcKit.now(), uid(), JdbcKit.now(), id);
        audit.record(t, "inclusive", "strategy_confirm", "strategy_card", String.valueOf(id), JdbcKit.str(c, "cardNo"), null, "{\"status\":\"1\"}", "1", null, null);
        return cardRow(id);
    }

    public Map<String, Object> stopCard(long id) {
        String t = tenant(); Map<String, Object> c = cardRow(id);
        if (c == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        jdbc.update("update focus_support_strategy_card set status='2', update_by=?, update_time=? where id=?", uid(), JdbcKit.now(), id);
        audit.record(t, "inclusive", "strategy_stop", "strategy_card", String.valueOf(id), JdbcKit.str(c, "cardNo"), null, "{\"status\":\"2\"}", "1", null, null);
        return cardRow(id);
    }

    public Map<String, Object> useCard(long id, Map<String, Object> teacher) {
        Map<String, Object> ex = JdbcKit.one(jdbc, "select * from focus_support_strategy_card where id=?", id);
        if (ex == null || !"1".equals(JdbcKit.str(ex, "status"))) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        if (teacher != null) {
            long uid = JdbcKit.lng(teacher, "userId", 0); String t = JdbcKit.str(teacher, "tenantId");
            if (JdbcKit.one(jdbc, "select id from focus_inclusive_student where school_tenant_id=? and teacher_id=? and child_id=? and status='0' and del_flag='0'", t, uid, JdbcKit.lng(ex, "childId", 0)) == null)
                throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        jdbc.update("update focus_support_strategy_card set used_count=coalesce(used_count,0)+1, last_used_at=? where id=?", JdbcKit.now(), id);
        String t = teacher != null ? JdbcKit.str(teacher, "tenantId") : tenant();
        audit.record(t, "inclusive", "strategy_use", "strategy_card", String.valueOf(id), JdbcKit.str(ex, "cardNo"), null, "{\"used\":1}", "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_support_strategy_card where id=?", id);
    }

    public List<Map<String, Object>> templates() {
        String t = tenant();
        return JdbcKit.rows(jdbc, "select * from focus_strategy_template where del_flag='0' and (tenant_id=? or is_system='1') order by is_system desc, create_time desc", t);
    }

    private String normCategory(String c) {
        if (c == null) return "1";
        if (c.matches("[1-6]")) return c;
        if (c.contains("视觉")) return "1"; if (c.contains("任务")) return "2"; if (c.contains("社交")) return "3";
        if (c.contains("代币") || c.contains("强化")) return "4"; if (c.contains("感统") || c.contains("调节")) return "5"; if (c.contains("沟通")) return "6";
        return "1";
    }

    public Map<String, Object> saveTemplate(Map<String, Object> b) {
        String t = tenant(); long id = JdbcKit.lng(b, "id", 0); String now = JdbcKit.now();
        Object steps = b.get("steps") != null ? b.get("steps") : b.get("stepsJson");
        String stepsJson = steps == null ? "{}" : (steps instanceof String s ? (StrUtil.isBlank(s) ? "{}" : s) : JSONUtil.toJsonStr(steps));
        Object mats = b.get("materials");
        String materialsJson = mats == null ? "[]" : (mats instanceof String ms ? (StrUtil.isBlank(ms) ? "[]" : (ms.trim().startsWith("[") ? ms : JSONUtil.toJsonStr(List.of(ms)))) : JSONUtil.toJsonStr(mats));
        if (id > 0) {
            jdbc.update("""
                update focus_strategy_template set category=?, title=?, scene_desc=?, steps_json=?, materials_json=?, caution=?, status=?, update_by=?, update_time=? where id=? and tenant_id=?
                """, normCategory(JdbcKit.str(b, "category", "1")), JdbcKit.str(b, "title", ""), JdbcKit.str(b, "sceneDesc", ""), stepsJson,
                materialsJson, JdbcKit.str(b, "caution", ""), JdbcKit.str(b, "status", "0"), uid(), now, id, t);
        } else {
            id = JdbcKit.id();
            jdbc.update("""
                insert into focus_strategy_template(id,tenant_id,tpl_no,category,title,scene_desc,steps_json,materials_json,caution,is_system,status,ai_flag,del_flag,create_by,create_time)
                values(?,?,?,?,?,?,?,?,?,'0','0','0','0',?,?)
                """, id, t, noGen.nextStrategyTplNo(), normCategory(JdbcKit.str(b, "category", "1")), JdbcKit.str(b, "title", ""),
                JdbcKit.str(b, "sceneDesc", ""), stepsJson, materialsJson, JdbcKit.str(b, "caution", ""), uid(), now);
        }
        return JdbcKit.one(jdbc, "select * from focus_strategy_template where id=?", id);
    }

    public Map<String, Object> templateStatus(long id, String status) {
        String t = tenant(); Map<String, Object> tpl = JdbcKit.one(jdbc, "select * from focus_strategy_template where id=? and del_flag='0'", id);
        if (tpl == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        if ("1".equals(JdbcKit.str(tpl, "isSystem")) && !"0".equals(status))
            throw new ServiceException("系统模板不可直接下架，请复制到本机构后调整", 400);
        jdbc.update("update focus_strategy_template set status=?, update_by=?, update_time=? where id=? and tenant_id=?", status, uid(), JdbcKit.now(), id, t);
        audit.record(t, "inclusive", "template_status", "strategy_template", String.valueOf(id), JdbcKit.str(tpl, "title"), null, "{\"status\":\"" + status + "\"}", "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_strategy_template where id=?", id);
    }

    public Map<String, Object> copyTemplate(long id) {
        String t = tenant(); Map<String, Object> tpl = JdbcKit.one(jdbc, "select * from focus_strategy_template where id=? and del_flag='0'", id);
        if (tpl == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        long nid = JdbcKit.id();
        jdbc.update("""
            insert into focus_strategy_template(id,tenant_id,tpl_no,category,title,scene_desc,steps_json,materials_json,caution,is_system,status,ai_flag,del_flag,create_by,create_time)
            values(?,?,?,?,?,?,?,?,?,'0','0','0','0',?,?)
            """, nid, t, noGen.nextStrategyTplNo(), JdbcKit.str(tpl, "category"), JdbcKit.str(tpl, "title") + "（副本）",
            JdbcKit.str(tpl, "sceneDesc"), JdbcKit.str(tpl, "stepsJson"), JdbcKit.str(tpl, "materialsJson"), JdbcKit.str(tpl, "caution"), uid(), JdbcKit.now());
        return JdbcKit.one(jdbc, "select * from focus_strategy_template where id=?", nid);
    }

    public List<Map<String, Object>> kits() {
        String t = tenant();
        return JdbcKit.rows(jdbc, "select * from focus_toolkit_template where del_flag='0' and (tenant_id=? or is_system='1') order by is_system desc, create_time desc", t);
    }

    public Map<String, Object> saveKit(Map<String, Object> b) {
        String t = tenant(); long id = JdbcKit.lng(b, "id", 0);
        Object items = b.get("items") != null ? b.get("items") : b.get("itemsJson");
        String itemsJson = items == null ? "[]" : (items instanceof String s ? s : JSONUtil.toJsonStr(items));
        if (id > 0) {
            jdbc.update("update focus_toolkit_template set title=?, category=?, scene_desc=?, items_json=?, status=?, update_by=?, update_time=? where id=? and tenant_id=?",
                JdbcKit.str(b, "title", ""), JdbcKit.str(b, "category", "1"), JdbcKit.str(b, "sceneDesc", ""), itemsJson, JdbcKit.str(b, "status", "0"), uid(), JdbcKit.now(), id, t);
        } else {
            id = JdbcKit.id();
            jdbc.update("insert into focus_toolkit_template(id,tenant_id,kit_no,title,category,scene_desc,items_json,is_system,status,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,'0','0','0',?,?)",
                id, t, noGen.nextToolkitNo(), JdbcKit.str(b, "title", ""), JdbcKit.str(b, "category", "1"), JdbcKit.str(b, "sceneDesc", ""), itemsJson, uid(), JdbcKit.now());
        }
        return JdbcKit.one(jdbc, "select * from focus_toolkit_template where id=?", id);
    }

    /** 工具包 PDF：每页水印（机构/操作人/时间），下载记录写审计。 */
    public byte[] exportKitPdf(long id) {
        String t = tenant(); Map<String, Object> kit = JdbcKit.one(jdbc, "select * from focus_toolkit_template where id=? and del_flag='0' and (tenant_id=? or is_system='1')", id, t);
        if (kit == null) throw new ServiceException("工具包模板不存在", 404);
        audit.record(t, "inclusive", "kit_export", "toolkit", String.valueOf(id), JdbcKit.str(kit, "title"), null, "{\"format\":\"pdf\"}", "1", null, null);
        return buildKitPdf(kit, uname());
    }

    /** 教师端下载工具包：校验租户可见性，写 kit_download 审计（含教师与渠道）并返回带水印 PDF。 */
    public byte[] exportKitPdfForTeacher(long id, Map<String, Object> teacher) {
        String t = JdbcKit.str(teacher, "tenantId");
        Map<String, Object> kit = JdbcKit.one(jdbc, "select * from focus_toolkit_template where id=? and del_flag='0' and (tenant_id=? or is_system='1')", id, t);
        if (kit == null) throw new ServiceException("工具包模板不存在或无权下载", 404);
        JSONObject meta = new JSONObject();
        meta.set("format", "pdf"); meta.set("channel", "teacher"); meta.set("teacherId", teacher.get("userId")); meta.set("teacherName", StrUtil.blankToDefault(JdbcKit.str(teacher, "nickName", ""), JdbcKit.str(teacher, "username", "")));
        audit.record(t, "inclusive", "kit_download", "toolkit", String.valueOf(id), JdbcKit.str(kit, "title"), null, meta.toString(), "1", null, "教师端下载工具包 PDF");
        return buildKitPdf(kit, StrUtil.blankToDefault(JdbcKit.str(teacher, "nickName", ""), JdbcKit.str(teacher, "username", "教师")));
    }

    private byte[] buildKitPdf(Map<String, Object> kit, String actor) {
        String wm = "济南星语儿童发展中心 · " + StrUtil.blankToDefault(actor, "system") + " · " + JdbcKit.now() + " · 融合教育工具包";
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A4);
            PdfWriter writer = PdfWriter.getInstance(doc, bos);
            writer.setPageEvent(new PdfPageEventHelper() {
                @Override public void onEndPage(PdfWriter w, Document d) {
                    PdfContentByte cb = w.getDirectContentUnder();
                    PdfGState gs = new PdfGState(); gs.setFillOpacity(0.15f); cb.setGState(gs);
                    for (int y = 100; y < 780; y += 240) for (int x = -50; x < 480; x += 260) {
                        ColumnText.showTextAligned(cb, Element.ALIGN_LEFT, new Phrase(wm, new Font(Font.HELVETICA, 12, Font.NORMAL, Color.GRAY)), x, y, 30);
                    }
                }
            });
            BaseFont bf = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", false);
            Font title = new Font(bf, 18, Font.BOLD), text = new Font(bf, 11);
            doc.open();
            doc.add(new Paragraph("课堂支持工具包 · " + JdbcKit.str(kit, "title", ""), title));
            doc.add(new Paragraph("编号：" + JdbcKit.str(kit, "kitNo", "") + "  分类：" + JdbcKit.str(kit, "category", ""), text));
            doc.add(new Paragraph("适用场景：" + JdbcKit.str(kit, "sceneDesc", ""), text));
            doc.add(new Paragraph(" ", text));
            doc.add(new Paragraph("支持条目：", text));
            doc.add(new Paragraph(StrUtil.maxLength(JdbcKit.str(kit, "itemsJson", "[]"), 3000), text));
            doc.add(new Paragraph(" ", text));
            doc.add(new Paragraph("使用说明：本工具包由教师结合学生个体情况选用，不替代医疗诊断；打印件含机构与导出人水印。", text));
            doc.close();
            return bos.toByteArray();
        } catch (Exception e) { throw new ServiceException("PDF 生成失败：" + e.getMessage(), 500); }
    }

    /* ================= T45 资源教室排课 / 简版课堂任务 ================= */
    public List<Map<String, Object>> roomWeek(String weekStart) {
        String t = tenant();
        LocalDate start = LocalDate.parse(StrUtil.blankToDefault(weekStart, LocalDate.now().with(java.time.DayOfWeek.MONDAY).toString()));
        String from = start.toString(), to = start.plusDays(6).toString();
        return JdbcKit.rows(jdbc, """
            select s.*, c.name as child_name, c.child_no, coalesce(u.nick_name,u.user_name) as implementer_name
            from focus_schedule s left join focus_child c on c.id=s.child_id left join sys_user u on u.user_id=s.implementer_id
            where s.tenant_id=? and s.del_flag='0' and (s.resource_type='2' or s.is_pullout='1') and s.plan_date between ? and ?
            order by s.plan_date, s.start_time
            """, t, from, to);
    }

    public Map<String, Object> saveRoom(Map<String, Object> b) {
        String t = tenant(); long id = JdbcKit.lng(b, "id", 0);
        long childId = JdbcKit.lng(b, "childId", 0);
        if (childId <= 0) throw new ServiceException("childId 必填", 400);
        String planDate = JdbcKit.str(b, "planDate", LocalDate.now().toString());
        String st = JdbcKit.str(b, "startTime", "09:00"), et = JdbcKit.str(b, "endTime", "09:40");
        if (st.compareTo(et) >= 0) throw new ServiceException("结束时间必须晚于开始时间", 400);
        long impl = JdbcKit.lng(b, "implementerId", uid());
        String room = JdbcKit.str(b, "roomId", "资源教室");
        if (id > 0) {
            jdbc.update("""
                update focus_schedule set child_id=?, plan_date=?, start_time=?, end_time=?, implementer_id=?, place=?, room_id=?, resource_type='2', is_pullout='1', remark=?, update_by=?, update_time=? where id=? and tenant_id=?
                """, childId, planDate, st, et, impl, JdbcKit.str(b, "place", "资源教室"), room, JdbcKit.str(b, "remark", ""), uid(), JdbcKit.now(), id, t);
        } else {
            id = JdbcKit.id();
            jdbc.update("""
                insert into focus_schedule(id,tenant_id,child_id,plan_date,start_time,end_time,implementer_id,place,attendance,room_id,remark,resource_type,is_pullout,del_flag,create_by,create_time)
                values(?,?,?,?,?,?,?,?, '0',?,?, '2','1','0',?,?)
                """, id, t, childId, planDate, st, et, impl, JdbcKit.str(b, "place", "资源教室"), room, JdbcKit.str(b, "remark", ""), uid(), JdbcKit.now());
        }
        audit.record(t, "inclusive", "room_save", "schedule", String.valueOf(id), "资源教室排课", null, JSONUtil.toJsonStr(b), "1", null, "resource_type=2,is_pullout=1");
        Map<String, Object> row = JdbcKit.one(jdbc, "select s.*, c.name as child_name from focus_schedule s left join focus_child c on c.id=s.child_id where s.id=?", id);
        // 仅写课表，不创建/绑定临床目标；课堂任务与 IEP 达成度解耦
        row.put("goalBound", false);
        return row;
    }

    public void deleteRoom(long id) {
        jdbc.update("update focus_schedule set del_flag='1', update_by=?, update_time=? where id=? and tenant_id=? and resource_type='2'", uid(), JdbcKit.now(), id, tenant());
    }

    public List<Map<String, Object>> teacherTasks(Map<String, Object> teacher) {
        String t = JdbcKit.str(teacher, "tenantId");
        return JdbcKit.rows(jdbc, """
            select s.id, s.resource_type, s.is_pullout, s.plan_date, s.start_time, s.end_time, s.place, s.room_id, s.remark,
                   c.name as child_name, c.child_no, '2' as source_type, null as goal_id
            from focus_schedule s left join focus_child c on c.id=s.child_id
            where s.tenant_id=? and s.del_flag='0' and s.resource_type='2' and s.plan_date >= curdate() - interval 7 day
            order by s.plan_date, s.start_time
            """, t);
    }

    /* ================= T51 巡回指导 / 评量观察联动 / 教师消息 ================= */
    public List<Map<String, Object>> itinerants(String keyword) {
        String t = tenant(); String kw = "%" + (keyword == null ? "" : keyword) + "%";
        return JdbcKit.rows(jdbc, """
            select i.*, c.name as child_name, c.child_no, coalesce(u.nick_name,u.user_name) as teacher_name
            from focus_itinerant_record i left join focus_child c on c.id=i.child_id left join sys_user u on u.user_id=i.itinerant_teacher_id
            where i.tenant_id=? and i.del_flag='0' and (i.record_no like ? or c.name like ?) order by i.visit_at desc limit 200
            """, t, kw, kw);
    }

    public Map<String, Object> saveItinerant(Map<String, Object> b, Map<String, Object> teacher) {
        String t = teacher != null ? JdbcKit.str(teacher, "tenantId") : tenant();
        long uid = teacher != null ? JdbcKit.lng(teacher, "userId", 0) : uid();
        String now = JdbcKit.now();
        String problem = JdbcKit.str(b, "problem", ""), suggestion = JdbcKit.str(b, "suggestion", ""), next = JdbcKit.str(b, "nextPlan", "");
        if (StrUtil.hasBlank(problem, suggestion)) throw new ServiceException("问题与建议必填", 400);
        long id = JdbcKit.lng(b, "id", 0);
        String recNo = JdbcKit.str(b, "recordNo", null);
        if (id > 0) {
            Map<String, Object> ex = JdbcKit.one(jdbc, "select * from focus_itinerant_record where id=? and tenant_id=?", id, t);
            if (ex == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
            String app = JdbcKit.str(ex, "appendJson", "[]");
            cn.hutool.json.JSONArray arr = JSONUtil.parseArray(StrUtil.blankToDefault(app, "[]"));
            JSONObject item = new JSONObject(); item.set("time", now); item.set("operator", teacher != null ? JdbcKit.str(teacher, "nickName", "教师") : uname());
            item.set("problem", problem); item.set("suggestion", suggestion); item.set("nextPlan", next);
            arr.add(item);
            // 追加跟进：不覆盖原记录核心字段，仅追加 append_json
            jdbc.update("update focus_itinerant_record set append_json=?, next_plan=?, status=?, update_by=?, update_time=? where id=?",
                arr.toString(), next, JdbcKit.str(b, "status", "1"), uid, now, id);
            return JdbcKit.one(jdbc, "select * from focus_itinerant_record where id=?", id);
        }
        id = JdbcKit.id(); recNo = noGen.nextItinerantNo();
        long schoolTenant = JdbcKit.lng(b, "schoolTenantId", Long.parseLong(t));
        jdbc.update("""
            insert into focus_itinerant_record(id,tenant_id,record_no,itinerant_teacher_id,school_tenant_id,child_id,visit_at,problem,suggestion,next_plan,purpose_tag,status,append_json,del_flag,create_by,create_time)
            values(?,?,?,?,?,?,?,?,?,?,?, '0','[]','0',?,?)
            """, id, t, recNo, uid, String.valueOf(schoolTenant), JdbcKit.lng(b, "childId", 0),
            JdbcKit.str(b, "visitAt", now), problem, suggestion, next, JdbcKit.str(b, "purposeTag", "融合教育巡回"), uid, now);
        return JdbcKit.one(jdbc, "select * from focus_itinerant_record where id=?", id);
    }

    public List<Map<String, Object>> itinerantsForTeacher(Map<String, Object> teacher) {
        return JdbcKit.rows(jdbc, """
            select i.*, c.name as child_name, c.child_no from focus_itinerant_record i left join focus_child c on c.id=i.child_id
            where i.tenant_id=? and i.itinerant_teacher_id=? and i.del_flag='0' order by i.visit_at desc limit 100
            """, JdbcKit.str(teacher, "tenantId"), JdbcKit.lng(teacher, "userId", 0));
    }

    /** 评量联动：家庭观察 + 学校观察只读摘要，不改评分/达成度。 */
    public Map<String, Object> evalObservations(long childId) {
        String t = tenant();
        List<Map<String, Object>> family = JdbcKit.rows(jdbc, """
            select id, scene, behavior_tags_json as tags, context_desc as content, create_time as obs_time, 'family' as source, '只读摘要' as readOnly
            from focus_family_observation where child_id=? and tenant_id=? and del_flag='0' order by create_time desc limit 30
            """, childId, t);
        List<Map<String, Object>> school = JdbcKit.rows(jdbc, """
            select id, scene, note as content, observed_at as obs_time, 'school' as source, '只读摘要' as readOnly,
                   score_attention, score_emotion, score_peer, score_task, score_rule
            from focus_classroom_observation where child_id=? and tenant_id=? and del_flag='0' order by observed_at desc limit 30
            """, childId, t);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("childId", childId); out.put("family", family); out.put("school", school);
        out.put("notice", "观察记录仅作为评估参考依据，只读展示，不修改 9 维度评分与 IEP 达成度");
        return out;
    }

    public List<Map<String, Object>> confirmedCardsForTeacher(long teacherId, String tenantId) {
        return JdbcKit.rows(jdbc, """
            select distinct s.*, c.name as child_name, c.child_no from focus_support_strategy_card s
            join focus_inclusive_student st on st.child_id=s.child_id and st.school_tenant_id=s.tenant_id and st.del_flag='0' and st.status='0'
            left join focus_child c on c.id=s.child_id
            where st.school_tenant_id=? and st.teacher_id=? and s.tenant_id=? and s.status='1' and s.del_flag='0'
            order by s.confirmed_at desc
            """, tenantId, teacherId, tenantId);
    }

    public List<Map<String, Object>> activeTemplatesForTeacher(String tenantId) {
        return JdbcKit.rows(jdbc, "select * from focus_strategy_template where del_flag='0' and status='0' and (tenant_id=? or is_system='1') order by is_system desc", tenantId);
    }

    public List<Map<String, Object>> kitsForTeacher(String tenantId) {
        return JdbcKit.rows(jdbc, "select * from focus_toolkit_template where del_flag='0' and (tenant_id=? or is_system='1') order by is_system desc", tenantId);
    }

    public List<Map<String, Object>> teacherMessages(Map<String, Object> teacher) {
        String t = JdbcKit.str(teacher, "tenantId");
        return JdbcKit.rows(jdbc, """
            select notice_id as id, notice_title as title, cast(notice_content as char) as content, notice_type as type, create_time
            from sys_notice where tenant_id=? order by create_time desc limit 20
            """, t);
    }
}

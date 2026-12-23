package org.dromara.focus.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.support.JdbcKit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/** 辅助检查（T46–T49）：设备台账、眼动、脑电私有文件、行为双人标注、AI 草稿、医师复核、摘要选段。 */
@Service
@RequiredArgsConstructor
public class AssistService {
    private final JdbcTemplate jdbc;
    private final BizNoGenerator noGen;
    private final AuditRecorder audit;

    @Value("${focus.assist.private-dir:${user.home}/.aiep-focus/private-assist}")
    private String privateDir;

    private String tenant() { return TenantHelper.getTenantId(); }
    private long uid() { try { return LoginHelper.getUserId(); } catch (Exception e) { return 0L; } }

    /* ---------- 设备台账 20113 ---------- */
    public List<Map<String, Object>> devices(String keyword, String status) {
        String t = tenant(); String kw = "%" + (keyword == null ? "" : keyword) + "%";
        return JdbcKit.rows(jdbc, "select * from focus_device where tenant_id=? and del_flag='0' and (name like ? or device_no like ?) and (?='' or status=?) order by create_time desc",
            t, kw, kw, status == null ? "" : status, status == null ? "" : status);
    }

    private String deviceTypeCode(String v) {
        if (v == null) return "4";
        String u = v.trim().toUpperCase();
        if (u.matches("[1-4]")) return u;
        if (u.contains("EYE") || v.contains("眼动")) return "1";
        if (u.contains("EEG") || v.contains("脑电")) return "2";
        if (u.contains("VR") || u.contains("平板") || u.contains("PICO")) return "3";
        return "4";
    }

    public Map<String, Object> saveDevice(Map<String, Object> b) {
        String t = tenant(); long id = JdbcKit.lng(b, "id", 0); String now = JdbcKit.now();
        if (id > 0) {
            Map<String, Object> ex = JdbcKit.one(jdbc, "select * from focus_device where id=? and tenant_id=?", id, t);
            if (ex == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
            jdbc.update("update focus_device set name=?, device_type=?, model=?, calibrate_date=?, status=?, remark=?, update_by=?, update_time=? where id=?",
                JdbcKit.str(b, "name", JdbcKit.str(ex, "name")), deviceTypeCode(JdbcKit.str(b, "deviceType", JdbcKit.str(ex, "deviceType"))),
                JdbcKit.str(b, "model", ""), JdbcKit.str(b, "calibrateDate", null), JdbcKit.str(b, "status", "1"),
                JdbcKit.str(b, "remark", ""), uid(), now, id);
        } else {
            id = JdbcKit.id();
            String no = JdbcKit.str(b, "deviceNo", "DEV-" + id);
            jdbc.update("insert into focus_device(id,tenant_id,device_no,name,device_type,model,calibrate_date,status,remark,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?,?,'0',?,?)",
                id, t, no, JdbcKit.str(b, "name", ""), deviceTypeCode(JdbcKit.str(b, "deviceType", "4")), JdbcKit.str(b, "model", ""),
                JdbcKit.str(b, "calibrateDate", null), JdbcKit.str(b, "status", "1"), JdbcKit.str(b, "remark", ""), uid(), now);
        }
        audit.record(t, "device", "save", "device", String.valueOf(id), JdbcKit.str(b, "name", ""), null, JSONUtil.toJsonStr(b), "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_device where id=?", id);
    }

    public Map<String, Object> deviceStatus(long id, String status) {
        if (!Set.of("0", "1", "2").contains(status)) throw new ServiceException("设备状态仅 1 启用 / 0 停用 / 2 维护", 400);
        String t = tenant(); Map<String, Object> ex = JdbcKit.one(jdbc, "select * from focus_device where id=? and tenant_id=?", id, t);
        if (ex == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        jdbc.update("update focus_device set status=?, update_by=?, update_time=? where id=?", status, uid(), JdbcKit.now(), id);
        audit.record(t, "device", "status", "device", String.valueOf(id), JdbcKit.str(ex, "name"), null, "{\"status\":\"" + status + "\"}", "1", null, null);
        return JdbcKit.one(jdbc, "select * from focus_device where id=?", id);
    }

    private String conclusionCode(String c) {
        if (c == null) return null;
        String v = c.trim();
        if (v.matches("[1-3]")) return v;
        if (v.contains("不认可")) return "3";
        if (v.contains("部分")) return "2";
        if (v.contains("认可")) return "1";
        return "1";
    }
    private String conclusionText(String code) {
        if (code == null) return null;
        return switch (code) { case "1" -> "认可"; case "2" -> "部分认可"; case "3" -> "不认可"; default -> code; };
    }

    /* ---------- 辅助检查单 20111/20112 ---------- */
    private Map<String, Object> examRow(long id) {
        Map<String, Object> row = JdbcKit.one(jdbc, """
            select e.*, c.name as child_name, c.child_no, d.name as device_name, d.device_no as device_no,
                   coalesce(u.nick_name,u.user_name) as doctor_name
            from focus_assist_exam e left join focus_child c on c.id=e.child_id
            left join focus_device d on d.id=e.device_id left join sys_user u on u.user_id=e.doctor_id
            where e.id=? and e.tenant_id=? and e.del_flag='0'
            """, id, tenant());
        if (row == null) return null;
        row.put("reviewConclusionText", conclusionText(JdbcKit.str(row, "reviewConclusion", "")));
        row.put("annotations", JdbcKit.rows(jdbc, "select * from focus_assist_annotation where exam_id=? and tenant_id=? and del_flag='0' order by annotator, start_ms", id, tenant()));
        return row;
    }

    public List<Map<String, Object>> exams(String keyword, String status, String examType) {
        String t = tenant(); String kw = "%" + (keyword == null ? "" : keyword) + "%";
        return JdbcKit.rows(jdbc, """
            select e.*, c.name as child_name, c.child_no, d.name as device_name, coalesce(u.nick_name,u.user_name) as doctor_name
            from focus_assist_exam e left join focus_child c on c.id=e.child_id left join focus_device d on d.id=e.device_id
            left join sys_user u on u.user_id=e.doctor_id
            where e.tenant_id=? and e.del_flag='0' and (e.exam_no like ? or c.name like ? or c.child_no like ?)
              and (?='' or e.status=?) and (?='' or e.exam_type=?)
            order by e.create_time desc limit 300
            """, t, kw, kw, kw, status == null ? "" : status, status == null ? "" : status, examType == null ? "" : examType, examType == null ? "" : examType);
    }

    public Map<String, Object> createExam(Map<String, Object> b) {
        String t = tenant(); long childId = JdbcKit.lng(b, "childId", 0);
        if (childId <= 0) throw new ServiceException("childId 必填", 400);
        if (JdbcKit.one(jdbc, "select id from focus_child where id=? and tenant_id=? and del_flag='0'", childId, t) == null)
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        String type = JdbcKit.str(b, "examType", "1");
        if (!Set.of("1", "2", "3").contains(type)) throw new ServiceException("检查类型仅 1 眼动 / 2 脑电 / 3 行为", 400);
        long id = JdbcKit.id(); String no = noGen.nextAssistExamNo(); String now = JdbcKit.now();
        long consentId = JdbcKit.lng(b, "consentId", 0);
        if (consentId <= 0) {
            Map<String, Object> cs = JdbcKit.one(jdbc, "select id from focus_consent_record where child_id=? and tenant_id=? and del_flag='0' order by create_time desc limit 1", childId, t);
            consentId = cs == null ? 0 : JdbcKit.lng(cs, "id", 0);
        }
        jdbc.update("""
            insert into focus_assist_exam(id,tenant_id,exam_no,child_id,assessment_id,exam_type,initiator_id,exam_date,device_id,consent_id,status,quality_flag,quality_resolved_flag,del_flag,create_by,create_time)
            values(?,?,?,?,?,?,?,?,?,?, '0','0','0','0',?,?)
            """, id, t, no, childId, JdbcKit.lng(b, "assessmentId", 0) > 0 ? JdbcKit.lng(b, "assessmentId", 0) : null, type, uid(),
            JdbcKit.str(b, "examDate", now.substring(0, 10)), JdbcKit.lng(b, "deviceId", 0) > 0 ? JdbcKit.lng(b, "deviceId", 0) : null, consentId, uid(), now);
        audit.record(t, "assist", "exam_create", "assist_exam", no, "辅助检查登记", null, JSONUtil.toJsonStr(b), "1", null, null);
        return examRow(id);
    }

    public Map<String, Object> examDetail(long id) {
        Map<String, Object> row = examRow(id);
        if (row == null) throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        return row;
    }

    /** T46 眼动采集：5 点云朵校准 + 60 秒注视采样；原采样不落库，质控失败需重采。 */
    public Map<String, Object> eyeCapture(long id, Map<String, Object> b) {
        Map<String, Object> exam = requireExam(id);
        if (!"1".equals(JdbcKit.str(exam, "examType"))) throw new ServiceException("仅眼动检查可采集眼动指标", 400);
        if (b.containsKey("rawSamples") && b.get("rawSamples") != null) throw new ServiceException("原采样不上传、不落库，仅接收汇总指标", 400);
        int calibAttempts = (int) JdbcKit.lng(b, "calibrationAttempts", 0);
        boolean calibOk = Boolean.TRUE.equals(b.get("calibrationSuccess")) || "true".equals(String.valueOf(b.get("calibrationSuccess")));
        double sampleSec = JdbcKit.dbl(b, "sampleSeconds", 0);
        int calibratePoints = (int) JdbcKit.lng(b, "calibrationPoints", 5);
        boolean needRetry = !calibOk || calibAttempts > 2 || sampleSec < 60 || calibratePoints != 5;
        JSONObject m = new JSONObject();
        m.set("calibrationPoints", calibratePoints); m.set("calibrationAttempts", calibAttempts); m.set("calibrationSuccess", calibOk);
        m.set("sampleSeconds", sampleSec); m.set("fixationDurationMs", JdbcKit.dbl(b, "fixationDurationMs", 0));
        m.set("fixationCount", JdbcKit.lng(b, "fixationCount", 0)); m.set("firstFixationTimeMs", JdbcKit.dbl(b, "firstFixationTimeMs", 0));
        m.set("scanPathSummary", JdbcKit.str(b, "scanPathSummary", "")); m.set("rawStored", false);
        String qNote = needRetry ? (!calibOk || calibAttempts > 2 ? "校准失败，需重采" : "采样不足 60 秒，需重采") : "";
        jdbc.update("update focus_assist_exam set eye_metrics_json=?, quality_flag=?, quality_note=?, quality_resolved_flag='0', update_by=?, update_time=? where id=? and tenant_id=?",
            m.toString(), needRetry ? "1" : "0", qNote, uid(), JdbcKit.now(), id, tenant());
        if (needRetry) audit.record(tenant(), "assist", "eye_quality_retry", "assist_exam", String.valueOf(id), JdbcKit.str(exam, "examNo"), null, m.toString(), "1", null, qNote);
        return examRow(id);
    }

    /** T46/T48 质控处置（重采完成后或人工确认处置）。 */
    public Map<String, Object> resolveQuality(long id, Map<String, Object> b) {
        Map<String, Object> exam = requireExam(id);
        if (!"1".equals(JdbcKit.str(exam, "qualityFlag"))) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        String note = JdbcKit.str(b, "note", "质控已处置");
        jdbc.update("update focus_assist_exam set quality_resolved_flag='1', quality_note=?, update_by=?, update_time=? where id=? and tenant_id=?",
            JdbcKit.str(exam, "qualityNote", "") + "；处置：" + note, uid(), JdbcKit.now(), id, tenant());
        audit.record(tenant(), "assist", "quality_resolve", "assist_exam", String.valueOf(id), JdbcKit.str(exam, "examNo"), null, JSONUtil.toJsonStr(b), "1", null, note);
        return examRow(id);
    }

    /* ---------- T47 脑电私有上传 ---------- */
    public Map<String, Object> uploadEeg(long id, MultipartFile file, Map<String, Object> b) {
        Map<String, Object> exam = requireExam(id); String t = tenant();
        if (file == null || file.isEmpty()) throw new ServiceException("请上传脑电报告文件", 400);
        if (file.getSize() > 10L * 1024 * 1024) throw new ServiceException("报告文件不能超过 10MB", 400);
        String name = StrUtil.blankToDefault(file.getOriginalFilename(), "eeg-report.pdf");
        String ext = StrUtil.subAfter(name, ".", true).toLowerCase();
        if (!Set.of("pdf", "jpg", "jpeg", "png").contains(ext)) throw new ServiceException("仅支持 PDF/JPG/PNG 报告", 400);
        String stored = IdUtil.fastSimpleUUID() + "." + ext;
        try {
            Path dir = Paths.get(privateDir).toAbsolutePath().normalize(); Files.createDirectories(dir);
            try (java.io.InputStream in = file.getInputStream()) { Files.copy(in, dir.resolve(stored), java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException e) { throw new ServiceException("报告保存失败：" + e.getMessage(), 500); }
        long attId = JdbcKit.id();
        jdbc.update("insert into focus_attachment(id,tenant_id,biz_type,biz_id,file_name,oss_id,file_size,file_type,remark,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?,?,'0',?,?)",
            attId, t, "assist_eeg", id, name, attId, file.getSize(), ext, stored, uid(), JdbcKit.now());
        String reportDate = JdbcKit.str(b == null ? Map.of() : b, "reportDate", "");
        String device = JdbcKit.str(b == null ? Map.of() : b, "device", "");
        String conclusion = JdbcKit.str(b == null ? Map.of() : b, "conclusion", "");
        JSONObject eeg = new JSONObject();
        eeg.set("reportFileId", attId); eeg.set("reportDate", reportDate); eeg.set("device", device); eeg.set("conclusion", conclusion);
        boolean complete = StrUtil.isNotBlank(reportDate) && StrUtil.isNotBlank(device) && StrUtil.isNotBlank(conclusion);
        eeg.set("complete", complete); eeg.set("status", complete ? "已完成" : "待补录");
        jdbc.update("update focus_assist_exam set report_file_id=?, eeg_json=?, update_by=?, update_time=? where id=? and tenant_id=?",
            attId, eeg.toString(), uid(), JdbcKit.now(), id, t);
        audit.record(t, "assist", "eeg_upload", "assist_exam", String.valueOf(id), JdbcKit.str(exam, "examNo"), null, "{\"fileId\":" + attId + ",\"complete\":" + complete + "}", "1", null, "私有文件上传");
        return examRow(id);
    }

    public Map<String, Object> patchEegInfo(long id, Map<String, Object> b) {
        Map<String, Object> exam = requireExam(id);
        JSONObject eeg = JSONUtil.parseObj(StrUtil.blankToDefault(JdbcKit.str(exam, "eegJson"), "{}"));
        if (b.containsKey("reportDate")) eeg.set("reportDate", JdbcKit.str(b, "reportDate", ""));
        if (b.containsKey("device")) eeg.set("device", JdbcKit.str(b, "device", ""));
        if (b.containsKey("conclusion")) eeg.set("conclusion", JdbcKit.str(b, "conclusion", ""));
        boolean complete = eeg.getLong("reportFileId", 0L) > 0 && StrUtil.isNotBlank(eeg.getStr("reportDate")) && StrUtil.isNotBlank(eeg.getStr("device")) && StrUtil.isNotBlank(eeg.getStr("conclusion"));
        eeg.set("complete", complete); eeg.set("status", complete ? "已完成" : "待补录");
        jdbc.update("update focus_assist_exam set eeg_json=?, update_by=?, update_time=? where id=? and tenant_id=?", eeg.toString(), uid(), JdbcKit.now(), id, tenant());
        return examRow(id);
    }

    /** 私有文件鉴权下载接口 */
    public Map<String, Object> privateReportFile(long examId) {
        Map<String, Object> exam = requireExam(examId);
        long fileId = JdbcKit.lng(exam, "reportFileId", 0);
        if (fileId <= 0) throw new ServiceException("尚未上传脑电报告", 404);
        Map<String, Object> att = JdbcKit.one(jdbc, "select * from focus_attachment where id=? and tenant_id=? and biz_type='assist_eeg'", fileId, tenant());
        if (att == null) throw new ServiceException("报告文件不存在", 404);
        Path p = Paths.get(privateDir).toAbsolutePath().normalize().resolve(JdbcKit.str(att, "remark"));
        try { return Map.of("bytes", Files.readAllBytes(p), "name", JdbcKit.str(att, "fileName", "report"), "type", JdbcKit.str(att, "fileType", "pdf")); }
        catch (IOException e) { throw new ServiceException("报告文件读取失败", 404); }
    }

    private String behaviorTagCode(String tag) {
        if (tag == null) return "9";
        String v = tag.trim();
        if (v.length() == 1) return v;
        if (v.contains("专注") || v.contains("注视")) return "1";
        if (v.contains("分心") || v.contains("走神")) return "2";
        if (v.contains("离座") || v.contains("离位")) return "3";
        if (v.contains("小动作") || v.contains("刺激")) return "4";
        if (v.contains("互动") || v.contains("社交") || v.contains("同伴")) return "5";
        return "9";
    }
    private String behaviorTagText(String code) {
        return switch (code == null ? "" : code) { case "1" -> "专注"; case "2" -> "分心"; case "3" -> "离座"; case "4" -> "小动作"; case "5" -> "互动"; case "9" -> "其他"; default -> code; };
    }

    /* ---------- T47 行为双人标注与 Cohen κ ---------- */
    public Map<String, Object> saveAnnotations(long id, Map<String, Object> b) {
        Map<String, Object> exam = requireExam(id); String t = tenant();
        String annotator = JdbcKit.str(b, "annotator", "A").toUpperCase();
        if (!Set.of("A", "B").contains(annotator)) throw new ServiceException("标注员仅 A / B", 400);
        Object segsObj = b.get("segments");
        JSONArray segs = segsObj instanceof String s ? JSONUtil.parseArray(s) : JSONUtil.parseArray(JSONUtil.toJsonStr(segsObj == null ? List.of() : segsObj));
        if (segs.isEmpty()) throw new ServiceException("标注片段不能为空", 400);
        for (Object o : segs) {
            JSONObject s = (JSONObject) o;
            double st = s.getDouble("startSec", -1.0), en = s.getDouble("endSec", -1.0);
            if (st < 0 || en <= st) throw new ServiceException("标注片段起止时间不合法", 400);
            if (StrUtil.isBlank(s.getStr("tag"))) throw new ServiceException("标注行为标签不能为空", 400);
        }
        jdbc.update("update focus_assist_annotation set del_flag='1' where exam_id=? and tenant_id=? and annotator=?", id, t, annotator);
        for (Object o : segs) {
            JSONObject s = (JSONObject) o;
            jdbc.update("insert into focus_assist_annotation(id,tenant_id,exam_id,start_ms,end_ms,behavior_tag,annotator,confidence,note,del_flag,create_by,create_time) values(?,?,?,?,?,?,?,?,?,'0',?,?)",
                JdbcKit.id(), t, id, Math.round(s.getDouble("startSec", 0.0) * 1000), Math.round(s.getDouble("endSec", 0.0) * 1000),
                behaviorTagCode(s.getStr("tag")), annotator, s.getDouble("confidence", 1.0), s.getStr("note", ""), uid(), JdbcKit.now());
        }
        JSONObject summary = computeKappa(id, t);
        double kappa = summary.getDouble("kappa", 0.0);
        boolean needReview = summary.getBool("computed", false) && kappa < 0.60;
        jdbc.update("update focus_assist_exam set kappa=?, behavior_summary_json=?, quality_flag=case when ? then '1' else quality_flag end, quality_note=case when ? then concat(coalesce(quality_note,''), '双人标注 κ<0.60，需复核；') else quality_note end, update_by=?, update_time=? where id=? and tenant_id=?",
            summary.getBool("computed", false) ? kappa : null, summary.toString(), needReview, needReview, uid(), JdbcKit.now(), id, t);
        return examRow(id);
    }

    private JSONObject computeKappa(long examId, String t) {
        List<Map<String, Object>> rows = JdbcKit.rows(jdbc, "select * from focus_assist_annotation where exam_id=? and tenant_id=? and del_flag='0' order by start_ms", examId, t);
        List<Map<String, Object>> a = rows.stream().filter(r -> "A".equals(String.valueOf(r.get("annotator")))).toList();
        List<Map<String, Object>> b = rows.stream().filter(r -> "B".equals(String.valueOf(r.get("annotator")))).toList();
        JSONObject out = new JSONObject(); out.set("computed", !a.isEmpty() && !b.isEmpty());
        out.set("annotatorA", a); out.set("annotatorB", b);
        if (a.isEmpty() || !b.isEmpty() == false || b.isEmpty()) { out.set("kappa", 0); out.set("message", "需 A/B 双人标注后计算 κ"); return out; }
        int maxMs = 0; for (Map<String, Object> r : rows) maxMs = Math.max(maxMs, (int) JdbcKit.lng(r, "endMs", 0));
        int secs = Math.max(1, (maxMs + 999) / 1000);
        String[] la = new String[secs], lb = new String[secs];
        Arrays.fill(la, ""); Arrays.fill(lb, "");
        for (Map<String, Object> r : a) fill(la, r);
        for (Map<String, Object> r : b) fill(lb, r);
        Map<String, Integer> ca = new HashMap<>(), cb = new HashMap<>(); int agree = 0;
        for (int i = 0; i < secs; i++) {
            if (la[i].equals(lb[i])) agree++;
            if (!la[i].isEmpty()) ca.merge(la[i], 1, Integer::sum);
            if (!lb[i].isEmpty()) cb.merge(lb[i], 1, Integer::sum);
        }
        double po = (double) agree / secs, pe = 0;
        Set<String> tags = new HashSet<>(); tags.addAll(ca.keySet()); tags.addAll(cb.keySet());
        for (String tag : tags) pe += ((double) ca.getOrDefault(tag, 0) / secs) * ((double) cb.getOrDefault(tag, 0) / secs);
        double kappa = pe >= 0.999999 ? 1.0 : (po - pe) / (1 - pe);
        kappa = Math.round(kappa * 1000) / 1000.0;
        JSONArray diffs = new JSONArray();
        for (int i = 0; i < secs; i++) if (!la[i].equals(lb[i])) {
            JSONObject d = new JSONObject(); d.set("sec", i); d.set("a", la[i]); d.set("b", lb[i]); diffs.add(d);
        }
        out.set("kappa", kappa); out.set("agreement", po); out.set("seconds", secs); out.set("differences", diffs);
        out.set("needReview", kappa < 0.60);
        return out;
    }

    private void fill(String[] arr, Map<String, Object> r) {
        int st = (int) (JdbcKit.lng(r, "startMs", 0) / 1000), en = (int) Math.ceil(JdbcKit.lng(r, "endMs", 0) / 1000.0);
        String tag = JdbcKit.str(r, "behaviorTag", "");
        for (int i = Math.max(0, st); i < Math.min(arr.length, Math.max(en, st + 1)); i++) arr[i] = tag;
    }

    /* ---------- T48 AI 草稿 / 提交解读 / 医师确认 / 摘要选段 ---------- */
    public Map<String, Object> aiDraft(long id) {
        Map<String, Object> exam = requireExam(id); String t = tenant();
        JSONObject draft = new JSONObject();
        draft.set("notice", "AI 草稿，仅供医师参考，不作为诊断结论");
        String type = JdbcKit.str(exam, "examType", "1");
        StringBuilder sb = new StringBuilder();
        if ("1".equals(type)) {
            sb.append("眼动指标：校准 ").append(JdbcKit.str(exam, "eyeMetricsJson", "{}")).append("；提示结合课堂表现进一步评估。");
        } else if ("2".equals(type)) {
            sb.append("脑电报告：").append(JdbcKit.str(exam, "eegJson", "{}")).append("；请医师结合临床访谈判断。");
        } else {
            sb.append("行为观察：κ=").append(JdbcKit.str(exam, "kappa", "-")).append("；建议结合多场景行为记录综合判断。");
        }
        draft.set("draft", sb.toString()); draft.set("readOnly", true);
        jdbc.update("update focus_assist_exam set ai_draft_json=?, ai_draft_flag='1', update_by=?, update_time=? where id=? and tenant_id=?", draft.toString(), uid(), JdbcKit.now(), id, t);
        JSONObject log = new JSONObject(); log.set("examId", id); log.set("draft", sb.toString());
        jdbc.update("insert into focus_ai_generation_log(id,tenant_id,user_id,scene,input_digest,output_json,model_version,adopted,create_by,create_time) values(?,?,?,?,?,?,?, '0', ?,?)",
            JdbcKit.id(), t, uid(), "2", "exam:" + JdbcKit.str(exam, "examNo"), log.toString(), "preset-assist-v1", uid(), JdbcKit.now());
        audit.record(t, "assist", "ai_draft", "assist_exam", String.valueOf(id), JdbcKit.str(exam, "examNo"), null, "{\"aiDraftFlag\":\"1\"}", "1", null, "AI 草稿只读");
        return examRow(id);
    }

    public Map<String, Object> submitInterpretation(long id) {
        Map<String, Object> exam = requireExam(id);
        if ("1".equals(JdbcKit.str(exam, "qualityFlag")) && !"1".equals(JdbcKit.str(exam, "qualityResolvedFlag")))
            throw FocusErrorCode.ASSIST_QUALITY_UNRESOLVED.exception();
        if (!"0".equals(JdbcKit.str(exam, "status")) && !"4".equals(JdbcKit.str(exam, "status")))
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        jdbc.update("update focus_assist_exam set status='1', update_by=?, update_time=? where id=? and tenant_id=?", uid(), JdbcKit.now(), id, tenant());
        audit.record(tenant(), "assist", "submit_interpretation", "assist_exam", String.valueOf(id), JdbcKit.str(exam, "examNo"), null, "{\"status\":\"1\"}", "1", null, null);
        return examRow(id);
    }

    public Map<String, Object> confirm(long id, Map<String, Object> b) {
        Map<String, Object> exam = requireExam(id); String t = tenant();
        if ("2".equals(JdbcKit.str(exam, "status"))) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        if (!"1".equals(JdbcKit.str(exam, "status"))) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        String opinion = JdbcKit.str(b, "doctorOpinion", ""), conclusionText = JdbcKit.str(b, "reviewConclusion", ""), sign = JdbcKit.str(b, "signature", "");
        if (StrUtil.hasBlank(opinion, conclusionText, sign)) throw new ServiceException("医师意见、复核结论与电子签名必填", 400);
        String conclusion = conclusionCode(conclusionText);
        long assessmentId = JdbcKit.lng(exam, "assessmentId", 0);
        if (assessmentId > 0) {
            jdbc.update("update focus_assist_exam set status='3', update_by=?, update_time=? where tenant_id=? and assessment_id=? and exam_type=? and status='2' and id<>?",
                uid(), JdbcKit.now(), t, assessmentId, JdbcKit.str(exam, "examType"), id);
        }
        JSONObject signJson = new JSONObject(); signJson.set("signature", sign); signJson.set("conclusionText", conclusionText); signJson.set("signtime", JdbcKit.now()); signJson.set("signer", uid());
        jdbc.update("update focus_assist_exam set doctor_opinion=?, review_conclusion=?, doctor_id=?, sign_json=?, confirmed_at=?, status='2', update_by=?, update_time=? where id=? and tenant_id=?",
            opinion, conclusion, uid(), signJson.toString(), JdbcKit.now(), uid(), JdbcKit.now(), id, t);
        audit.record(t, "assist", "doctor_confirm", "assist_exam", String.valueOf(id), JdbcKit.str(exam, "examNo"), null, "{\"conclusion\":\"" + conclusion + "\",\"conclusionText\":\"" + conclusionText + "\"}", "1", null, "电子签名确认");
        return examRow(id);
    }

    public Map<String, Object> invalidate(long id, Map<String, Object> b) {
        Map<String, Object> exam = requireExam(id);
        if ("2".equals(JdbcKit.str(exam, "status"))) throw new ServiceException("已确认报告不可直接作废", 400);
        jdbc.update("update focus_assist_exam set status='3', quality_note=concat(coalesce(quality_note,''), ?), update_by=?, update_time=? where id=? and tenant_id=?",
            "作废原因：" + JdbcKit.str(b, "reason", "未确认作废"), uid(), JdbcKit.now(), id, tenant());
        audit.record(tenant(), "assist", "invalidate", "assist_exam", String.valueOf(id), JdbcKit.str(exam, "examNo"), null, JSONUtil.toJsonStr(b), "1", null, null);
        return examRow(id);
    }

    /** 评估下可选的已确认辅助检查摘要；未确认不可选（40916）。 */
    public Map<String, Object> selectableForAssessment(long assessmentId) {
        String t = tenant();
        List<Map<String, Object>> all = JdbcKit.rows(jdbc, """
            select e.id, e.exam_no, e.exam_type, e.status, e.review_conclusion, e.report_file_id, e.eeg_json, e.eye_metrics_json, e.kappa
            from focus_assist_exam e where e.tenant_id=? and e.assessment_id=? and e.del_flag='0' and e.status<>'3' order by e.create_time desc
            """, t, assessmentId);
        List<Map<String, Object>> selectable = new ArrayList<>();
        for (Map<String, Object> e : all) {
            boolean ok = "2".equals(JdbcKit.str(e, "status"));
            e.put("selectable", ok); e.put("disabledReason", ok ? null : "辅助检查尚未完成医师确认，不能进入报告摘要"); e.put("reviewConclusionText", conclusionText(JdbcKit.str(e, "reviewConclusion", "")));
            if (ok) selectable.add(e);
        }
        Map<String, Object> out = new LinkedHashMap<>(); out.put("assessmentId", assessmentId); out.put("exams", all); out.put("selectableCount", selectable.size());
        return out;
    }

    /** 摘要选段写入评估报告（不改 9 维度得分）。 */
    public Map<String, Object> bindSummary(long assessmentId, Map<String, Object> b) {
        String t = tenant();
        Map<String, Object> assess = JdbcKit.one(jdbc, "select * from focus_assessment where id=? and tenant_id=? and del_flag='0'", assessmentId, t);
        if (assess == null) throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        Object idsObj = b.get("examIds");
        List<Long> ids = new ArrayList<>();
        if (idsObj instanceof Collection<?> c) for (Object o : c) ids.add(Long.valueOf(String.valueOf(o)));
        JSONArray evidence = new JSONArray();
        for (Long eid : ids) {
            Map<String, Object> e = JdbcKit.one(jdbc, "select * from focus_assist_exam where id=? and tenant_id=? and assessment_id=? and del_flag='0'", eid, t, assessmentId);
            if (e == null || !"2".equals(JdbcKit.str(e, "status"))) throw FocusErrorCode.ASSIST_NOT_CONFIRMED.exception();
            JSONObject item = new JSONObject();
            item.set("examId", eid); item.set("examNo", JdbcKit.str(e, "examNo")); item.set("examType", JdbcKit.str(e, "examType"));
            item.set("reviewConclusion", JdbcKit.str(e, "reviewConclusion")); item.set("reviewConclusionText", conclusionText(JdbcKit.str(e, "reviewConclusion", ""))); item.set("doctorOpinion", JdbcKit.str(e, "doctorOpinion"));
            item.set("doctorId", e.get("doctorId")); item.set("confirmedAt", JdbcKit.str(e, "confirmedAt"));
            if ("2".equals(JdbcKit.str(e, "examType"))) item.set("eegJson", JdbcKit.str(e, "eegJson"));
            if ("1".equals(JdbcKit.str(e, "examType"))) item.set("eyeMetricsJson", JdbcKit.str(e, "eyeMetricsJson"));
            evidence.add(item);
        }
        String scoreSnapshot = JdbcKit.str(assess, "dimScoresJson", "");
        jdbc.update("update focus_assessment set assist_summary_json=?, update_by=?, update_time=? where id=? and tenant_id=?",
            evidence.toString(), uid(), JdbcKit.now(), assessmentId, t);
        audit.record(t, "assist", "summary_bind", "assessment", String.valueOf(assessmentId), JdbcKit.str(assess, "assessmentNo"), null, evidence.toString(), "1", null, "不改 9 维度得分");
        Map<String, Object> out = new LinkedHashMap<>(); out.put("assessmentId", assessmentId); out.put("evidence", evidence);
        out.put("dimScoresUnchanged", Objects.equals(scoreSnapshot, JdbcKit.str(JdbcKit.one(jdbc, "select * from focus_assessment where id=?", assessmentId), "dimScoresJson", "")));
        out.put("scores", JdbcKit.str(assess, "dimScoresJson", ""));
        return out;
    }

    private Map<String, Object> requireExam(long id) {
        Map<String, Object> exam = JdbcKit.one(jdbc, "select * from focus_assist_exam where id=? and tenant_id=? and del_flag='0'", id, tenant());
        if (exam == null) throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        return exam;
    }
}

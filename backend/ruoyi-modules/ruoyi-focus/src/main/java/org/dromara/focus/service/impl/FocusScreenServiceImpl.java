package org.dromara.focus.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.ConsentScopes;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusFamilyGuardian;
import org.dromara.focus.domain.service.ScreenVideoValidator;
import org.dromara.focus.integration.ScreenAnalysisClient;
import org.dromara.focus.integration.ScreenVideoStorage;
import org.dromara.focus.mapper.FocusFamilyGuardianMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusScreenLeadService;
import org.dromara.focus.service.IFocusScreenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 早期筛查全链路：同意快照、视频上传/预检/生命周期、三档报告/回调、转介与机构线索联动。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusScreenServiceImpl implements IFocusScreenService {

    public static final String STATEMENT = "本筛查结果仅用于早期发展风险提示，不构成医学诊断，不能替代专业评估与医师诊断；如对儿童发展有疑虑，请及时前往正规医疗机构就诊。";
    private static final String LEVEL_1 = "建议关注";
    private static final String LEVEL_2 = "进一步了解";
    private static final String LEVEL_3 = "专业评估";
    private static final Map<String, String> STATUS_LABELS = Map.of(
        "0", "待拍摄", "1", "分析中", "2", "已完成", "3", "分析失败", "4", "已作废");
    private static final Map<String, String> DELETE_REASON_LABELS = Map.of(
        "1", "分析完成即删", "2", "家长主动删除", "3", "机构作废", "4", "撤回同意", "5", "保留到期");
    private static final Map<String, String> REF_STATUS = Map.of(
        "1", "待家长确认", "2", "待机构接收", "3", "已接案", "4", "服务中", "5", "已完成", "6", "已关闭");

    private final JdbcTemplate jdbcTemplate;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;
    private final ScreenVideoStorage storage;
    private final ScreenVideoValidator validator;
    private final ScreenAnalysisClient analysisClient;
    private final IFocusScreenLeadService screenLeadService;
    private final FocusFamilyGuardianMapper guardianMapper;

    @Value("${focus.screen.video.sign-secret:aiep-focus-screen-video-secret}")
    private String signSecret;

    @Value("${focus.screen.analysis.callback-secret:local-screen-callback-secret}")
    private String callbackSecret;

    // ==================== 家长端：记录 / 视频 / 分析 ====================

    @Override
    public List<Map<String, Object>> listParentRecords(Long guardianId, Long childId) {
        requireGuardian(guardianId);
        Binding b = requireBound(guardianId, childId);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select * from focus_screen_record where tenant_id = ? and child_id = ? and del_flag = '0' order by create_time desc, id desc limit 50",
            b.tenantId, childId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            out.add(summaryOf(r));
        }
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createParentRecord(Long guardianId, Map<String, Object> body) {
        Map<String, Object> g = requireGuardian(guardianId);
        Long childId = longObj(body == null ? null : body.get("childId"));
        if (childId == null) {
            throw new ServiceException("childId 不能为空", 400);
        }
        Binding b = requireBound(guardianId, childId);
        Map<String, Object> child = jdbcTemplate.queryForList(
            "select * from focus_child where id = ? and tenant_id = ? limit 1", childId, b.tenantId)
            .stream().findFirst().orElse(null);
        if (child == null) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        Map<String, Object> consent = validConsent(b.tenantId, childId);
        if (consent == null) {
            throw FocusErrorCode.CONSENT_REQUIRED.exception();
        }
        int scope = intVal(consent.get("scope"));
        if ((scope & 8) != 8) {
            throw new ServiceException("监护人尚未单独同意「筛查视频拍摄与 AI 分析」，请先完成该项授权", FocusErrorCode.CONSENT_SCOPE_MISSING.getCode());
        }
        LocalDate birth = null;
        String birthStr = StrUtil.trimToNull(str(body == null ? null : body.get("birthDate")));
        if (birthStr != null) {
            try { birth = LocalDate.parse(birthStr); } catch (Exception e) { throw new ServiceException("出生日期格式应为 yyyy-MM-dd", 400); }
        } else if (child.get("birth_date") != null) {
            birth = toLocalDate(child.get("birth_date"));
        }
        String guardianPhone = null;
        try {
            FocusFamilyGuardian guardian = TenantHelper.ignore(() -> guardianMapper.selectById(guardianId));
            if (guardian != null) guardianPhone = guardian.getPhoneEnc();
        } catch (Exception ignored) {}
        String rawPhone = StrUtil.blankToDefault(StrUtil.trimToNull(str(body == null ? null : body.get("guardianPhone"))),
            StrUtil.blankToDefault(guardianPhone, str(g.get("phone_enc"))));
        long id = IdGeneratorUtil.nextLongId();
        String tenantId = b.tenantId;
        String screenNo = TenantHelper.dynamic(tenantId, () -> bizNoGenerator.nextScreenNo());
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("consentId", consent.get("id"));
        snap.put("consentNo", consent.get("consent_no"));
        snap.put("scope", scope);
        snap.put("scopeLabels", ConsentScopes.labels(scope));
        snap.put("versionNo", consent.get("version_no"));
        snap.put("signTime", str(consent.get("sign_time")));
        snap.put("expireDate", str(consent.get("expire_date")));
        snap.put("scopeBit", 8);
        Map<String, Object> model = currentModel(tenantId);
        Date now = new Date();
        jdbcTemplate.update("insert into focus_screen_record (id, tenant_id, screen_no, child_id, temp_child_name_enc, "
                + "temp_guardian_phone_enc, temp_guardian_phone_hash, birth_date, guardian_user_id, consent_id, "
                + "guardian_consent_snapshot_json, status, upload_duration_sec, model_version_id, retry_count, data_source, del_flag, "
                + "create_by, create_time, update_time) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '0', 0, ?, 0, '1', '0', ?, ?, ?)",
            id, tenantId, screenNo, childId, maskName(str(child.get("name"))), maskPhone(rawPhone),
            storage.sha256Hex(rawPhone == null ? String.valueOf(childId) : rawPhone), birth, guardianId, consent.get("id"),
            JSONUtil.toJsonStr(snap), model == null ? null : model.get("id"), guardianId, now, now);
        auditRecorder.recordParent(tenantId, "parent", "create_screen_record", "screen_record", String.valueOf(id), screenNo,
            null, JSONUtil.toJsonStr(Map.of("childId", childId, "consentId", consent.get("id"), "status", "0")),
            "1", null, "家长发起早期筛查并留存同意快照");
        return detail(guardianId, id);
    }

    @Override
    public Map<String, Object> createVideoToken(Long guardianId, Long recordId, Map<String, Object> body) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        String status = str(rec.get("status"));
        if (!"0".equals(status)) {
            throw new ServiceException("仅待拍摄记录可获取上传凭证", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        String tenantId = str(rec.get("tenant_id"));
        String jobId;
        Map<String, Object> job = jdbcTemplate.queryForList(
            "select * from focus_screen_video_job where tenant_id = ? and screen_id = ? and store_status = '1' and upload_status = '0' "
                + "order by create_time desc limit 1", tenantId, recordId).stream().findFirst().orElse(null);
        if (job != null) {
            jobId = str(job.get("job_id"));
        } else {
            jobId = "SJ" + UUID.randomUUID().toString().replace("-", "").substring(0, 22);
            String objectKey = "screen/" + tenantId + "/" + jobId + ".mp4";
            jdbcTemplate.update("insert into focus_screen_video_job (id, tenant_id, job_id, screen_id, bucket, object_key_enc, "
                    + "file_size, duration_sec, upload_status, store_status, retention_days_snapshot, create_by, create_time, update_time) "
                    + "values (?, ?, ?, ?, 'focus-screen', ?, 0, 0, '0', '1', ?, ?, ?, ?)",
                IdGeneratorUtil.nextLongId(), tenantId, jobId, recordId, objectKey, retentionDays(), guardianId, new Date(), new Date());
        }
        String uploadToken = "UP" + UUID.randomUUID().toString().replace("-", "");
        RedisUtils.setCacheObject("focus:screen:upload:" + jobId, uploadToken, Duration.ofSeconds(900));
        long expiresAt = System.currentTimeMillis() + 900_000L;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jobId", jobId);
        out.put("bucket", "focus-screen");
        out.put("uploadToken", uploadToken);
        out.put("partSize", 5 * 1024 * 1024);
        out.put("chunkUrl", "/api/parent/screen/uploads/" + jobId + "/chunks");
        out.put("expiresIn", 900);
        out.put("expiresAt", expiresAt);
        out.put("maxRetentionDays", 7);
        return out;
    }

    @Override
    public Map<String, Object> uploadChunk(Long guardianId, String jobId, int chunkIndex, int totalChunks, String token, byte[] bytes) {
        requireGuardian(guardianId);
        Map<String, Object> job = jdbcTemplate.queryForList(
            "select * from focus_screen_video_job where job_id = ? limit 1", jobId)
            .stream().findFirst().orElse(null);
        if (job == null) {
            throw new ServiceException("上传任务不存在", 404);
        }
        Map<String, Object> rec = requireOwnRecord(guardianId, longVal(job.get("screen_id")));
        if (!"0".equals(str(rec.get("status"))) || !"1".equals(str(job.get("store_status")))) {
            throw new ServiceException("当前记录状态不可上传视频", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        String cached = RedisUtils.getCacheObject("focus:screen:upload:" + jobId);
        if (StrUtil.isBlank(cached) || (!StrUtil.isBlank(token) && !cached.equals(token))) {
            throw new ServiceException("上传凭证无效或已过期，请重新获取", 403);
        }
        storage.writeChunk(jobId, str(job.get("object_key_enc")), chunkIndex, totalChunks, bytes);
        long size = storage.assembleIfComplete(jobId, str(job.get("object_key_enc")));
        boolean assembled = size >= 0;
        if (assembled) {
            jdbcTemplate.update("update focus_screen_video_job set upload_status = '1', file_size = ?, update_time = now() "
                + "where job_id = ?", size, jobId);
            RedisUtils.deleteObject("focus:screen:upload:" + jobId);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jobId", jobId);
        out.put("uploadedChunks", storage.uploadedChunks(jobId));
        out.put("totalChunks", totalChunks);
        out.put("assembled", assembled);
        out.put("fileSize", assembled ? size : 0);
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submit(Long guardianId, Long recordId, Map<String, Object> body) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        if (!"0".equals(str(rec.get("status")))) {
            throw new ServiceException("仅待拍摄记录可提交分析", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        requireActiveVideoConsent(rec);
        Map<String, Object> job = latestJob(recordId);
        if (job == null || !"1".equals(str(job.get("upload_status"))) || !"1".equals(str(job.get("store_status")))) {
            throw new ServiceException("请先完成视频上传", 400);
        }
        if (storage.sizeOf(str(job.get("object_key_enc"))) <= 0) {
            throw new ServiceException("筛查视频文件不存在，请重新上传", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        Map<String, Object> in = body == null ? Map.of() : body;
        Map<String, Object> quality = validator.validate(intObj(in.get("durationSec")), intObj(in.get("lightingScore")),
            boolObj(in.get("faceDetected")), boolObj(in.get("occluded")), intObj(in.get("blurScore")));
        int days = retentionDays();
        Date now = new Date();
        Date expire = days > 0 ? new Date(now.getTime() + days * 86400_000L) : null;
        jdbcTemplate.update("update focus_screen_video_job set duration_sec = ?, retention_days_snapshot = ?, expire_at = ?, update_time = ? "
            + "where job_id = ?", intVal(quality.get("durationSec")), days, expire, now, job.get("job_id"));
        jdbcTemplate.update("update focus_screen_record set status = '1', upload_duration_sec = ?, video_quality_json = ?, "
                + "analysis_started_at = ?, analysis_finished_at = null, fail_reason = null, retry_count = 0, update_time = ? "
                + "where id = ? and tenant_id = ? and status = '0' and del_flag = '0'",
            intVal(quality.get("durationSec")), JSONUtil.toJsonStr(quality), now, now, recordId, rec.get("tenant_id"));
        startAnalysis(recordId, rec);
        pollRecordNow(recordId);
        return detail(guardianId, recordId);
    }

    @Override
    public Map<String, Object> detail(Long guardianId, Long recordId) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        return detailOf(rec);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> deleteVideo(Long guardianId, Long recordId) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        if (rec.get("video_deleted_at") == null) {
            markVideoDeleted(rec, "2", guardianId, "parent", "家长在家长端主动删除筛查视频");
        }
        return detailOf(reloadRecord(recordId));
    }

    @Override
    public Map<String, Object> videoUrl(Long guardianId, Long recordId) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        Map<String, Object> job = latestJob(recordId);
        if (rec.get("video_deleted_at") != null || job == null || !"1".equals(str(job.get("store_status")))
            || storage.sizeOf(str(job.get("object_key_enc"))) <= 0) {
            throw FocusErrorCode.SCREEN_VIDEO_GONE.exception();
        }
        long expiresAt = System.currentTimeMillis() + 300_000L;
        String url = storage.signedUrl(recordId, str(job.get("job_id")), expiresAt);
        auditRecorder.recordParent(str(rec.get("tenant_id")), "parent", "screen_video_access", "screen_record",
            String.valueOf(recordId), str(rec.get("screen_no")), null,
            JSONUtil.toJsonStr(Map.of("guardianId", guardianId, "expiresAt", expiresAt)), "1", null, "获取筛查视频签名访问 URL");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("url", url);
        out.put("expiresAt", expiresAt);
        return out;
    }

    @Override
    public byte[] readSignedVideo(String token) {
        String[] f = storage.verifySignedUrl(token);
        if (f == null) {
            return null;
        }
        Long screenId = Long.valueOf(f[0]);
        String jobId = f[1];
        Map<String, Object> job = jdbcTemplate.queryForList(
            "select * from focus_screen_video_job where job_id = ? and screen_id = ? limit 1", jobId, screenId)
            .stream().findFirst().orElse(null);
        if (job == null || !"1".equals(str(job.get("store_status")))) {
            return null;
        }
        byte[] bytes = storage.readObject(str(job.get("object_key_enc")));
        if (bytes == null) {
            return null;
        }
        auditRecorder.recordParent(str(job.get("tenant_id")), "parent", "screen_video_access", "screen_record",
            String.valueOf(screenId), "signed-url", null, JSONUtil.toJsonStr(Map.of("jobId", jobId, "size", bytes.length)),
            "1", null, "通过签名 URL 访问筛查视频");
        return bytes;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> retry(Long guardianId, Long recordId) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        doRetry(rec, guardianId, "parent");
        return detailOf(reloadRecord(recordId));
    }

    private void doRetry(Map<String, Object> rec, Long actorId, String module) {
        if (!"3".equals(str(rec.get("status")))) {
            throw new ServiceException("仅分析失败的记录可重试", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        int retry = intVal(rec.get("retry_count"));
        if (retry >= 3) {
            throw new ServiceException("分析重试已达上限（3 次），请重新拍摄", FocusErrorCode.SCREEN_VIDEO_GONE.getCode());
        }
        Map<String, Object> job = latestJob(longVal(rec.get("id")));
        if (rec.get("video_deleted_at") != null || job == null || !"1".equals(str(job.get("store_status")))
            || storage.sizeOf(str(job.get("object_key_enc"))) <= 0) {
            throw FocusErrorCode.SCREEN_VIDEO_GONE.exception();
        }
        Long expireMs = timeMillis(job.get("expire_at"));
        if (expireMs != null && expireMs <= System.currentTimeMillis()) {
            throw FocusErrorCode.SCREEN_VIDEO_GONE.exception();
        }
        requireActiveVideoConsent(rec);
        Date now = new Date();
        jdbcTemplate.update("update focus_screen_record set status = '1', retry_count = retry_count + 1, analysis_started_at = ?, "
                + "analysis_finished_at = null, fail_reason = null, result_level = null, dim_scores_json = null, clips_json = null, "
                + "next_steps = null, update_time = ? where id = ? and tenant_id = ? and status = '3' and retry_count < 3",
            now, now, rec.get("id"), rec.get("tenant_id"));
        startAnalysis(longVal(rec.get("id")), rec);
        pollRecordNow(longVal(rec.get("id")));
        auditRecorder.record(str(rec.get("tenant_id")), module, "retry_screen_analysis", "screen_record",
            str(rec.get("id")), str(rec.get("screen_no")), null,
            JSONUtil.toJsonStr(Map.of("retryCount", retry + 1)), "1", null, "重试筛查分析");
    }

    // ==================== 分析任务 / 回调 / 生命周期 ====================

    private void startAnalysis(Long recordId, Map<String, Object> rec) {
        Map<String, Object> quality = parseMap(str(rec.get("video_quality_json")));
        String taskId = analysisClient.submit(str(rec.get("screen_no")), recordId, quality);
        jdbcTemplate.update("update focus_screen_record set analysis_task_id = ?, update_time = now() where id = ? and tenant_id = ?",
            taskId, recordId, rec.get("tenant_id"));
    }

    private void pollRecordNow(Long recordId) {
        Map<String, Object> rec = reloadRecord(recordId);
        if (rec == null || !"1".equals(str(rec.get("status"))) || StrUtil.isBlank(str(rec.get("analysis_task_id")))) {
            return;
        }
        try {
            Map<String, Object> r = analysisClient.query(str(rec.get("analysis_task_id")));
            String st = str(r == null ? null : r.get("status"));
            if ("success".equals(st)) {
                completeSuccess(rec, castMap(r.get("result")));
            } else if ("failed".equals(st)) {
                completeFail(rec, StrUtil.blankToDefault(str(r.get("failReason")), "分析失败，请稍后重试"));
            }
        } catch (Exception e) {
            log.warn("筛查分析轮询失败 recordId={}", recordId, e);
        }
    }

    @Override
    public Map<String, Object> handleCallback(String rawBody, String signature) {
        if (!verifyCallbackSignature(rawBody, signature)) {
            throw new ServiceException("回调签名校验失败", 401);
        }
        JSONObject obj = JSONUtil.parseObj(rawBody);
        String taskId = StrUtil.trimToNull(obj.getStr("taskId"));
        Long screenId = obj.getLong("screenId");
        if (StrUtil.isBlank(taskId) && screenId == null) {
            throw new ServiceException("taskId 或 screenId 不能为空", 400);
        }
        Map<String, Object> rec = StrUtil.isNotBlank(taskId)
            ? jdbcTemplate.queryForList("select * from focus_screen_record where analysis_task_id = ? and del_flag = '0' limit 1", taskId)
                .stream().findFirst().orElse(null)
            : jdbcTemplate.queryForList("select * from focus_screen_record where id = ? and del_flag = '0' limit 1", screenId)
                .stream().findFirst().orElse(null);
        if (rec == null) {
            throw new ServiceException("筛查记录不存在", 404);
        }
        if (screenId != null && longVal(rec.get("id")) != null && !screenId.equals(longVal(rec.get("id")))) {
            throw new ServiceException("回调记录不匹配", 400);
        }
        if (!"1".equals(str(rec.get("status")))) {
            throw new ServiceException("记录当前非分析中状态", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        boolean success = obj.getBool("success", false);
        if (success) {
            completeSuccess(rec, castMap(obj.get("result")));
        } else {
            completeFail(rec, StrUtil.blankToDefault(obj.getStr("failReason"), "分析失败，请重试"));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("recordId", rec.get("id"));
        out.put("status", success ? "2" : "3");
        return out;
    }

    private boolean verifyCallbackSignature(String rawBody, String signature) {
        if (StrUtil.isBlank(signature) || rawBody == null) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(callbackSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] sig = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : sig) hex.append(String.format("%02x", b));
            return MessageDigest.isEqual(hex.toString().getBytes(StandardCharsets.UTF_8),
                signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    private void completeSuccess(Map<String, Object> rec, Map<String, Object> result) {
        Long recordId = longVal(rec.get("id"));
        String tenantId = str(rec.get("tenant_id"));
        List<Map<String, Object>> dims = normalizeDims(result == null ? null : result.get("dims"));
        double avg = dims.stream().mapToInt(d -> intVal(d.get("score"))).average().orElse(0);
        ModelThreshold threshold = thresholds(tenantId, longObjOrNull(rec.get("model_version_id")));
        String level = avg < threshold.tier1() ? "3" : (avg < threshold.tier2() ? "2" : "1");
        List<Map<String, Object>> clips = normalizeClips(result == null ? null : result.get("clips"));
        String nextSteps = nextStepsFor(level);
        Date now = new Date();
        Map<String, Object> before = Map.of("status", str(rec.get("status")), "resultLevel", String.valueOf(rec.get("result_level")));
        int only = jdbcTemplate.update("update focus_screen_record set status = '2', result_level = ?, dim_scores_json = ?, clips_json = ?, "
                + "next_steps = ?, analysis_finished_at = ?, fail_reason = null, update_time = ? where id = ? and tenant_id = ? and status = '1'",
            level, JSONUtil.toJsonStr(dims), JSONUtil.toJsonStr(clips), nextSteps, now, now, recordId, tenantId);
        if (only == 0) {
            return;
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", "2");
        after.put("resultLevel", level);
        after.put("resultLabel", levelLabel(level));
        after.put("avgScore", avg);
        after.put("modelVersionId", rec.get("model_version_id"));
        auditRecorder.record(tenantId, "screen", "screen_analysis_complete", "screen_record", String.valueOf(recordId),
            str(rec.get("screen_no")), JSONUtil.toJsonStr(before), JSONUtil.toJsonStr(after), "1", null, "筛查分析完成并生成固定三档提示");
        Map<String, Object> job = latestJob(recordId);
        int retention = job != null && job.get("retention_days_snapshot") != null ? intVal(job.get("retention_days_snapshot")) : 0;
        if (retention <= 0) {
            markVideoDeleted(reloadRecord(recordId), "1", null, "system", "分析完成按默认策略立即删除筛查视频");
        } else if (job != null) {
            Date expire = new Date(now.getTime() + Math.min(retention, 7) * 86400_000L);
            jdbcTemplate.update("update focus_screen_video_job set expire_at = ?, update_time = now() where job_id = ?",
                expire, job.get("job_id"));
        }
    }

    private void completeFail(Map<String, Object> rec, String failReason) {
        Long recordId = longVal(rec.get("id"));
        String tenantId = str(rec.get("tenant_id"));
        String reason = StrUtil.subPre(StrUtil.blankToDefault(failReason, "分析失败"), 480);
        int only = jdbcTemplate.update("update focus_screen_record set status = '3', fail_reason = ?, analysis_finished_at = ?, update_time = ? "
            + "where id = ? and tenant_id = ? and status = '1'", reason, new Date(), new Date(), recordId, tenantId);
        if (only > 0) {
            auditRecorder.record(tenantId, "screen", "screen_analysis_fail", "screen_record", String.valueOf(recordId),
                str(rec.get("screen_no")), JSONUtil.toJsonStr(Map.of("status", "1")),
                JSONUtil.toJsonStr(Map.of("status", "3", "failReason", reason)), "0", reason, "筛查分析失败");
        }
    }

    @Override
    public Map<String, Object> pollPendingAnalysis() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select * from focus_screen_record where status = '1' and del_flag = '0' "
                + "and analysis_started_at is not null and analysis_started_at <= date_sub(now(), interval 10 minute) limit 50");
        int polled = 0, completed = 0, failed = 0;
        for (Map<String, Object> rec : rows) {
            polled++;
            String taskId = str(rec.get("analysis_task_id"));
            if (StrUtil.isBlank(taskId)) {
                completeFail(rec, "分析任务未成功提交（缺少任务号）");
                failed++;
                continue;
            }
            try {
                Long started = timeMillis(rec.get("analysis_started_at"));
                if (started != null && System.currentTimeMillis() - started > 30 * 60_000L) {
                    completeFail(rec, "分析超时（超过 30 分钟未返回）");
                    failed++;
                    continue;
                }
                Map<String, Object> r = analysisClient.query(taskId);
                String st = str(r == null ? null : r.get("status"));
                if ("success".equals(st)) {
                    completeSuccess(rec, castMap(r.get("result")));
                    completed++;
                } else if ("failed".equals(st)) {
                    completeFail(rec, StrUtil.blankToDefault(str(r.get("failReason")), "分析失败"));
                    failed++;
                }
            } catch (Exception e) {
                log.warn("筛查分析轮询异常 recordId={}", rec.get("id"), e);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("polled", polled);
        out.put("completed", completed);
        out.put("failed", failed);
        return out;
    }

    @Override
    public Map<String, Object> purgeVideos() {
        List<Map<String, Object>> jobs = jdbcTemplate.queryForList(
            "select * from focus_screen_video_job where store_status in ('1','3') "
                + "and (store_status = '3' or (expire_at is not null and expire_at <= now())) limit 50");
        int scanned = jobs.size(), deleted = 0, retry = 0;
        for (Map<String, Object> job : jobs) {
            boolean ok = storage.deleteObject(str(job.get("object_key_enc")));
            Date now = new Date();
            if (ok) {
                String reason = "3".equals(str(job.get("store_status"))) ? StrUtil.blankToDefault(str(job.get("delete_reason")), "5") : "5";
                Long auditId = auditRecorder.record(str(job.get("tenant_id")), "screen", "screen_video_delete", "screen_video_job",
                    str(job.get("job_id")), str(job.get("job_id")), JSONUtil.toJsonStr(Map.of("storeStatus", str(job.get("store_status")))),
                    JSONUtil.toJsonStr(Map.of("storeStatus", "2", "deleteReason", reason)), "1", null,
                    "筛查视频生命周期清理：" + DELETE_REASON_LABELS.getOrDefault(reason, "到期清理"));
                jdbcTemplate.update("update focus_screen_video_job set store_status = '2', delete_reason = ?, deleted_at = ?, "
                    + "delete_audit_id = ?, update_time = ? where job_id = ?", reason, now, auditId, now, job.get("job_id"));
                jdbcTemplate.update("update focus_screen_record set video_deleted_at = coalesce(video_deleted_at, ?), "
                    + "video_delete_reason = coalesce(video_delete_reason, ?), clips_json = null, update_time = ? "
                    + "where id = ? and tenant_id = ? and del_flag = '0'", now, reason, now, job.get("screen_id"), job.get("tenant_id"));
                deleted++;
            } else {
                jdbcTemplate.update("update focus_screen_video_job set store_status = '3', update_time = now() where job_id = ?",
                    job.get("job_id"));
                retry++;
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scanned", scanned);
        out.put("deleted", deleted);
        out.put("retry", retry);
        return out;
    }

    // ==================== 家长端：转介 ====================

    @Override
    public List<Map<String, Object>> referralOrgs(Long guardianId, Long recordId) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        String fromTenant = str(rec.get("tenant_id"));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select p.tenant_id, p.org_name, p.org_type, p.intro from focus_org_profile p "
                + "join sys_tenant t on t.tenant_id = p.tenant_id "
                + "where p.del_flag = '0' and t.del_flag = '0' and t.status = '0' and p.tenant_id <> ? and p.tenant_id <> '000000' "
                + "order by field(p.org_type, '3','4','1','2','6','5'), p.tenant_id", fromTenant);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tenantId", str(r.get("tenant_id")));
            m.put("orgName", r.get("org_name"));
            m.put("orgType", str(r.get("org_type")));
            m.put("orgTypeLabel", orgTypeLabel(str(r.get("org_type"))));
            m.put("intro", r.get("intro"));
            out.add(m);
        }
        return out;
    }

    @Override
    public List<Map<String, Object>> listParentReferrals(Long guardianId, Long recordId) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select r.*, p.org_name from focus_cross_org_referral r left join focus_org_profile p on p.tenant_id = r.to_tenant_id "
                + "where r.source_screen_id = ? and r.tenant_id = ? and r.parent_guardian_id = ? and r.del_flag = '0' "
                + "order by r.create_time desc, r.id desc", recordId, rec.get("tenant_id"), guardianId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            out.add(referralVo(r, rec));
        }
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createReferral(Long guardianId, Long recordId, Map<String, Object> body) {
        requireGuardian(guardianId);
        Map<String, Object> rec = requireOwnRecord(guardianId, recordId);
        if (!"2".equals(str(rec.get("status")))) {
            throw new ServiceException("仅已完成筛查的记录可发起转介", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        Map<String, Object> in = body == null ? Map.of() : body;
        String toTenant = StrUtil.trimToNull(str(in.get("toTenantId")));
        if (toTenant == null) {
            throw new ServiceException("请选择意向机构", 400);
        }
        String fromTenant = str(rec.get("tenant_id"));
        if (toTenant.equals(fromTenant)) {
            throw new ServiceException("不能转介至当前筛查机构", 400);
        }
        Integer orgCount = jdbcTemplate.queryForObject(
            "select count(*) from sys_tenant where tenant_id = ? and status = '0' and del_flag = '0'", Integer.class, toTenant);
        if (orgCount == null || orgCount == 0) {
            throw new ServiceException("意向机构不存在或已停用", 400);
        }
        Integer shareScope = intObj(in.get("shareScope"));
        if (shareScope == null || shareScope < 1 || shareScope > 4) {
            throw new ServiceException("共享范围应为 1 报告摘要 / 2 报告全文 / 3 评估 / 4 计划", 400);
        }
        Integer shareDays = intObj(in.get("shareDays"));
        if (shareDays == null) shareDays = 30;
        if (shareDays < 1 || shareDays > 90) {
            throw new ServiceException("共享期限应在 1–90 天之间", 400);
        }
        String purpose = StrUtil.blankToDefault(StrUtil.trimToNull(str(in.get("purpose"))), "筛查转介");
        long id = IdGeneratorUtil.nextLongId();
        String referralNo = TenantHelper.dynamic(fromTenant, () -> bizNoGenerator.nextReferralLoopNo());
        Date now = new Date();
        Date expire = new Date(now.getTime() + 7 * 86400_000L);
        jdbcTemplate.update("insert into focus_cross_org_referral (id, tenant_id, referral_no, child_id, from_tenant_id, to_tenant_id, "
                + "source_type, source_screen_id, share_scope, share_days, purpose, status, expire_at, remind_at, parent_guardian_id, "
                + "del_flag, create_by, create_time, update_time) values (?, ?, ?, ?, ?, ?, '1', ?, ?, ?, ?, '1', ?, ?, ?, '0', ?, ?, ?)",
            id, fromTenant, referralNo, rec.get("child_id"), fromTenant, toTenant, recordId, shareScope, shareDays, purpose,
            expire, new Date(now.getTime() + 3 * 86400_000L), guardianId, guardianId, now, now);
        auditRecorder.recordParent(fromTenant, "parent", "create_screen_referral", "screen_referral", String.valueOf(id), referralNo,
            null, JSONUtil.toJsonStr(Map.of("screenId", recordId, "toTenantId", toTenant, "shareScope", shareScope, "shareDays", shareDays)),
            "1", null, "家长发起筛查转介（待确认）");
        Map<String, Object> r = jdbcTemplate.queryForMap("select r.*, p.org_name from focus_cross_org_referral r "
            + "left join focus_org_profile p on p.tenant_id = r.to_tenant_id where r.id = ?", id);
        return referralVo(r, rec);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> confirmReferral(Long guardianId, Long referralId) {
        requireGuardian(guardianId);
        Map<String, Object> ref = jdbcTemplate.queryForList(
            "select * from focus_cross_org_referral where id = ? and parent_guardian_id = ? and del_flag = '0' limit 1",
            referralId, guardianId).stream().findFirst().orElse(null);
        if (ref == null) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        if (!"1".equals(str(ref.get("status")))) {
            throw new ServiceException("仅待家长确认的转介可确认", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        Long refExpireMs = timeMillis(ref.get("expire_at"));
        if (refExpireMs != null && refExpireMs < System.currentTimeMillis()) {
            throw new ServiceException("转介确认已超过 7 天有效期，请重新发起", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        Map<String, Object> rec = reloadRecord(longVal(ref.get("source_screen_id")));
        requireOwnRecord(guardianId, longVal(ref.get("source_screen_id")));
        if (rec == null || !"2".equals(str(rec.get("status")))) {
            throw new ServiceException("源筛查记录不可用", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        String fromTenant = str(ref.get("from_tenant_id"));
        String toTenant = str(ref.get("to_tenant_id"));
        int shareScope = intVal(ref.get("share_scope"));
        int shareDays = intVal(ref.get("share_days"));
        Date now = new Date();
        Date expire = new Date(now.getTime() + shareDays * 86400_000L);
        String grantNo = TenantHelper.dynamic(fromTenant, () -> bizNoGenerator.nextShareGrantNo());
        Long grantId = IdGeneratorUtil.nextLongId();
        Object globalId = rec.get("global_id");
        if (globalId == null) {
            List<Map<String, Object>> gi = jdbcTemplate.queryForList(
                "select global_id as id from focus_child_index_link where child_id = ? and tenant_id = ? and link_status = '1' and del_flag = '0' limit 1", rec.get("child_id"), fromTenant);
            if (!gi.isEmpty()) globalId = gi.get(0).get("id");
        }
        jdbcTemplate.update("insert into focus_data_share_grant (id, tenant_id, grant_no, child_id, global_id, from_tenant_id, to_tenant_id, "
                + "source_referral_id, scopes_json, share_days, start_time, expire_at, purpose, status, parent_guardian_id, renew_count, "
                + "del_flag, create_by, create_time, update_time) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '1', ?, 0, '0', ?, ?, ?)",
            grantId, fromTenant, grantNo, rec.get("child_id"), globalId, fromTenant, toTenant, referralId,
            JSONUtil.toJsonStr(List.of(shareScope)), shareDays, now, expire,
            StrUtil.blankToDefault(str(ref.get("purpose")), "筛查转介"), guardianId, guardianId, now, now);
        int upd = jdbcTemplate.update("update focus_cross_org_referral set status = '2', parent_confirmed_at = ?, grant_id = ?, update_time = ? "
            + "where id = ? and status = '1' and del_flag = '0'", now, grantId, now, referralId);
        if (upd == 0) {
            throw new ServiceException("转介状态已变化，请刷新后重试", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        Long leadId = screenLeadService.createLeadFromReferral(ref, rec, grantId);
        auditRecorder.recordParent(fromTenant, "parent", "confirm_screen_referral", "screen_referral", String.valueOf(referralId),
            str(ref.get("referral_no")), JSONUtil.toJsonStr(Map.of("status", "1")),
            JSONUtil.toJsonStr(Map.of("status", "2", "grantId", grantId, "grantNo", grantNo, "leadId", leadId)),
            "1", null, "家长确认转介：创建共享授权与机构线索");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("referralId", referralId);
        out.put("status", "2");
        out.put("statusLabel", REF_STATUS.get("2"));
        out.put("grantId", grantId);
        out.put("grantNo", grantNo);
        out.put("grantExpireAt", expire);
        out.put("leadId", leadId);
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> rejectReferral(Long guardianId, Long referralId, Map<String, Object> body) {
        requireGuardian(guardianId);
        String reason = StrUtil.trimToNull(str(body == null ? null : body.get("reason")));
        if (reason == null) {
            throw new ServiceException("拒绝原因不能为空", 400);
        }
        Map<String, Object> ref = jdbcTemplate.queryForList(
            "select * from focus_cross_org_referral where id = ? and parent_guardian_id = ? and del_flag = '0' limit 1",
            referralId, guardianId).stream().findFirst().orElse(null);
        if (ref == null) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        if (!"1".equals(str(ref.get("status")))) {
            throw new ServiceException("仅待家长确认的转介可拒绝", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        Date now = new Date();
        jdbcTemplate.update("update focus_cross_org_referral set status = '6', close_type = '1', close_reason = ?, reject_reason = ?, "
            + "update_time = ? where id = ? and status = '1'", reason, reason, now, referralId);
        auditRecorder.recordParent(str(ref.get("from_tenant_id")), "parent", "reject_screen_referral", "screen_referral",
            String.valueOf(referralId), str(ref.get("referral_no")), JSONUtil.toJsonStr(Map.of("status", "1")),
            JSONUtil.toJsonStr(Map.of("status", "6", "rejectReason", reason)), "1", null, "家长拒绝筛查转介：" + reason);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("referralId", referralId);
        out.put("status", "6");
        out.put("statusLabel", REF_STATUS.get("6"));
        out.put("rejectReason", reason);
        return out;
    }

    // ==================== 管理端：记录详情 / 作废 / 重试 ====================

    @Override
    public Map<String, Object> adminRecordDetail(Long recordId) {
        Map<String, Object> rec = reloadRecord(recordId);
        if (rec == null) {
            throw new ServiceException("筛查记录不存在", 404);
        }
        return detailOf(rec);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> invalidate(Long recordId, Map<String, Object> body) {
        String reason = StrUtil.trimToNull(str(body == null ? null : body.get("reason")));
        if (reason == null) {
            throw new ServiceException("作废原因不能为空", 400);
        }
        Map<String, Object> rec = reloadRecord(recordId);
        if (rec == null) {
            throw new ServiceException("筛查记录不存在", 404);
        }
        if ("4".equals(str(rec.get("status")))) {
            throw new ServiceException("记录已作废", FocusErrorCode.SCREEN_STATE_NOT_ALLOWED.getCode());
        }
        Date now = new Date();
        jdbcTemplate.update("update focus_screen_record set status = '4', fail_reason = ?, update_time = ? "
            + "where id = ? and tenant_id = ? and del_flag = '0'", reason, now, recordId, rec.get("tenant_id"));
        Map<String, Object> fresh = reloadRecord(recordId);
        markVideoDeleted(fresh, "3", null, "org", "机构作废筛查记录：" + reason);
        auditRecorder.record(str(rec.get("tenant_id")), "screen", "invalidate_screen", "screen_record", String.valueOf(recordId),
            str(rec.get("screen_no")), JSONUtil.toJsonStr(Map.of("status", str(rec.get("status")))),
            JSONUtil.toJsonStr(Map.of("status", "4", "reason", reason)), "1", null, "作废筛查记录并删除视频");
        return detailOf(reloadRecord(recordId));
    }

    @Override
    public Map<String, Object> adminRetry(Long recordId) {
        Map<String, Object> rec = reloadRecord(recordId);
        if (rec == null) {
            throw new ServiceException("筛查记录不存在", 404);
        }
        doRetry(rec, null, "org");
        return detailOf(reloadRecord(recordId));
    }

    // ==================== 内部辅助 ====================

    private void markVideoDeleted(Map<String, Object> rec, String reason, Long actorId, String module, String note) {
        if (rec == null) return;
        Long recordId = longVal(rec.get("id"));
        String tenantId = str(rec.get("tenant_id"));
        Map<String, Object> job = latestJob(recordId);
        Date now = new Date();
        boolean ok = true;
        if (job != null && !"2".equals(str(job.get("store_status")))) {
            ok = storage.deleteObject(str(job.get("object_key_enc")));
            if (ok) {
                jdbcTemplate.update("update focus_screen_video_job set store_status = '2', delete_reason = ?, deleted_at = ?, update_time = ? "
                    + "where job_id = ?", reason, now, now, job.get("job_id"));
            } else {
                jdbcTemplate.update("update focus_screen_video_job set store_status = '3', delete_reason = ?, update_time = ? "
                    + "where job_id = ?", reason, now, job.get("job_id"));
            }
        }
        jdbcTemplate.update("update focus_screen_record set video_deleted_at = coalesce(video_deleted_at, ?), "
            + "video_delete_reason = coalesce(video_delete_reason, ?), clips_json = null, update_time = ? where id = ? and tenant_id = ?",
            now, reason, now, recordId, tenantId);
        if ("parent".equals(module)) {
            auditRecorder.recordParent(tenantId, "parent", "delete_screen_video", "screen_record", String.valueOf(recordId),
                str(rec.get("screen_no")), JSONUtil.toJsonStr(Map.of("videoDeleted", rec.get("video_deleted_at") != null)),
                JSONUtil.toJsonStr(Map.of("videoDeleted", true, "deleteReason", reason, "physicalDeleted", ok)),
                "1", null, note);
        } else if (actorId != null || "org".equals(module)) {
            auditRecorder.record(tenantId, module, "delete_screen_video", "screen_record", String.valueOf(recordId),
                str(rec.get("screen_no")), null,
                JSONUtil.toJsonStr(Map.of("videoDeleted", true, "deleteReason", reason, "physicalDeleted", ok)),
                "1", null, note);
        }
    }

    private Map<String, Object> detailOf(Map<String, Object> rec) {
        if (rec == null) {
            throw new ServiceException("筛查记录不存在", 404);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        Long recordId = longVal(rec.get("id"));
        Map<String, Object> job = latestJob(recordId);
        boolean videoDeleted = rec.get("video_deleted_at") != null;
        String status = str(rec.get("status"));
        String level = str(rec.get("result_level"));
        List<Map<String, Object>> dims = normalizeDims(parseJson(str(rec.get("dim_scores_json"))));
        double avg = dims.stream().mapToInt(d -> intVal(d.get("score"))).average().orElse(0);
        out.put("id", recordId);
        out.put("screenNo", rec.get("screen_no"));
        out.put("childId", longVal(rec.get("child_id")));
        out.put("childNameMask", rec.get("temp_child_name_enc"));
        out.put("guardianPhoneMask", rec.get("temp_guardian_phone_enc"));
        out.put("birthDate", rec.get("birth_date") == null ? null : toLocalDate(rec.get("birth_date")).toString());
        out.put("consentId", longVal(rec.get("consent_id")));
        out.put("consentSnapshot", parseMap(str(rec.get("guardian_consent_snapshot_json"))));
        out.put("status", status);
        out.put("statusLabel", STATUS_LABELS.getOrDefault(status, status));
        out.put("resultLevel", level);
        out.put("resultLabel", level == null ? null : levelLabel(level));
        out.put("avgScore", dims.isEmpty() ? null : Math.round(avg));
        out.put("dimScores", dims);
        out.put("clipsAvailable", !videoDeleted);
        out.put("clips", videoDeleted ? List.of() : normalizeClips(parseJson(str(rec.get("clips_json")))));
        out.put("nextSteps", rec.get("next_steps"));
        out.put("statement", STATEMENT);
        out.put("compliance", "本报告为固定三档非诊断性提示，不含疾病诊断名称、药物或治疗方案建议。");
        out.put("failReason", rec.get("fail_reason"));
        out.put("retryCount", intVal(rec.get("retry_count")));
        out.put("canRetry", "3".equals(status) && intVal(rec.get("retry_count")) < 3 && !videoDeleted
            && job != null && "1".equals(str(job.get("store_status"))));
        out.put("videoDeleted", videoDeleted);
        out.put("videoDeleteReason", rec.get("video_delete_reason"));
        out.put("videoDeleteReasonLabel", rec.get("video_delete_reason") == null ? null
            : DELETE_REASON_LABELS.getOrDefault(str(rec.get("video_delete_reason")), str(rec.get("video_delete_reason"))));
        out.put("videoDeletedAt", rec.get("video_deleted_at"));
        out.put("videoRetentionDays", job == null ? 0 : intVal(job.get("retention_days_snapshot")));
        out.put("videoExpireAt", job == null ? null : job.get("expire_at"));
        out.put("canDeleteVideo", !videoDeleted && job != null && "1".equals(str(job.get("store_status"))));
        out.put("uploadDurationSec", rec.get("upload_duration_sec"));
        out.put("videoQuality", parseMap(str(rec.get("video_quality_json"))));
        out.put("analysisStartedAt", rec.get("analysis_started_at"));
        out.put("analysisFinishedAt", rec.get("analysis_finished_at"));
        out.put("createdAt", rec.get("create_time"));
        out.put("modelVersionId", rec.get("model_version_id"));
        out.put("dataSource", rec.get("data_source"));
        return out;
    }

    private Map<String, Object> summaryOf(Map<String, Object> r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", longVal(r.get("id")));
        m.put("screenNo", r.get("screen_no"));
        m.put("status", str(r.get("status")));
        m.put("statusLabel", STATUS_LABELS.getOrDefault(str(r.get("status")), str(r.get("status"))));
        m.put("resultLevel", r.get("result_level"));
        m.put("resultLabel", r.get("result_level") == null ? null : levelLabel(str(r.get("result_level"))));
        m.put("videoDeleted", r.get("video_deleted_at") != null);
        m.put("createdAt", r.get("create_time"));
        return m;
    }

    private Map<String, Object> referralVo(Map<String, Object> r, Map<String, Object> rec) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", longVal(r.get("id")));
        m.put("referralNo", r.get("referral_no"));
        m.put("screenId", longVal(r.get("source_screen_id")));
        m.put("childId", longVal(r.get("child_id")));
        m.put("toTenantId", r.get("to_tenant_id"));
        m.put("orgName", r.get("org_name"));
        m.put("shareScope", str(r.get("share_scope")));
        m.put("shareScopeLabel", shareScopeLabel(str(r.get("share_scope"))));
        m.put("shareDays", intVal(r.get("share_days")));
        m.put("purpose", r.get("purpose"));
        m.put("status", str(r.get("status")));
        m.put("statusLabel", REF_STATUS.getOrDefault(str(r.get("status")), str(r.get("status"))));
        m.put("expireAt", r.get("expire_at"));
        m.put("grantId", longVal(r.get("grant_id")));
        m.put("rejectReason", r.get("reject_reason"));
        m.put("createdAt", r.get("create_time"));
        return m;
    }

    private List<Map<String, Object>> normalizeDims(Object raw) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("code", str(m.get("code")));
                    item.put("name", StrUtil.blankToDefault(str(m.get("name")), dimName(str(m.get("code")))));
                    item.put("score", intVal(m.get("score")));
                    out.add(item);
                }
            }
        } else if (raw instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (e.getKey() == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                String code = String.valueOf(e.getKey());
                item.put("code", code);
                item.put("name", dimName(code));
                item.put("score", intVal(e.getValue()));
                out.add(item);
            }
        }
        return out;
    }

    private List<Map<String, Object>> normalizeClips(Object raw) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("startSec", intVal(m.get("startSec")));
                    item.put("label", str(m.get("label")));
                    item.put("note", str(m.get("note")));
                    out.add(item);
                }
            }
        }
        return out;
    }

    private static String dimName(String code) {
        if (code == null) return "维度";
        return switch (code) {
            case "attention" -> "专注参与";
            case "social" -> "互动回应";
            case "adaptive" -> "适应与配合";
            case "language" -> "语言沟通";
            case "motor" -> "运动协调";
            default -> code;
        };
    }

    private static String levelLabel(String level) {
        return switch (level) {
            case "1" -> LEVEL_1;
            case "2" -> LEVEL_2;
            case "3" -> LEVEL_3;
            default -> level;
        };
    }

    private static String nextStepsFor(String level) {
        return switch (level) {
            case "3" -> "建议尽快前往正规医疗机构（发育行为儿科 / 儿童保健科）进行专业评估；本结果不作为诊断依据。";
            case "2" -> "建议预约机构发育行为咨询或评估，并结合日常观察进一步了解儿童发展情况。";
            default -> "保持规律作息与日常亲子互动，2–4 周后可在家长端再次进行筛查观察。";
        };
    }

    private static String shareScopeLabel(String scope) {
        return switch (scope) {
            case "1" -> "仅报告摘要";
            case "2" -> "报告全文";
            case "3" -> "评估资料";
            case "4" -> "干预计划";
            default -> scope;
        };
    }

    private static String orgTypeLabel(String t) {
        return switch (t == null ? "" : t) {
            case "1" -> "特殊教育学校";
            case "2" -> "康复机构";
            case "3" -> "医院";
            case "4" -> "综合儿童发展中心";
            case "6" -> "融合教育示范校";
            default -> "其他机构";
        };
    }

    private ModelThreshold thresholds(String tenantId, Long modelId) {
        try {
            List<Map<String, Object>> rows;
            if (modelId != null) {
                rows = jdbcTemplate.queryForList("select * from focus_screen_model_version where id = ? and del_flag = '0' limit 1", modelId);
            } else {
                rows = jdbcTemplate.queryForList("select * from focus_screen_model_version where tenant_id in (?, '000000') and del_flag = '0' "
                    + "and status = '1' and is_current = '1' order by field(tenant_id, ?, '000000') limit 1", tenantId, tenantId);
            }
            if (!rows.isEmpty()) {
                JSONObject o = JSONUtil.parseObj(StrUtil.blankToDefault(str(rows.get(0).get("threshold_json")), "{}"));
                int t1 = o.getInt("tier1", 50);
                int t2 = o.getInt("tier2", 75);
                if (t1 > 0 && t1 < t2 && t2 <= 100) return new ModelThreshold(t1, t2);
            }
        } catch (Exception e) {
            log.warn("读取筛查阈值失败，使用默认阈值", e);
        }
        return new ModelThreshold(50, 75);
    }

    private Map<String, Object> currentModel(String tenantId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select * from focus_screen_model_version where tenant_id in (?, '000000') and del_flag = '0' and status = '1' and is_current = '1' "
                + "order by field(tenant_id, ?, '000000') limit 1", tenantId, tenantId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private int retentionDays() {
        try {
            List<String> v = jdbcTemplate.queryForList(
                "select config_value from sys_config where config_key = 'focus.screen.video.retention-days' limit 1", String.class);
            if (!v.isEmpty() && StrUtil.isNotBlank(v.get(0))) {
                int d = Integer.parseInt(v.get(0).trim());
                return Math.max(0, Math.min(7, d));
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private Map<String, Object> validConsent(String tenantId, Long childId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select * from focus_consent_record where tenant_id = ? and child_id = ? and del_flag = '0' and status = '1' "
                + "and expire_date >= curdate() order by expire_date desc, id desc limit 1", tenantId, childId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void requireActiveVideoConsent(Map<String, Object> rec) {
        Map<String, Object> consent = validConsent(str(rec.get("tenant_id")), longVal(rec.get("child_id")));
        if (consent == null) {
            throw FocusErrorCode.CONSENT_REQUIRED.exception();
        }
        if ((intVal(consent.get("scope")) & 8) != 8) {
            throw new ServiceException("监护人未同意「筛查视频拍摄与 AI 分析」，无法继续", FocusErrorCode.CONSENT_SCOPE_MISSING.getCode());
        }
    }

    private Map<String, Object> requireGuardian(Long guardianId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select * from focus_family_guardian where id = ? and del_flag = '0' and status = '1' limit 1", guardianId);
        if (rows.isEmpty()) {
            throw FocusErrorCode.PARENT_ACCOUNT_INVALID.exception();
        }
        return rows.get(0);
    }

    private Binding requireBound(Long guardianId, Long childId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select tenant_id, is_primary from focus_family_binding where guardian_id = ? and child_id = ? and status = '1' and del_flag = '0' limit 1",
            guardianId, childId);
        if (rows.isEmpty()) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        return new Binding(str(rows.get(0).get("tenant_id")), "1".equals(str(rows.get(0).get("is_primary"))));
    }

    private Map<String, Object> requireOwnRecord(Long guardianId, Long recordId) {
        Map<String, Object> rec = reloadRecord(recordId);
        if (rec == null) {
            throw new ServiceException("筛查记录不存在", 404);
        }
        Binding b = requireBound(guardianId, longVal(rec.get("child_id")));
        if (!StrUtil.equals(b.tenantId(), str(rec.get("tenant_id")))) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        return rec;
    }

    private Map<String, Object> reloadRecord(Long recordId) {
        if (recordId == null) return null;
        return jdbcTemplate.queryForList("select * from focus_screen_record where id = ? and del_flag = '0' limit 1", recordId)
            .stream().findFirst().orElse(null);
    }

    private Map<String, Object> latestJob(Long recordId) {
        return jdbcTemplate.queryForList("select * from focus_screen_video_job where screen_id = ? "
            + "order by create_time desc, id desc limit 1", recordId).stream().findFirst().orElse(null);
    }

    private static Map<String, Object> parseMap(String json) {
        if (StrUtil.isBlank(json)) return Map.of();
        try {
            JSONObject o = JSONUtil.parseObj(json);
            Map<String, Object> m = new LinkedHashMap<>();
            for (String k : o.keySet()) m.put(k, o.get(k));
            return m;
        } catch (Exception e) {
            return Map.of();
        }
    }

    private static Object parseJson(String json) {
        if (StrUtil.isBlank(json)) return null;
        try {
            String t = json.trim();
            if (t.startsWith("[")) return JSONUtil.parseArray(t);
            if (t.startsWith("{")) return JSONUtil.parseObj(t);
            return t;
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Object o) {
        if (o instanceof Map<?, ?> m) {
            Map<String, Object> r = new LinkedHashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) r.put(String.valueOf(e.getKey()), e.getValue());
            return r;
        }
        if (o instanceof String s && StrUtil.isNotBlank(s)) {
            return parseMap(s);
        }
        return null;
    }

    private static LocalDate toLocalDate(Object o) {
        if (o instanceof LocalDate d) return d;
        if (o instanceof java.sql.Date d) return d.toLocalDate();
        if (o instanceof Date d) return new java.sql.Date(d.getTime()).toLocalDate();
        try { return LocalDate.parse(String.valueOf(o).substring(0, 10)); } catch (Exception e) { return null; }
    }

    private static String maskName(String name) {
        if (StrUtil.isBlank(name)) return "**";
        if (name.length() == 1) return name + "*";
        return name.charAt(0) + "*".repeat(Math.min(3, name.length() - 1));
    }

    private static String maskPhone(String phone) {
        if (StrUtil.isBlank(phone)) return null;
        if (phone.length() >= 7) return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
        return "***";
    }

    private static String str(Object o) { return o == null ? null : String.valueOf(o); }
    private static Integer intObj(Object o) {
        if (o == null || StrUtil.isBlank(String.valueOf(o))) return null;
        if (o instanceof Number n) return n.intValue();
        try { return Integer.valueOf(String.valueOf(o).trim()); } catch (Exception e) { return null; }
    }
    private static int intVal(Object o) { Integer v = intObj(o); return v == null ? 0 : v; }
    private static Long longObj(Object o) { return longVal(o); }
    private static Long longVal(Object o) {
        if (o == null || StrUtil.isBlank(String.valueOf(o))) return null;
        if (o instanceof Number n) return n.longValue();
        try { return Long.valueOf(String.valueOf(o).trim()); } catch (Exception e) { return null; }
    }
    private static Long longObjOrNull(Object o) { return longVal(o); }
    private static Boolean boolObj(Object o) {
        if (o == null) return null;
        if (o instanceof Boolean b) return b;
        return Boolean.valueOf(String.valueOf(o));
    }

    private record Binding(String tenantId, boolean primary) {}
    private record ModelThreshold(int tier1, int tier2) {}

    private static Long timeMillis(Object v) {
        if (v == null) return null;
        if (v instanceof Date d) return d.getTime();
        if (v instanceof LocalDateTime ldt) return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        if (v instanceof java.time.OffsetDateTime odt) return odt.toInstant().toEpochMilli();
        if (v instanceof java.time.LocalDate ld) return ld.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return null;
    }
}

package org.dromara.focus.listener;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.constant.ConsentScopes;
import org.dromara.focus.domain.event.ConsentScopeWithdrawnEvent;
import org.dromara.focus.integration.ScreenVideoStorage;
import org.dromara.focus.service.AuditRecorder;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 知情同意单项撤回联动监听（2.0 / R22 / DDD「同意撤回联动」）。
 *
 * <p>与撤回事务同事务同步执行，按 scopeBit 执行停采 / 停用 / 删视频 / 停任务：</p>
 * <ul>
 *   <li>8 筛查视频：作废筛查记录（0–3 → 4）、标记视频已删并置存储任务为已删除（原因=4 撤回同意）；</li>
 *   <li>16 辅助检查数据：在途检查单（0/1/2）作废为 4；</li>
 *   <li>32 数字疗法与AI对话：未结束场次中止（end_reason=3 一键中止），未完成处方停用为 3；</li>
 *   <li>64 家庭任务与打卡：未完成家庭任务关闭为 4，后续家庭观察停止接收（由 ConsentGuard 位 64 拦截）；</li>
 *   <li>128 课堂观察与融合教育：待处理快评（0/1）置为已复核并备注停止接收，后续提交由 ConsentGuard 位 128 拦截；</li>
 *   <li>256 跨机构共享升级：撤销该儿童有效共享授权，关联评估引用失效，并同步撤销旧 v1.0 有效授权；</li>
 *   <li>512 远程督导：后续远程督导预约停止接收（由 ConsentGuard 位 512 拦截），历史记录保留。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConsentRevocationLinkageListener {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final String REASON_SHARE = "监护人撤回跨机构共享升级同意";
    private static final String REASON_DTX = "监护人撤回数字疗法与AI对话同意";
    private static final String REASON_CLASSROOM = "监护人撤回课堂观察与融合教育同意，停止接收";

    private final JdbcTemplate jdbcTemplate;
    private final AuditRecorder auditRecorder;
    private final ScreenVideoStorage screenVideoStorage;

    @EventListener
    public void onScopeWithdrawn(ConsentScopeWithdrawnEvent event) {
        if (event == null || event.childId() == null) {
            return;
        }
        String tenantId = event.tenantId();
        Long childId = event.childId();
        int bit = event.scopeBit() == null ? 0 : event.scopeBit();
        Map<String, Object> linkage = new LinkedHashMap<>();

        switch (bit) {
            case 8 -> linkageScreenVideo(tenantId, childId, linkage);
            case 16 -> linkageAssistExam(tenantId, childId, linkage);
            case 32 -> linkageDtx(tenantId, childId, linkage);
            case 64 -> linkageHomeTask(tenantId, childId, linkage);
            case 128 -> linkageClassroom(childId, linkage);
            case 256 -> linkageShareGrant(tenantId, childId, linkage);
            case 512 -> linkage.put("supervisionCollectionBlocked", true);
            default -> linkage.put("note", "基础同意项单项撤回，仅更新同意范围掩码");
        }

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("scopeBit", bit);
        after.put("scopeLabel", ConsentScopes.label(bit));
        after.put("linkage", linkage);
        String json = JSONUtil.toJsonStr(after);
        auditRecorder.record(tenantId, "consent", "withdraw_scope_linkage", "consent",
            String.valueOf(event.consentId()), null, null,
            json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX), "1", null);
    }

    private void linkageScreenVideo(String tenantId, Long childId, Map<String, Object> linkage) {
        // 撤回同意：先物理删除未清理视频，再标记记录/存储任务（原因=4 撤回同意）
        List<String> objectKeys = jdbcTemplate.queryForList(
            "select j.object_key_enc from focus_screen_video_job j join focus_screen_record s on j.screen_id = s.id "
                + "where j.tenant_id = ? and s.tenant_id = ? and s.child_id = ? and j.store_status in ('1','3')",
            String.class, tenantId, tenantId, childId);
        int physicalDeleted = 0;
        for (String key : objectKeys) {
            if (screenVideoStorage.deleteObject(key)) {
                physicalDeleted++;
            }
        }
        linkage.put("videoObjectsPhysicallyDeleted", physicalDeleted);
        Integer pending = jdbcTemplate.queryForObject(
            "select count(*) from focus_screen_record where tenant_id = ? and child_id = ? "
                + "and del_flag = '0' and status in ('0','1')", Integer.class, tenantId, childId);
        int screens = jdbcTemplate.update(
            "update focus_screen_record set status = '4', video_deleted_at = now(), video_delete_reason = '4', clips_json = null, "
                + "update_time = now() where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "and status in ('0','1','2','3')", tenantId, childId);
        int jobs = jdbcTemplate.update(
            "update focus_screen_video_job j join focus_screen_record s on j.screen_id = s.id "
                + "set j.store_status = '2', j.deleted_at = now(), j.delete_reason = '4', j.update_time = now() "
                + "where j.tenant_id = ? and s.tenant_id = ? and s.child_id = ? and j.store_status in ('1','3')",
            tenantId, tenantId, childId);
        linkage.put("screenRecordsInvalidated", screens);
        linkage.put("pendingScreensInvalidated", pending == null ? 0 : pending);
        linkage.put("videoJobsDeleted", jobs);
    }

    private void linkageAssistExam(String tenantId, Long childId, Map<String, Object> linkage) {
        int exams = jdbcTemplate.update(
            "update focus_assist_exam set status = '4', update_time = now() "
                + "where tenant_id = ? and child_id = ? and del_flag = '0' and status in ('0','1','2')",
            tenantId, childId);
        linkage.put("assistExamsInvalidated", exams);
    }

    private void linkageDtx(String tenantId, Long childId, Map<String, Object> linkage) {
        int sessions = jdbcTemplate.update(
            "update focus_dtx_session set ended_at = now(), end_reason = '3', update_time = now() "
                + "where tenant_id = ? and child_id = ? and ended_at is null", tenantId, childId);
        int prescriptions = jdbcTemplate.update(
            "update focus_dtx_prescription set status = '3', stop_reason = ?, update_time = now() "
                + "where tenant_id = ? and child_id = ? and del_flag = '0' and status in ('0','1')",
            REASON_DTX, tenantId, childId);
        linkage.put("dtxSessionsAborted", sessions);
        linkage.put("dtxPrescriptionsStopped", prescriptions);
    }

    private void linkageHomeTask(String tenantId, Long childId, Map<String, Object> linkage) {
        int tasks = jdbcTemplate.update(
            "update focus_home_task set status = '4', update_time = now() "
                + "where tenant_id = ? and child_id = ? and del_flag = '0' and status in ('0','1')",
            tenantId, childId);
        linkage.put("homeTasksClosed", tasks);
        linkage.put("familyObservationCollectionBlocked", true);
    }

    private void linkageClassroom(Long childId, Map<String, Object> linkage) {
        int observations = jdbcTemplate.update(
            "update focus_classroom_observation set status = '2', review_comment = ?, update_time = now() "
                + "where child_id = ? and del_flag = '0' and status in ('0','1')",
            REASON_CLASSROOM, childId);
        linkage.put("classroomObservationsStopped", observations);
        linkage.put("classroomCollectionBlocked", true);
    }

    private void linkageShareGrant(String tenantId, Long childId, Map<String, Object> linkage) {
        List<Long> grantIds = jdbcTemplate.queryForList(
            "select id from focus_data_share_grant where child_id = ? and status = '1' and del_flag = '0'",
            Long.class, childId);
        int grants = 0;
        int refs = 0;
        if (!grantIds.isEmpty()) {
            List<Object> args = new ArrayList<>();
            args.add(REASON_SHARE);
            args.addAll(grantIds);
            String in = String.join(",", Collections.nCopies(grantIds.size(), "?"));
            grants = jdbcTemplate.update(
                "update focus_data_share_grant set status = '2', revoke_reason = ?, update_time = now() "
                    + "where id in (" + in + ") and status = '1'", args.toArray());
            refs = jdbcTemplate.update(
                "update focus_eval_reference set status = '2', update_time = now() "
                    + "where grant_id in (" + in + ") and status = '1'", grantIds.toArray());
        }
        int legacyRevoked = jdbcTemplate.update(
            "update focus_data_grant set status = '2', revoke_reason = ?, revoke_time = now(), update_time = now() "
                + "where child_id = ? and from_tenant_id = ? and status = '1' and del_flag = '0'",
            REASON_SHARE, childId, tenantId);
        linkage.put("shareGrantsRevoked", grants);
        linkage.put("evalReferencesInvalidated", refs);
        linkage.put("legacyGrantsRevoked", legacyRevoked);
    }
}
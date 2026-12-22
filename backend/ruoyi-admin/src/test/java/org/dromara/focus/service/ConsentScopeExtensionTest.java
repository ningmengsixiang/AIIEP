package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.ConsentScopes;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusConsentRecord;
import org.dromara.focus.domain.bo.FocusDataGrantCreateBo;
import org.dromara.focus.domain.bo.FocusDataGrantRevokeBo;
import org.dromara.focus.domain.event.ConsentScopeWithdrawnEvent;
import org.dromara.focus.domain.service.ConsentGuard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T29 同意扩展与单项撤回联动验证：
 * 10 类同意位（1–512）护栏校验、单项撤回事件按位联动（8/16/32/64/128/256）、旧 grant 只读提示。
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("Consent 扩展位与单项撤回联动")
class ConsentScopeExtensionTest {

    private static final String T = "990029";
    private static final String OTHER = "990028";
    private static final long CHILD = 9900290001L;
    private static final long CONSENT = 9900290101L;
    private static final long SCREEN = 9900290201L;
    private static final long VIDEO_JOB = 9900290202L;
    private static final long ASSIST = 9900290203L;
    private static final long RX = 9900290204L;
    private static final long SESSION = 9900290205L;
    private static final long HOME_TASK = 9900290206L;
    private static final long CLASSROOM = 9900290207L;
    private static final long SHARE_GRANT = 9900290208L;
    private static final long EVAL_REF = 9900290209L;
    private static final long LEGACY_GRANT = 9900290210L;

    @Autowired
    private ConsentGuard consentGuard;

    @Autowired
    private IFocusDataGrantService dataGrantService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_screen_video_job where id = ?", VIDEO_JOB);
        jdbcTemplate.update("delete from focus_screen_record where id = ?", SCREEN);
        jdbcTemplate.update("delete from focus_assist_exam where id = ?", ASSIST);
        jdbcTemplate.update("delete from focus_dtx_session where id = ?", SESSION);
        jdbcTemplate.update("delete from focus_dtx_prescription where id = ?", RX);
        jdbcTemplate.update("delete from focus_home_task where id = ?", HOME_TASK);
        jdbcTemplate.update("delete from focus_classroom_observation where id = ?", CLASSROOM);
        jdbcTemplate.update("delete from focus_eval_reference where id = ?", EVAL_REF);
        jdbcTemplate.update("delete from focus_data_share_grant where id = ?", SHARE_GRANT);
        jdbcTemplate.update("delete from focus_data_grant where id = ?", LEGACY_GRANT);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_child where tenant_id = ?", T);
    }

    private void seedChildAndConsent(int scope) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T29-1', '同意扩展测试儿童', '1', '2018-01-01', '1', '1', '0', '1', '0', now())",
            CHILD, T);
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, "
                + "scope, signer_name, sign_type, sign_time, expire_date, status, del_flag, create_time) "
                + "values (?, ?, 'CT-T29-0001', ?, '1', ?, '监护人', '1', now(), ?, '1', '0', now())",
            CONSENT, T, CHILD, scope, LocalDate.now().plusDays(30));
    }

    private void seedLinkageRows() {
        jdbcTemplate.update("insert into focus_screen_record (id, tenant_id, screen_no, child_id, guardian_user_id, "
            + "consent_id, status, del_flag) values (?, ?, 'SCR-T29-1', ?, 1, ?, '0', '0')",
            SCREEN, T, CHILD, CONSENT);
        jdbcTemplate.update("insert into focus_screen_video_job (id, tenant_id, job_id, screen_id, bucket, "
            + "object_key_enc, upload_status, store_status) values (?, ?, 'job-t29-1', ?, 'bucket-test', "
            + "'enc-key-t29', '1', '1')", VIDEO_JOB, T, SCREEN);
        jdbcTemplate.update("insert into focus_assist_exam (id, tenant_id, exam_no, child_id, assessment_id, "
            + "exam_type, initiator_id, exam_date, consent_id, status) values (?, ?, 'AE-T29-1', ?, 1, '1', 1, "
            + "curdate(), ?, '1')", ASSIST, T, CHILD, CONSENT);
        jdbcTemplate.update("insert into focus_dtx_prescription (id, tenant_id, rx_no, child_id, iep_plan_id, "
            + "iep_version, goal_ids_json, cycle_start, cycle_end, prescriber_id, status) values (?, ?, 'RX-T29-1', "
            + "?, 1, 1, '[1]', curdate(), date_add(curdate(), interval 30 day), 1, '1')", RX, T, CHILD);
        jdbcTemplate.update("insert into focus_dtx_session (id, tenant_id, session_id, rx_id, child_id, scene_id, "
            + "scene_version, started_at, duration_limit_snapshot) values (?, ?, 'session-t29-1', ?, ?, 1, 'v1', "
            + "now(), 15)", SESSION, T, RX, CHILD);
        jdbcTemplate.update("insert into focus_home_task (id, tenant_id, task_no, child_id, issuer_id, title, status) "
            + "values (?, ?, 'HT-T29-1', ?, 1, 'T29 家庭任务', '0')", HOME_TASK, T, CHILD);
        jdbcTemplate.update("insert into focus_classroom_observation (id, tenant_id, obs_no, child_id, "
                + "school_tenant_id, observer_id, scene, score_attention, score_emotion, score_peer, score_task, "
                + "score_rule, observed_at, mode, status, sync_key) values (?, ?, 'CO-T29-1', ?, ?, 1, '1', 3, 3, 3, "
                + "3, 3, now(), '1', '0', 'sync-t29-1')", CLASSROOM, T, CHILD, OTHER);
        jdbcTemplate.update("insert into focus_data_share_grant (id, tenant_id, grant_no, child_id, from_tenant_id, "
                + "to_tenant_id, scopes_json, share_days, start_time, expire_at, purpose, status, parent_guardian_id, "
                + "receiver_confirmed_by, receiver_confirmed_at, renew_count, del_flag, create_time) "
                + "values (?, '000000', 'SG-T29-0001', ?, ?, ?, '[\"1\",\"3\"]', 10, now(), "
                + "date_add(now(), interval 10 day), 'T29 联动测试', '1', 0, 0, now(), 0, '0', now())",
            SHARE_GRANT, CHILD, T, OTHER);
        jdbcTemplate.update("insert into focus_eval_reference (id, tenant_id, ref_no, grant_id, source_tenant_id, "
                + "to_tenant_id, source_assessment_id, referenced_at, purpose, is_reassessment, status, del_flag, "
                + "create_time) values (?, '000000', 'ER-T29-0001', ?, ?, ?, 1, now(), 'T29 联动测试', '0', '1', "
                + "'0', now())", EVAL_REF, SHARE_GRANT, T, OTHER);
        jdbcTemplate.update("insert into focus_data_grant (id, grant_no, child_id, from_tenant_id, to_tenant_id, "
                + "scopes, start_time, expire_time, status, del_flag, create_time) values (?, 'GR-T29-0001', ?, ?, ?, "
                + "15, now(), date_add(now(), interval 10 day), '1', '0', now())", LEGACY_GRANT, CHILD, T, OTHER);
    }

    private String str(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, String.class, args);
    }

    @Test
    @DisplayName("10 类同意位（1–512）掩码拆分、合法性判断与 ConsentGuard 逐位校验")
    void tenScopeBitsGuard() {
        assertTrue(ConsentScopes.isValidMask(FocusConstants.CONSENT_SCOPE_ALL));
        assertEquals(1023, FocusConstants.CONSENT_SCOPE_ALL);
        assertFalse(ConsentScopes.isValidMask(0));
        assertFalse(ConsentScopes.isValidMask(1024));
        assertEquals(10, ConsentScopes.bits(FocusConstants.CONSENT_SCOPE_ALL).size());
        assertEquals(10, ConsentScopes.labels(FocusConstants.CONSENT_SCOPE_ALL).size());
        assertTrue(ConsentScopes.labels(FocusConstants.CONSENT_SCOPE_ALL).contains("筛查视频"));
        assertTrue(ConsentScopes.labels(FocusConstants.CONSENT_SCOPE_ALL).contains("远程督导"));

        seedChildAndConsent(FocusConstants.CONSENT_SCOPE_ALL);
        int[] bits = {1, 2, 4, 8, 16, 32, 64, 128, 256, 512};
        for (int bit : bits) {
            FocusConsentRecord hit = TenantHelper.dynamic(T, () -> consentGuard.check(CHILD, bit));
            assertNotNull(hit, "bit " + bit + " 应通过校验");
            assertEquals(1023, hit.getScope());
        }
        ServiceException missing = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> consentGuard.check(CHILD, 1024)));
        assertEquals(40302, missing.getCode());
    }

    @Test
    @DisplayName("单项撤回事件按位联动：删视频/作废检查/中止数疗/关任务/停课堂快评/撤销共享授权并失效引用")
    void scopeWithdrawnLinkage() {
        seedChildAndConsent(FocusConstants.CONSENT_SCOPE_ALL);
        seedLinkageRows();

        int[] bits = {8, 16, 32, 64, 128, 256};
        for (int bit : bits) {
            TenantHelper.dynamic(T, () ->
                eventPublisher.publishEvent(new ConsentScopeWithdrawnEvent(T, CHILD, CONSENT, bit)));
        }

        // 8 筛查视频：作废筛查 + 标记视频删除 + 存储任务已删除
        assertEquals("4", str("select status from focus_screen_record where id = ?", SCREEN));
        assertEquals("4", str("select video_delete_reason from focus_screen_record where id = ?", SCREEN));
        assertNotNull(jdbcTemplate.queryForObject(
            "select video_deleted_at from focus_screen_record where id = ?", Object.class, SCREEN));
        assertEquals("2", str("select store_status from focus_screen_video_job where id = ?", VIDEO_JOB));
        assertEquals("4", str("select delete_reason from focus_screen_video_job where id = ?", VIDEO_JOB));
        assertNotNull(jdbcTemplate.queryForObject(
            "select deleted_at from focus_screen_video_job where id = ?", Object.class, VIDEO_JOB));
        // 16 辅助检查：在途检查单作废
        assertEquals("4", str("select status from focus_assist_exam where id = ?", ASSIST));
        // 32 数字疗法：场次中止、处方停用
        assertEquals("3", str("select end_reason from focus_dtx_session where id = ?", SESSION));
        assertNotNull(jdbcTemplate.queryForObject(
            "select ended_at from focus_dtx_session where id = ?", Object.class, SESSION));
        assertEquals("3", str("select status from focus_dtx_prescription where id = ?", RX));
        assertTrue(str("select stop_reason from focus_dtx_prescription where id = ?", RX).contains("撤回"));
        // 64 家庭任务：未完成任务关闭
        assertEquals("4", str("select status from focus_home_task where id = ?", HOME_TASK));
        // 128 课堂快评：待处理记录停止接收
        assertEquals("2", str("select status from focus_classroom_observation where id = ?", CLASSROOM));
        assertTrue(str("select review_comment from focus_classroom_observation where id = ?", CLASSROOM).contains("撤回"));
        // 256 跨机构共享升级：共享授权失效、评估引用失效、旧授权同步撤销
        assertEquals("2", str("select status from focus_data_share_grant where id = ?", SHARE_GRANT));
        assertTrue(str("select revoke_reason from focus_data_share_grant where id = ?", SHARE_GRANT).contains("撤回"));
        assertEquals("2", str("select status from focus_eval_reference where id = ?", EVAL_REF));
        assertEquals("2", str("select status from focus_data_grant where id = ?", LEGACY_GRANT));

        Integer audits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'consent' "
                + "and action = 'withdraw_scope_linkage' and obj_id = ? and result = '1'",
            Integer.class, T, String.valueOf(CONSENT));
        assertEquals(6, audits);
        Integer bit8Audit = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and action = 'withdraw_scope_linkage' "
                + "and obj_id = ? and replace(after_json, ' ', '') like '%\"scopeBit\":8%'",
            Integer.class, T, String.valueOf(CONSENT));
        assertEquals(1, bit8Audit);
    }

    @Test
    @DisplayName("旧 v1.0 跨机构授权只读兼容：create / revoke 返回迁移提示")
    void legacyGrantReadOnly() {
        ServiceException createEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> dataGrantService.create(new FocusDataGrantCreateBo())));
        assertTrue(createEx.getMessage().contains("已只读"));
        assertTrue(createEx.getMessage().contains("2.0 共享授权"));

        ServiceException revokeEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> dataGrantService.revoke(LEGACY_GRANT, new FocusDataGrantRevokeBo())));
        assertTrue(revokeEx.getMessage().contains("已只读"));
    }
}
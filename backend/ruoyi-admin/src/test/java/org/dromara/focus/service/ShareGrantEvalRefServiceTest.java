package org.dromara.focus.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.bo.FocusEvalRefCreateBo;
import org.dromara.focus.domain.bo.FocusEvalRefReassessmentBo;
import org.dromara.focus.domain.bo.FocusShareGrantActionBo;
import org.dromara.focus.domain.vo.FocusEvalReassessmentVo;
import org.dromara.focus.domain.vo.FocusEvalReferenceVo;
import org.dromara.focus.domain.vo.FocusShareGrantVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T28 共享授权与评估复用：续期跨度 / 撤回失效 / 到期任务幂等 / 不可变快照 / 复评新建评估（AC-64、AC-69）。
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("ShareGrant + EvalRef 共享授权与评估复用")
class ShareGrantEvalRefServiceTest {

    private static final String MASTER = "000000";
    private static final String FROM = "919652";
    private static final String TO = "196016";

    @Autowired
    private IFocusShareGrantService shareGrantService;

    @Autowired
    private IFocusEvalRefService evalRefService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> grantIds = new ArrayList<>();
    private final List<Long> refIds = new ArrayList<>();
    private final List<Long> assessmentIds = new ArrayList<>();
    private final List<String> auditObjIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long refId : refIds) {
            jdbcTemplate.update("delete from focus_data_access_log where grant_id in (select grant_id from focus_eval_reference where id = ?)", refId);
            jdbcTemplate.update("delete from focus_eval_reference where id = ?", refId);
        }
        for (Long gid : grantIds) {
            jdbcTemplate.update("delete from focus_data_access_log where grant_id = ?", gid);
            jdbcTemplate.update("delete from focus_eval_reference where grant_id = ?", gid);
            jdbcTemplate.update("delete from focus_data_share_grant where id = ?", gid);
            jdbcTemplate.update("delete from focus_audit_log where module = 'shareGrant' and obj_id = ?", String.valueOf(gid));
        }
        for (Long aid : assessmentIds) {
            jdbcTemplate.update("delete from focus_assessment where id = ?", aid);
        }
        for (String objId : auditObjIds) {
            jdbcTemplate.update("delete from focus_audit_log where module = 'evalRef' and obj_id = ?", objId);
        }
        grantIds.clear();
        refIds.clear();
        assessmentIds.clear();
        auditObjIds.clear();
    }

    private Long insertGrant(String status, int shareDays, Timestamp start, Timestamp expire,
                             String scopes, Long childId, String confirmFlag) {
        long id = IdWorker.getId();
        grantIds.add(id);
        jdbcTemplate.update(
            "insert into focus_data_share_grant (id, tenant_id, grant_no, child_id, from_tenant_id, to_tenant_id, "
                + "scopes_json, share_days, start_time, expire_at, purpose, status, parent_guardian_id, "
                + "receiver_confirmed_by, receiver_confirmed_at, renew_count, del_flag, create_time, update_time) "
                + "values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,'0',?,?)",
            id, MASTER, "SG-TEST-" + id % 1000000, childId, FROM, TO, scopes, shareDays, start, expire,
            "JUnit T28", status, 90001L,
            "1".equals(confirmFlag) ? 90002L : null,
            "1".equals(confirmFlag) ? new Timestamp(System.currentTimeMillis()) : null,
            start, start);
        return id;
    }

    private Long insertAssessment(String tenant, Long childId, String status) {
        long id = IdWorker.getId();
        assessmentIds.add(id);
        Timestamp now = new Timestamp(System.currentTimeMillis());
        jdbcTemplate.update(
            "insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, assessor_id, "
                + "status, framework_version, data_source, total_score, is_reassessment, del_flag, create_time, update_time) "
                + "values (?,?,?,?, '1', ?, 1, ?, 'v1', '1', 66.60, '0', '0', ?, ?)",
            id, tenant, "AS-T28-" + id % 1000000, childId, new java.sql.Date(now.getTime()), status, now, now);
        return id;
    }

    @Test
    @DisplayName("到期任务：有效且过期 -> 3 已过期，关联评估引用失效并写审计，重复执行幂等")
    void expireOverdueInvalidatesEvalRefIdempotent() {
        Long childId = 888001L;
        Timestamp past = Timestamp.from(Instant.now().minus(2, ChronoUnit.HOURS));
        Timestamp start = Timestamp.from(Instant.now().minus(10, ChronoUnit.DAYS));
        Long gid = insertGrant("1", 5, start, past, "[\"1\",\"3\"]", childId, "1");
        Long refId = IdWorker.getId();
        refIds.add(refId);
        jdbcTemplate.update(
            "insert into focus_eval_reference (id, tenant_id, ref_no, grant_id, source_tenant_id, to_tenant_id, "
                + "source_assessment_id, source_assessment_no, referenced_at, purpose, is_reassessment, status, del_flag, create_time) "
                + "values (?,?,?,?,?,?,?,?,?,?, '0', '1', '0', ?)",
            refId, MASTER, "ER-TEST-" + refId % 1000000, gid, FROM, TO, 123456L, "AS-OLD", past, "到期失效测试", past);

        int n = shareGrantService.expireOverdue();
        assertTrue(n >= 1, "至少处理本测试授权 1 条");

        String gStatus = jdbcTemplate.queryForObject("select status from focus_data_share_grant where id = ?", String.class, gid);
        String rStatus = jdbcTemplate.queryForObject("select status from focus_eval_reference where id = ?", String.class, refId);
        assertEquals("3", gStatus);
        assertEquals("2", rStatus, "授权过期后关联评估引用应自动失效");
        Integer audits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where module = 'shareGrant' and action = 'expire' and obj_id = ?",
            Integer.class, String.valueOf(gid));
        assertEquals(1, audits);

        shareGrantService.expireOverdue();
        Integer auditsAgain = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where module = 'shareGrant' and action = 'expire' and obj_id = ?",
            Integer.class, String.valueOf(gid));
        assertEquals(1, auditsAgain, "重复执行不得重复写审计");
    }

    @Test
    @DisplayName("续期总跨度 ≤ 30 天；撤回原因必填且立即失效评估引用；跨租户守卫")
    void renewSpanAndRevokeGuards() {
        Long childId = 888002L;
        Timestamp now = new Timestamp(System.currentTimeMillis());
        Timestamp start = new Timestamp(now.getTime() - 1000);
        Timestamp expire = Timestamp.from(Instant.now().plus(20, ChronoUnit.DAYS));
        Long gid = insertGrant("1", 20, start, expire, "[\"1\",\"3\"]", childId, "1");
        Long refId = IdWorker.getId();
        refIds.add(refId);
        jdbcTemplate.update(
            "insert into focus_eval_reference (id, tenant_id, ref_no, grant_id, source_tenant_id, to_tenant_id, "
                + "source_assessment_id, source_assessment_no, referenced_at, purpose, is_reassessment, status, del_flag, create_time) "
                + "values (?,?,?,?,?,?,?,?,?,?, '0', '1', '0', ?)",
            refId, MASTER, "ER-TEST-" + refId % 1000000, gid, FROM, TO, 223456L, "AS-OLD2", now, "撤回失效测试", now);

        // 接收方不能续期
        FocusShareGrantActionBo renewBo = new FocusShareGrantActionBo();
        renewBo.setAdditionalDays(5);
        ServiceException toRenew = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TO, () -> shareGrantService.renew(gid, renewBo)));
        assertEquals(403, toRenew.getCode());

        // 授权方续期 5 天（总跨度 25 天）
        FocusShareGrantVo renewed = TenantHelper.dynamic(FROM, () -> shareGrantService.renew(gid, renewBo));
        assertEquals(1, renewed.getRenewCount());
        assertTrue(renewed.getExpireAt().after(expire), "到期时间应顺延");

        // 再续 10 天 -> 总跨度 35 天，拒绝
        renewBo.setAdditionalDays(10);
        ServiceException overSpan = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(FROM, () -> shareGrantService.renew(gid, renewBo)));
        assertEquals(400, overSpan.getCode());

        // 撤回原因必填
        FocusShareGrantActionBo blankReason = new FocusShareGrantActionBo();
        blankReason.setReason("   ");
        ServiceException noReason = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(FROM, () -> shareGrantService.revoke(gid, blankReason)));
        assertEquals(400, noReason.getCode());

        // 无关租户不可查看
        ServiceException otherView = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic("880227", () -> shareGrantService.queryDetail(gid)));
        assertEquals(403, otherView.getCode());

        // 授权方撤回 -> 状态 2，引用失效，审计 + 事件日志
        FocusShareGrantActionBo revokeBo = new FocusShareGrantActionBo();
        revokeBo.setReason("家长撤回共享");
        FocusShareGrantVo revoked = TenantHelper.dynamic(FROM, () -> shareGrantService.revoke(gid, revokeBo));
        assertEquals("2", revoked.getStatus());
        assertEquals("家长撤回共享", revoked.getRevokeReason());
        String refStatus = jdbcTemplate.queryForObject("select status from focus_eval_reference where id = ?", String.class, refId);
        assertEquals("2", refStatus, "撤回后关联评估引用应失效");
        Integer revokeAudits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where module = 'shareGrant' and action = 'revoke' and obj_id = ?",
            Integer.class, String.valueOf(gid));
        assertEquals(1, revokeAudits);

        ServiceException again = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(FROM, () -> shareGrantService.revoke(gid, revokeBo)));
        assertEquals(400, again.getCode());
    }

    @Test
    @DisplayName("评估复用不可变快照 + 跨租户守卫 + 复评在接收租户新建 is_reassessment=1 评估")
    void evalRefSnapshotAndReassessment() {
        Long childId = 888003L;
        Timestamp now = new Timestamp(System.currentTimeMillis());
        Timestamp expire = Timestamp.from(Instant.now().plus(10, ChronoUnit.DAYS));
        // 未确认接收的授权不可引用
        Long gidPending = insertGrant("1", 10, now, expire, "[\"1\",\"2\",\"3\"]", childId, "0");
        Long completedAssessment = insertAssessment(FROM, childId, "3");
        Long draftAssessment = insertAssessment(FROM, childId, "0");

        FocusEvalRefCreateBo create = new FocusEvalRefCreateBo();
        create.setGrantId(gidPending);
        create.setSourceAssessmentId(completedAssessment);
        create.setPurpose("未确认授权引用应被拒");
        ServiceException pending = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TO, () -> evalRefService.add(create)));
        assertEquals(400, pending.getCode());

        // 已确认、范围含评估的授权
        Long gid = insertGrant("1", 10, now, expire, "[\"1\",\"2\",\"3\"]", childId, "1");
        create.setGrantId(gid);

        // 来源机构（非接收机构）不可引用
        ServiceException fromAdd = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(FROM, () -> evalRefService.add(create)));
        assertEquals(403, fromAdd.getCode());

        // 未完成评估不可引用
        create.setSourceAssessmentId(draftAssessment);
        ServiceException draft = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TO, () -> evalRefService.add(create)));
        assertEquals(400, draft.getCode());

        // 正常引用生成不可变快照
        create.setSourceAssessmentId(completedAssessment);
        FocusEvalReferenceVo ref = TenantHelper.dynamic(TO, () -> evalRefService.add(create));
        refIds.add(ref.getId());
        auditObjIds.add(String.valueOf(ref.getId()));
        assertNotNull(ref.getRefNo());
        assertTrue(ref.getRefNo().startsWith("ER-"));
        assertEquals("1", ref.getStatus());
        assertEquals("0", ref.getIsReassessment());
        assertNotNull(ref.getSourceScoresJson());
        assertTrue(ref.getSourceScoresJson().contains("immutable_snapshot"));
        Integer logsAfterAdd = jdbcTemplate.queryForObject(
            "select count(*) from focus_data_access_log where grant_id = ? and scope_key = '3'", Integer.class, gid);
        assertEquals(1, logsAfterAdd, "引用评估应记访问日志");

        // 来源机构不可发起复评
        FocusEvalRefReassessmentBo reassessBo = new FocusEvalRefReassessmentBo();
        reassessBo.setPurpose("越权复评");
        ServiceException fromReassess = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(FROM, () -> evalRefService.reassessment(ref.getId(), reassessBo)));
        assertEquals(403, fromReassess.getCode());

        // 接收机构发起复评 -> 在接收租户新建 is_reassessment=1 评估
        reassessBo.setPurpose("3 个月后复评");
        FocusEvalReassessmentVo result = TenantHelper.dynamic(TO, () -> evalRefService.reassessment(ref.getId(), reassessBo));
        assertNotNull(result.getNewAssessmentId());
        assertNotNull(result.getNewAssessmentNo());
        assertTrue(result.getNewAssessmentNo().startsWith("AS-"));
        assessmentIds.add(result.getNewAssessmentId());
        assertEquals("1", result.getIsReassessment());
        assertEquals(result.getNewAssessmentId(), result.getNewAssessmentId());

        String dbTenant = jdbcTemplate.queryForObject(
            "select tenant_id from focus_assessment where id = ?", String.class, result.getNewAssessmentId());
        String dbReassess = jdbcTemplate.queryForObject(
            "select is_reassessment from focus_assessment where id = ?", String.class, result.getNewAssessmentId());
        Long dbSourceRef = jdbcTemplate.queryForObject(
            "select source_eval_ref_id from focus_assessment where id = ?", Long.class, result.getNewAssessmentId());
        assertEquals(TO, dbTenant, "复评评估应建在接收机构租户下");
        assertEquals("1", dbReassess);
        assertEquals(ref.getId(), dbSourceRef);

        Long dbNewAssessmentId = jdbcTemplate.queryForObject(
            "select new_assessment_id from focus_eval_reference where id = ?", Long.class, ref.getId());
        assertEquals(result.getNewAssessmentId(), dbNewAssessmentId);

        // 撤回后引用失效，复评被拒
        FocusShareGrantActionBo revokeBo = new FocusShareGrantActionBo();
        revokeBo.setReason("测试撤回");
        TenantHelper.dynamic(FROM, () -> shareGrantService.revoke(gid, revokeBo));
        ServiceException reassessAfterRevoke = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TO, () -> evalRefService.reassessment(ref.getId(), reassessBo)));
        assertEquals(400, reassessAfterRevoke.getCode());
        assertTrue(MASTER.length() == 6);
    }
}

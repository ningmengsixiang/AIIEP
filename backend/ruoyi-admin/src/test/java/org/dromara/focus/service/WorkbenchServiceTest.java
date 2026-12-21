package org.dromara.focus.service;

import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusWorkbenchCardVo;
import org.dromara.focus.domain.vo.FocusWorkbenchSummaryVo;
import org.dromara.system.service.ISysConfigService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 角色工作台聚合服务验证（T09 / F1.7 / AC-15 / AC-25）。
 *
 * <p>使用独立测试租户 990031，通过 mock 数据范围与参数服务，覆盖：
 * 卡片总数与每卡最多 8 条、AC-15 计划 14 天内到期「待复评」卡片与直达路径、
 * AC-25 定点协议 30 天内到期 / 已过期 / 正常三态、跨机构授权到期提醒、
 * 非管理员按负责儿童范围过滤。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("WorkbenchService 角色工作台聚合")
class WorkbenchServiceTest {

    private static final String TENANT = "990031";
    private static final String OTHER_TENANT = "990032";
    private static final long CHILD_A = 9900310001L;
    private static final long CHILD_B = 9900310002L;
    private static final long PLAN_REVIEW = 9900312001L;
    private static final long PLAN_SIGN = 9900312002L;
    private static final long PLAN_DUE_A = 9900312003L;
    private static final long PLAN_DUE_B = 9900312004L;
    private static final long PLAN_FAR = 9900312005L;
    private static final long REPORT = 9900313001L;
    private static final long STAGE_REVIEW = 9900314001L;
    private static final long CONSENT_A = 9900315001L;
    private static final long CONSENT_B = 9900315002L;
    private static final long ORG = 9900316001L;
    private static final long GRANT_SOON = 9900317001L;
    private static final long GRANT_EXPIRED = 9900317002L;

    @Autowired
    private IFocusWorkbenchService workbenchService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private ChildScopeService childScopeService;

    @MockitoBean
    private ISysConfigService sysConfigService;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_consent_record where tenant_id = ?", TENANT);
        jdbcTemplate.update("delete from focus_assessment where tenant_id = ?", TENANT);
        jdbcTemplate.update("delete from focus_report where tenant_id = ?", TENANT);
        jdbcTemplate.update("delete from focus_stage_review where tenant_id = ?", TENANT);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id = ?", TENANT);
        jdbcTemplate.update("delete from focus_org_profile where tenant_id = ?", TENANT);
        jdbcTemplate.update("delete from focus_data_grant where from_tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_child where tenant_id = ?", TENANT);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
    }

    @BeforeEach
    void stubs() {
        when(childScopeService.isAdmin()).thenReturn(true);
        when(childScopeService.listVisibleChildIds()).thenReturn(null);
        when(sysConfigService.selectConfigByKey(anyString())).thenReturn(null);
    }

    private void seed() {
        LocalDate today = LocalDate.now();
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-W9-A', '工作台儿童A', '1', '2018-01-01', '1', '1', '0', '1', '0', now())",
            CHILD_A, TENANT);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-W9-B', '工作台儿童B', '1', '2019-01-01', '1', '1', '0', '1', '0', now())",
            CHILD_B, TENANT);
        for (int i = 0; i < 9; i++) {
            jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, "
                    + "assess_date, assessor_id, status, framework_version, total_score, dim_scores_json, data_source, "
                    + "del_flag, create_time) values (?, ?, ?, ?, '1', ?, 1, '2', 'fwk-v1', 60.00, '{}', '1', '0', now())",
                9900311000L + i, TENANT, "AS-W9-" + i, CHILD_A, Date.valueOf(today.minusDays(i)));
        }
        insertPlan(PLAN_REVIEW, "PL-W9-REVIEW", CHILD_A, "1", "1", today.plusDays(20));
        insertPlan(PLAN_SIGN, "PL-W9-SIGN", CHILD_A, "1", "2", today.plusDays(25));
        insertPlan(PLAN_DUE_A, "PL-W9-DUE-A", CHILD_A, "1", "4", today.plusDays(10));
        insertPlan(PLAN_DUE_B, "PL-W9-DUE-B", CHILD_B, "2", "5", today.plusDays(3));
        insertPlan(PLAN_FAR, "PL-W9-FAR", CHILD_A, "1", "3", today.plusDays(30));
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, report_type, plan_version, "
                + "period_start, period_end, status, ai_flag, export_count, del_flag, create_time) "
                + "values (?, ?, 'RP-W9-0001', ?, '1', 1, ?, ?, '1', '0', 0, '0', now())",
            REPORT, TENANT, CHILD_A, Date.valueOf(today.minusDays(30)), Date.valueOf(today));
        jdbcTemplate.update("insert into focus_stage_review (id, tenant_id, review_no, plan_id, plan_version, child_id, "
                + "review_date, status, del_flag, create_time) values (?, ?, 'SM-W9-0001', ?, 1, ?, ?, '0', '0', now())",
            STAGE_REVIEW, TENANT, PLAN_DUE_A, CHILD_A, Date.valueOf(today));
        insertConsent(CONSENT_A, "CT-W9-A", CHILD_A, today.plusDays(5));
        insertConsent(CONSENT_B, "CT-W9-B", CHILD_B, today.plusDays(8));
        jdbcTemplate.update("insert into focus_org_profile (id, tenant_id, org_name, org_type, agreement_no, "
                + "agreement_end, init_status, del_flag, create_time) values (?, ?, '工作台测试机构', '1', 'AG-W9-001', ?, "
                + "'1', '0', now())", ORG, TENANT, Date.valueOf(today.plusDays(10)));
        jdbcTemplate.update("insert into focus_data_grant (id, grant_no, child_id, from_tenant_id, to_tenant_id, scopes, "
                + "start_time, expire_time, status, del_flag, create_time) values (?, 'GR-W9-SOON', ?, ?, ?, 3, "
                + "date_sub(now(), interval 1 day), date_add(now(), interval 3 day), '1', '0', now())",
            GRANT_SOON, CHILD_A, TENANT, OTHER_TENANT);
        jdbcTemplate.update("insert into focus_data_grant (id, grant_no, child_id, from_tenant_id, to_tenant_id, scopes, "
                + "start_time, expire_time, status, del_flag, create_time) values (?, 'GR-W9-EXP', ?, ?, ?, 1, "
                + "date_sub(now(), interval 10 day), date_sub(now(), interval 1 hour), '1', '0', now())",
            GRANT_EXPIRED, CHILD_A, TENANT, OTHER_TENANT);
    }

    private void insertPlan(long id, String planNo, long childId, String planType, String status, LocalDate cycleEnd) {
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
                + "is_current, cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, 1, '1', ?, ?, ?, 9900311000, '生成工作台测试计划', '0', now())",
            id, TENANT, planNo, childId, planType, Date.valueOf(cycleEnd.minusDays(90)),
            Date.valueOf(cycleEnd), status);
    }

    private void insertConsent(long id, String consentNo, long childId, LocalDate expire) {
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, "
                + "signer_name, sign_type, sign_time, expire_date, status, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', 3, '监护人', '1', now(), ?, '1', '0', now())",
            id, TENANT, consentNo, childId, Date.valueOf(expire));
    }

    private FocusWorkbenchCardVo card(FocusWorkbenchSummaryVo summary, String key) {
        return summary.getCards().stream().filter(c -> key.equals(c.getKey())).findFirst().orElse(null);
    }

    @Test
    @DisplayName("管理员：聚合全部卡片；每卡≤8条+总数；AC-15 待复评卡片可直达；授权与同意到期提醒")
    void adminSummary() {
        seed();
        FocusWorkbenchSummaryVo summary = TenantHelper.dynamic(TENANT, () -> workbenchService.summary());
        assertTrue(summary.getAdmin());
        assertNotNull(summary.getCards());
        assertEquals(9, summary.getCards().size());

        FocusWorkbenchCardVo assessment = card(summary, "assessmentReview");
        assertNotNull(assessment);
        assertEquals(9, assessment.getTotal());
        assertEquals(8, assessment.getItems().size());
        assertEquals("待复核", assessment.getGroup());
        assertTrue(assessment.getItems().get(0).getLinkPath().startsWith("/focus/assessment/detail?id="));

        FocusWorkbenchCardVo planReview = card(summary, "planReview");
        assertEquals(1, planReview.getTotal());
        assertEquals("待审议", planReview.getItems().get(0).getStatusText());
        assertEquals("/focus/plan/detail?id=" + PLAN_REVIEW, planReview.getItems().get(0).getLinkPath());

        FocusWorkbenchCardVo planSign = card(summary, "planSign");
        assertEquals(1, planSign.getTotal());
        assertEquals("待签字", planSign.getItems().get(0).getStatusText());

        FocusWorkbenchCardVo stageReview = card(summary, "stageReview");
        assertEquals(1, stageReview.getTotal());
        assertEquals("待评量", stageReview.getItems().get(0).getStatusText());
        assertTrue(stageReview.getItems().get(0).getLinkPath().contains("id=" + STAGE_REVIEW));

        FocusWorkbenchCardVo reportAudit = card(summary, "reportAudit");
        assertEquals(1, reportAudit.getTotal());
        assertEquals("待审核", reportAudit.getItems().get(0).getStatusText());
        assertEquals("/focus/report/detail?id=" + REPORT, reportAudit.getItems().get(0).getLinkPath());

        FocusWorkbenchCardVo consentDue = card(summary, "consentDue");
        assertEquals(2, consentDue.getTotal());
        assertEquals(2, consentDue.getItems().size());
        assertTrue(consentDue.getViewAllPath().contains("expireSoon=30"));

        FocusWorkbenchCardVo planDue = card(summary, "planDue");
        assertEquals("待复评", planDue.getTitle());
        assertEquals("到期提醒", planDue.getGroup());
        assertEquals(14, planDue.getRemindDays());
        assertEquals(2, planDue.getTotal());
        assertEquals(2, planDue.getItems().size());
        assertTrue(planDue.getItems().stream().anyMatch(i -> "PL-W9-DUE-B".equals(i.getTitle())));
        assertTrue(planDue.getItems().stream().anyMatch(i ->
            ("/focus/plan/detail?id=" + PLAN_DUE_A).equals(i.getLinkPath())));
        assertTrue(planDue.getItems().stream().anyMatch(i -> "剩余 3 天".equals(i.getStatusText())));

        FocusWorkbenchCardVo agreement = card(summary, "agreementDue");
        assertEquals(1, agreement.getTotal());
        assertEquals("dueSoon", agreement.getState());
        assertEquals("即将到期", agreement.getStatusText());
        assertEquals("剩余 10 天", agreement.getItems().get(0).getStatusText());
        assertEquals("/focus/org", agreement.getItems().get(0).getLinkPath());

        FocusWorkbenchCardVo grant = card(summary, "grantDue");
        assertEquals(2, grant.getTotal());
        assertEquals(2, grant.getItems().size());
        assertEquals("expired", grant.getState());
        assertTrue(grant.getItems().stream().anyMatch(i -> "已过期".equals(i.getStatusText())));
        assertTrue(grant.getItems().stream().anyMatch(i -> "剩余 3 天".equals(i.getStatusText())));
    }

    @Test
    @DisplayName("AC-25：定点协议过期显示「已过期」；有效期超过 30 天不产生提醒")
    void agreementStates() {
        seed();
        LocalDate today = LocalDate.now();
        jdbcTemplate.update("update focus_org_profile set agreement_end = ? where id = ?",
            Date.valueOf(today.minusDays(2)), ORG);
        FocusWorkbenchSummaryVo expired = TenantHelper.dynamic(TENANT, () -> workbenchService.summary());
        FocusWorkbenchCardVo expiredCard = card(expired, "agreementDue");
        assertEquals("expired", expiredCard.getState());
        assertEquals("已过期", expiredCard.getStatusText());
        assertEquals("已过期", expiredCard.getItems().get(0).getStatusText());
        assertEquals(-2L, expiredCard.getItems().get(0).getDaysLeft());

        jdbcTemplate.update("update focus_org_profile set agreement_end = ? where id = ?",
            Date.valueOf(today.plusDays(60)), ORG);
        FocusWorkbenchSummaryVo normal = TenantHelper.dynamic(TENANT, () -> workbenchService.summary());
        FocusWorkbenchCardVo normalCard = card(normal, "agreementDue");
        assertEquals("normal", normalCard.getState());
        assertEquals(0, normalCard.getTotal());
        assertTrue(normalCard.getItems().isEmpty());
    }

    @Test
    @DisplayName("非管理员：仅返回负责儿童的提醒；待办卡片按角色权限（无菜单权限则不返回）")
    void scopedTeacherSummary() {
        seed();
        when(childScopeService.isAdmin()).thenReturn(false);
        when(childScopeService.listVisibleChildIds()).thenReturn(List.of(CHILD_B));
        FocusWorkbenchSummaryVo summary = TenantHelper.dynamic(TENANT, () -> workbenchService.summary());
        assertFalse(summary.getAdmin());
        assertNull(card(summary, "assessmentReview"));
        assertNull(card(summary, "planReview"));
        assertNull(card(summary, "reportAudit"));
        assertNull(card(summary, "planSign"));
        assertNull(card(summary, "stageReview"));
        assertEquals(4, summary.getCards().size());

        FocusWorkbenchCardVo consentDue = card(summary, "consentDue");
        assertEquals(1, consentDue.getTotal());
        assertEquals("工作台儿童B", consentDue.getItems().get(0).getChildName());

        FocusWorkbenchCardVo planDue = card(summary, "planDue");
        assertEquals(1, planDue.getTotal());
        assertEquals("PL-W9-DUE-B", planDue.getItems().get(0).getTitle());

        assertEquals(1, card(summary, "agreementDue").getTotal());
        assertEquals(2, card(summary, "grantDue").getTotal());
    }
}
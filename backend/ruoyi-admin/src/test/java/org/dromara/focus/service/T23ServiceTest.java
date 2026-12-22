package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.bo.FocusAiPlanSuggestBo;
import org.dromara.focus.domain.bo.FocusAiQaBo;
import org.dromara.focus.domain.bo.FocusAiReportSuggestBo;
import org.dromara.focus.domain.bo.FocusRescueAuditBo;
import org.dromara.focus.domain.bo.FocusRescueRecordBo;
import org.dromara.focus.domain.bo.FocusServiceLogBo;
import org.dromara.focus.domain.bo.FocusSettlementBo;
import org.dromara.focus.domain.vo.FocusAiConfigVo;
import org.dromara.focus.domain.vo.FocusAiLogVo;
import org.dromara.focus.domain.vo.FocusAiPlanSuggestVo;
import org.dromara.focus.domain.vo.FocusAiQaVo;
import org.dromara.focus.domain.vo.FocusAiReportSuggestVo;
import org.dromara.focus.domain.vo.FocusDashboardOrgVo;
import org.dromara.focus.domain.vo.FocusDashboardWorkloadVo;
import org.dromara.focus.domain.vo.FocusReportExportVo;
import org.dromara.focus.domain.vo.FocusReportTrendVo;
import org.dromara.focus.domain.vo.FocusRescueRecordVo;
import org.dromara.focus.domain.vo.FocusServiceLogVo;
import org.dromara.focus.domain.vo.FocusServiceSummaryVo;
import org.dromara.focus.domain.vo.FocusSettlementVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * 救助管理 / 数据看板 / AI 辅助留痕 / 家长端预留接口验证（T23 / F9 / F11 / F13 / F10.2）。
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("T23 Rescue / Dashboard / AI / Parent")
class T23ServiceTest {

    private static final String T = "990230";
    private static final String OTHER = "990231";
    private static final long ADMIN = 9902300001L;
    private static final long TEACHER_A = 9902300002L;
    private static final long TEACHER_B = 9902300003L;
    private static final long OTHER_ADMIN = 9902310001L;
    private static final long DEPT = 9902303001L;
    private static final long C1 = 9902301001L;
    private static final long C2 = 9902301002L;
    private static final long MEMBER_A = 9902302001L;
    private static final long MEMBER_B = 9902302002L;
    private static final long ASSESS = 9902304001L;
    private static final long PLAN = 9902305001L;
    private static final long REVIEW = 9902306001L;
    private static final long REPORT = 9902307001L;

    @Autowired
    private IFocusRescueService rescueService;

    @Autowired
    private IFocusServiceLogService serviceLogService;

    @Autowired
    private IFocusSettlementService settlementService;

    @Autowired
    private IFocusDashboardService dashboardService;

    @Autowired
    private IFocusAiService aiService;

    @Autowired
    private IFocusParentService parentService;

    @Autowired
    private IFocusReportService reportService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanup() {
        for (String tb : List.of("focus_service_log", "focus_settlement", "focus_rescue_record", "focus_ai_generation_log",
            "focus_report", "focus_stage_review", "focus_iep_plan", "focus_assessment", "focus_child_member",
            "focus_child", "focus_audit_log", "focus_org_profile")) {
            jdbcTemplate.update("delete from " + tb + " where tenant_id in (?, ?)", T, OTHER);
        }
        jdbcTemplate.update("delete from sys_config where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_user where tenant_id in (?, ?)", T, OTHER);
    }

    @BeforeEach
    void setUp() {
        cleanup();
        seed();
    }

    private void seed() {
        insertUser(ADMIN, T, "t23_admin", "机构管理员");
        insertUser(TEACHER_A, T, "t23_teacher_a", "教师甲");
        insertUser(TEACHER_B, T, "t23_teacher_b", "教师乙");
        insertUser(OTHER_ADMIN, OTHER, "t23_other_admin", "对照机构管理员");
        jdbcTemplate.update("insert into focus_org_profile (id, tenant_id, org_name, org_type, level_code, init_status, "
            + "del_flag, create_time) values (9902309001, ?, 'T23 测试机构', '1', '0', '1', '0', now())", T);
        jdbcTemplate.update("insert into sys_config (config_id, tenant_id, config_name, config_key, config_value, "
            + "config_type, create_time) values (9902309002, ?, 'AI 辅助机构级开关', 'focus.ai.enabled', 'false', 'Y', now())", T);

        insertChild(C1, T, "C-T23-01", "救助测试儿童");
        insertChild(C2, T, "C-T23-02", "未授权测试儿童");
        jdbcTemplate.update("insert into focus_child_member (id, tenant_id, child_id, user_id, member_role, is_primary, "
            + "del_flag, create_time) values (?, ?, ?, ?, '1', '1', '0', now())", MEMBER_A, T, C1, TEACHER_A);
        jdbcTemplate.update("insert into focus_child_member (id, tenant_id, child_id, user_id, member_role, is_primary, "
            + "del_flag, create_time) values (?, ?, ?, ?, '4', '0', '0', now())", MEMBER_B, T, C1, TEACHER_B);

        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, "
                + "assessor_id, status, dim_scores_json, total_score, data_source, del_flag, create_time) "
                + "values (?, ?, 'AS-T23-0001', ?, '1', ?, ?, '3', '{\"S-SC\":2.0,\"S-CO\":3.0}', 5.00, '1', '0', now())",
            ASSESS, T, C1, LocalDate.now(), TEACHER_A);
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, is_current, "
                + "cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, create_time) "
                + "values (?, ?, 'IEP-T23-001', ?, '1', 1, '1', ?, ?, '4', ?, 'T23 测试计划', '0', now())",
            PLAN, T, C1, LocalDate.now(), LocalDate.now().plusDays(90), ASSESS);
        jdbcTemplate.update("insert into focus_stage_review (id, tenant_id, review_no, plan_id, plan_version, child_id, "
                + "review_date, reviewer_id, status, overall_rate, comment, del_flag, create_time) "
                + "values (?, ?, 'SM-T23-001', ?, 1, ?, ?, ?, '2', 0.5, 'T23 阶段评量', '0', now())",
            REVIEW, T, PLAN, C1, LocalDate.now(), TEACHER_A);
        String snap = "{\"trend\":\"提高\",\"trendDetail\":{\"baseAvgRatio\":50,\"currentAvgRatio\":80,\"delta\":30},"
            + "\"dimensions\":[{\"dimensionCode\":\"S-SC\",\"dimensionName\":\"平衡与姿势控制\",\"baseRatio\":50,\"currentRatio\":80}],"
            + "\"goalAchievement\":[{\"goalDesc\":\"提升平衡能力\",\"achieveLevel\":\"1\",\"achieveLabel\":\"达成\"}],"
            + "\"training\":{\"sessions\":4,\"totalMinutes\":120}}";
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, period_start, period_end, report_type, "
                + "status, signed_by, signed_at, snapshot_json, ai_flag, export_count, del_flag, create_time) "
                + "values (?, ?, 'RP-T23-0001', ?, ?, ?, '1', '2', ?, now(), ?, '0', 0, '0', now())",
            REPORT, T, C1, LocalDate.now().minusDays(30), LocalDate.now(), TEACHER_A, snap);
    }

    @Test
    @DisplayName("Rescue → ServiceLog → Settlement 全链路状态流转")
    void rescueServiceSettlementFlow() {
        LocalDate today = LocalDate.now();
        FocusRescueRecordBo bo = rescueBo(C1, today.minusDays(10), today.plusDays(60));
        Long rescueId = asAdmin(() -> rescueService.add(bo));
        FocusRescueRecordVo r = asAdmin(() -> rescueService.queryById(rescueId));
        assertNotNull(r.getRescueNo());
        assertTrue(r.getRescueNo().startsWith("RS-"));
        assertEquals("1", r.getStatus());
        assertEquals("2", jdbcTemplate.queryForObject("select rescue_eligible from focus_child where id = ?", String.class, C1));
        assertEquals(Boolean.TRUE, r.getExpiring());
        assertNotNull(r.getDaysToExpiry());

        FocusRescueAuditBo rejectNoComment = new FocusRescueAuditBo();
        rejectNoComment.setPass(false);
        ServiceException ex400 = assertThrows(ServiceException.class, () -> asAdmin(() -> rescueService.audit(rescueId, rejectNoComment)));
        assertEquals(400, ex400.getCode());

        FocusRescueAuditBo reject = new FocusRescueAuditBo();
        reject.setPass(false);
        reject.setComment("材料不齐，退回补正");
        FocusRescueRecordVo rejected = asAdmin(() -> rescueService.audit(rescueId, reject));
        assertEquals("0", rejected.getStatus());
        assertEquals("2", jdbcTemplate.queryForObject("select rescue_eligible from focus_child where id = ?", String.class, C1));

        FocusRescueAuditBo pass = new FocusRescueAuditBo();
        pass.setPass(true);
        pass.setFilingNo("BA-T23-001");
        pass.setComment("审核通过");
        FocusRescueRecordVo passed = asAdmin(() -> rescueService.audit(rescueId, pass));
        assertEquals("2", passed.getStatus());
        assertEquals("BA-T23-001", passed.getFilingNo());
        assertEquals("1", jdbcTemplate.queryForObject("select rescue_eligible from focus_child where id = ?", String.class, C1));

        FocusServiceLogBo logBo = new FocusServiceLogBo();
        logBo.setRescueId(rescueId);
        logBo.setServiceDate(today);
        logBo.setServiceItem("一对一康复训练");
        logBo.setDurationMin(45);
        logBo.setRemark("T23 首次服务");
        Long logId = asAdmin(() -> serviceLogService.add(logBo));
        assertEquals("3", jdbcTemplate.queryForObject("select status from focus_rescue_record where id = ?", String.class, rescueId));

        FocusServiceLogBo badDuration = new FocusServiceLogBo();
        badDuration.setRescueId(rescueId);
        badDuration.setServiceDate(today);
        badDuration.setServiceItem("家校指导");
        badDuration.setDurationMin(0);
        ServiceException durationEx = assertThrows(ServiceException.class, () -> asAdmin(() -> serviceLogService.add(badDuration)));
        assertEquals(400, durationEx.getCode());

        FocusServiceLogBo future = new FocusServiceLogBo();
        future.setRescueId(rescueId);
        future.setServiceDate(today.plusDays(1));
        future.setServiceItem("家校指导");
        future.setDurationMin(30);
        ServiceException futureEx = assertThrows(ServiceException.class, () -> asAdmin(() -> serviceLogService.add(future)));
        assertEquals(400, futureEx.getCode());

        FocusServiceLogBo editBo = new FocusServiceLogBo();
        editBo.setId(logId);
        editBo.setRescueId(rescueId);
        editBo.setServiceDate(today);
        editBo.setServiceItem("一对一康复训练");
        editBo.setDurationMin(60);
        editBo.setRemark("T23 修改");
        asAdmin(() -> { serviceLogService.edit(editBo); return null; });

        FocusServiceSummaryVo summary = asAdmin(() -> serviceLogService.querySummary(rescueId, null));
        assertEquals(1, summary.getServiceCount());
        assertEquals(60, summary.getTotalMinutes());
        assertEquals(1, summary.getUnconfirmedCount());

        FocusServiceLogVo confirmed = asAdmin(() -> serviceLogService.confirm(logId));
        assertEquals("1", confirmed.getGuardianConfirmed());
        ServiceException confirmAgain = assertThrows(ServiceException.class, () -> asAdmin(() -> serviceLogService.confirm(logId)));
        assertEquals(40904, confirmAgain.getCode());
        ServiceException editConfirmed = assertThrows(ServiceException.class, () -> asAdmin(() -> { serviceLogService.edit(editBo); return null; }));
        assertEquals(40904, editConfirmed.getCode());

        String period = today.getYear() + String.format("%02d", today.getMonthValue());
        FocusSettlementBo stBo = new FocusSettlementBo();
        stBo.setRescueId(rescueId);
        stBo.setPeriod(period);
        stBo.setAmount(new BigDecimal("1200"));
        stBo.setRemark("T23 月度结算");
        Long stId = asAdmin(() -> settlementService.generate(stBo));
        FocusSettlementVo st = asAdmin(() -> settlementService.queryById(stId));
        assertTrue(st.getSettlementNo().startsWith("ST-"));
        assertEquals(1, st.getServiceCount());
        assertEquals(60, st.getTotalMinutes());
        assertEquals(0, new BigDecimal("1200").compareTo(st.getAmount()));
        assertEquals("0", st.getStatus());
        assertEquals(0, st.getUnconfirmedCount());
        assertEquals("4", jdbcTemplate.queryForObject("select status from focus_rescue_record where id = ?", String.class, rescueId));
        ServiceException dup = assertThrows(ServiceException.class, () -> asAdmin(() -> settlementService.generate(stBo)));
        assertEquals(40904, dup.getCode());

        FocusSettlementVo stConfirmed = asAdmin(() -> settlementService.confirm(stId));
        assertEquals("1", stConfirmed.getStatus());
        assertEquals("5", jdbcTemplate.queryForObject("select status from focus_rescue_record where id = ?", String.class, rescueId));
        ServiceException stAgain = assertThrows(ServiceException.class, () -> asAdmin(() -> settlementService.confirm(stId)));
        assertEquals(40904, stAgain.getCode());

        Integer auditCount = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? "
            + "and ((module = 'rescue' and action = 'audit') or module in ('serviceLog','settlement'))", Integer.class, T);
        assertTrue(auditCount != null && auditCount >= 6);
    }

    @Test
    @DisplayName("到期自动刷新为已到期；未授权儿童不可新增救助")
    void expiryAndScope() {
        LocalDate today = LocalDate.now();
        Long rescueId = asAdmin(() -> rescueService.add(rescueBo(C1, today.minusDays(10), today.plusDays(10))));
        FocusRescueAuditBo pass = new FocusRescueAuditBo();
        pass.setPass(true);
        asAdmin(() -> rescueService.audit(rescueId, pass));
        jdbcTemplate.update("update focus_rescue_record set end_date = ? where id = ?", today.minusDays(1), rescueId);
        int changed = asAdmin(() -> rescueService.refreshExpired(T));
        assertTrue(changed >= 1);
        FocusRescueRecordVo expired = asAdmin(() -> rescueService.queryById(rescueId));
        assertEquals("6", expired.getStatus());
        assertEquals("expired", expired.getExpiryState());

        ServiceException denied = assertThrows(ServiceException.class,
            () -> asTeacherB(() -> rescueService.add(rescueBo(C2, today, today.plusDays(60)))));
        assertEquals(40303, denied.getCode());
    }

    @Test
    @DisplayName("机构看板指标与教师工作量（数据范围 / 区间限制）")
    void dashboardMetrics() {
        FocusDashboardOrgVo org = asAdmin(() -> dashboardService.org());
        assertEquals("T23 测试机构", org.getOrgName());
        assertEquals(2, org.getChildCount());
        assertEquals(8, org.getWeeklyTrend().size());
        assertEquals(1, org.getReportSignedCount());
        assertNotNull(org.getAttendanceRate());
        assertNotNull(org.getAssessmentCompletionRate());

        FocusDashboardWorkloadVo wl = asAdmin(() -> dashboardService.workload(null, null, null));
        assertTrue(wl.getTeacherCount() >= 2);
        assertTrue(wl.getTeachers().stream().anyMatch(t -> t.getUserId().equals(TEACHER_A)));

        ServiceException rangeEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> dashboardService.workload(LocalDate.now().minusDays(400).toString(), LocalDate.now().toString(), null)));
        assertEquals(400, rangeEx.getCode());

        FocusDashboardWorkloadVo self = asTeacherB(() -> dashboardService.workload(null, null, null));
        assertEquals(1, self.getTeachers().size());
        assertEquals(TEACHER_B, self.getTeachers().get(0).getUserId());
    }

    @Test
    @DisplayName("AI 开关默认关闭、三场景生成、留痕隔离与采纳幂等")
    void aiAssistAndAudit() {
        FocusAiConfigVo disabled = asTeacherA(() -> aiService.config());
        assertFalse(disabled.getEnabled());
        ServiceException offEx = assertThrows(ServiceException.class, () -> asTeacherA(() -> {
            FocusAiPlanSuggestBo bo = new FocusAiPlanSuggestBo();
            bo.setChildId(C1);
            return aiService.planSuggest(bo);
        }));
        assertEquals(40904, offEx.getCode());

        jdbcTemplate.update("update sys_config set config_value = 'true' where tenant_id = ? and config_key = 'focus.ai.enabled'", T);
        assertTrue(asTeacherA(() -> aiService.config()).getEnabled());

        FocusAiPlanSuggestBo planBo = new FocusAiPlanSuggestBo();
        planBo.setChildId(C1);
        FocusAiPlanSuggestVo planVo = asTeacherA(() -> aiService.planSuggest(planBo));
        assertNotNull(planVo.getLogId());
        assertTrue(planVo.getAiFlag());
        assertNotNull(planVo.getNotice());
        assertFalse(planVo.getSuggestions().isEmpty());
        Integer goalCount = jdbcTemplate.queryForObject("select count(*) from focus_iep_goal where tenant_id = ? and plan_id = ?", Integer.class, T, PLAN);
        assertEquals(0, goalCount);

        FocusAiReportSuggestBo reportBo = new FocusAiReportSuggestBo();
        reportBo.setReportId(REPORT);
        FocusAiReportSuggestVo reportVo = asTeacherA(() -> aiService.reportSuggest(reportBo));
        assertNotNull(reportVo.getLogId());
        assertEquals("RP-T23-0001", reportVo.getReportNo());
        assertNotNull(reportVo.getInterpretation());
        assertFalse(reportVo.getSuggestions().isEmpty());
        assertFalse(reportVo.getCautions().isEmpty());

        FocusAiQaBo qaBo = new FocusAiQaBo();
        qaBo.setQuestion("0-6岁孤独症儿童康复救助政策依据是什么？救助标准怎么定？");
        FocusAiQaVo grounded = asTeacherA(() -> aiService.qa(qaBo));
        assertTrue(grounded.getGrounded());
        assertFalse(grounded.getCitations().isEmpty());
        assertNotNull(grounded.getLogId());

        FocusAiQaBo unrelated = new FocusAiQaBo();
        unrelated.setQuestion("今天中午吃什么比较好");
        FocusAiQaVo ungrounded = asTeacherA(() -> aiService.qa(unrelated));
        assertFalse(ungrounded.getGrounded());
        assertTrue(ungrounded.getCitations().isEmpty());

        ServiceException otherUser = assertThrows(ServiceException.class,
            () -> asTeacherB(() -> aiService.queryLogById(planVo.getLogId())));
        assertEquals(40303, otherUser.getCode());

        FocusAiLogVo adopted = asTeacherA(() -> aiService.adopt(planVo.getLogId()));
        assertEquals("1", adopted.getAdopted());
        assertNotNull(adopted.getAdoptedTime());
        FocusAiLogVo adoptedAgain = asTeacherA(() -> aiService.adopt(planVo.getLogId()));
        assertEquals("1", adoptedAgain.getAdopted());
        Integer auditN = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? "
            + "and module = 'ai' and action = 'adopt' and obj_id = ?", Integer.class, T, String.valueOf(planVo.getLogId()));
        assertEquals(1, auditN);
        assertEquals("1", jdbcTemplate.queryForObject("select adopted from focus_ai_generation_log where id = ?", String.class, planVo.getLogId()));
    }

    @Test
    @DisplayName("F8.5 报告趋势返回已确认阶段评量的未生成缺项")
    void reportTrendMissingReports() {
        FocusReportTrendVo trend = asAdmin(() -> reportService.queryTrend(C1));
        assertFalse(trend.getMissingReports().isEmpty());
        FocusReportTrendVo.MissingReport miss = trend.getMissingReports().stream()
            .filter(m -> "SM-T23-001".equals(m.getReviewNo())).findFirst().orElse(null);
        assertNotNull(miss);
        assertEquals("未生成", miss.getStatusLabel());
        assertEquals("missing", miss.getStatus());
        assertEquals("IEP-T23-001", miss.getPlanNo());
    }

    @Test
    @DisplayName("家长端只读预留接口与越权访问审计")
    void parentReservedApi() {
        List<Map<String, Object>> children = asTeacherB(() -> parentService.children());
        assertEquals(1, children.size());
        assertEquals(C1, ((Number) children.get(0).get("childId")).longValue());

        Map<String, Object> summary = asTeacherB(() -> parentService.summary(C1));
        assertEquals(Boolean.TRUE, summary.get("readOnly"));
        assertNotNull(summary.get("child"));
        assertNotNull(summary.get("latestReport"));

        Map<String, Object> plans = asTeacherB(() -> parentService.plans(C1));
        assertTrue(plans.containsKey("familyNote"));

        List<Map<String, Object>> reports = asTeacherB(() -> parentService.reports(C1));
        assertEquals(1, reports.size());
        assertEquals(REPORT, ((Number) reports.get(0).get("id")).longValue());

        FocusReportExportVo export = asTeacherB(() -> parentService.exportParentReport(C1, REPORT));
        assertEquals("parent", export.getMode());
        assertNotNull(export.getUrl());

        Map<String, Object> training = asTeacherB(() -> parentService.training(C1));
        assertNotNull(training);

        ServiceException denied = assertThrows(ServiceException.class, () -> asTeacherB(() -> parentService.summary(C2)));
        assertEquals(40303, denied.getCode());
        Integer deniedAudit = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? "
            + "and module = 'parent' and action = 'scope_denied' and obj_id = ? and result = '0'", Integer.class, T, String.valueOf(C2));
        assertTrue(deniedAudit != null && deniedAudit >= 1);

        ServiceException crossTenant = assertThrows(ServiceException.class, () -> asOtherAdmin(() -> parentService.summary(C1)));
        assertEquals(40303, crossTenant.getCode());
    }

    // ==================== 工具 ====================

    private FocusRescueRecordBo rescueBo(long childId, LocalDate start, LocalDate end) {
        FocusRescueRecordBo bo = new FocusRescueRecordBo();
        bo.setChildId(childId);
        bo.setRescueType("1");
        bo.setDisabilityType("孤独症谱系障碍");
        bo.setDisabilityLevel("2");
        bo.setStartDate(start);
        bo.setEndDate(end);
        bo.setApplyNo("SQ-T23-001");
        return bo;
    }

    private <R> R asAdmin(Supplier<R> body) {
        return asUser(T, ADMIN, true, body);
    }

    private <R> R asTeacherA(Supplier<R> body) {
        return asUser(T, TEACHER_A, false, body);
    }

    private <R> R asTeacherB(Supplier<R> body) {
        return asUser(T, TEACHER_B, false, body);
    }

    private <R> R asOtherAdmin(Supplier<R> body) {
        return asUser(OTHER, OTHER_ADMIN, true, body);
    }

    private <R> R asUser(String tenant, long userId, boolean admin, Supplier<R> body) {
        try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
            mocked.when(LoginHelper::getUserId).thenReturn(userId);
            mocked.when(LoginHelper::getTenantId).thenReturn(tenant);
            mocked.when(LoginHelper::isSuperAdmin).thenReturn(admin);
            mocked.when(LoginHelper::isTenantAdmin).thenReturn(admin);
            mocked.when(LoginHelper::isLogin).thenReturn(false);
            mocked.when(LoginHelper::getLoginUser).thenReturn(null);
            return TenantHelper.dynamic(tenant, body);
        }
    }

    private void insertUser(long id, String tenant, String username, String nick) {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, ?, ?, '0', '0', now())", id, tenant, username, nick);
    }

    private void insertChild(long id, String tenant, String no, String name) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', '2019-03-01', ?, '1', '1', '0', '1', '0', now())",
            id, tenant, no, name, DEPT);
    }
}

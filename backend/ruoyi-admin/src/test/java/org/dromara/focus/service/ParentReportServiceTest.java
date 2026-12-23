package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.bo.FocusParentSignBo;
import org.dromara.focus.domain.vo.FocusParentMessageVo;
import org.dromara.focus.domain.vo.FocusParentPlanVo;
import org.dromara.focus.domain.vo.FocusParentReportVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T34 家长版报告 / 计划脱敏查看与在线签字、主监护人校验、通知偏好 / 静默时段与家庭周摘要。
 */
@Tag("dev")
@SpringBootTest(properties = {
    "snail-job.enabled=false",
    "captcha.enable=false",
    "focus.parent.sms.expose-code=true"
})
@DisplayName("家长报告计划签字与通知")
class ParentReportServiceTest {

    private static final String T = "990052";
    private static final long CHILD = 9900520001L;
    private static final long OTHER_CHILD = 9900520002L;
    private static final long G_PRIMARY = 9900520101L;
    private static final long G_SECONDARY = 9900520102L;
    private static final long REPORT_OK = 9900521001L;
    private static final long REPORT_DRAFT = 9900521002L;
    private static final long REPORT_OTHER = 9900521003L;
    private static final long PLAN_OK = 9900522001L;
    private static final long PLAN_DRAFT = 9900522002L;
    private static final long GOAL_1 = 9900523001L;
    private static final long GOAL_2 = 9900523002L;

    @Autowired
    private IFocusParentReportService reportService;
    @Autowired
    private IFocusParentAppService parentAppService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_audit_log where tenant_id = ? and action in ('sign_report','sign_plan')", T);
        jdbcTemplate.update("delete from focus_iep_goal where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_report where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_home_task_checkin where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_home_task_comment where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_home_task where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_family_observation where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_family_binding where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_family_guardian where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_child where tenant_id = ?", T);
    }

    private void seed() {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, consent_status, rescue_eligible, source, del_flag, create_time) values (?, ?, 'C-99052-1', '报告测试儿童', '1', '2018-06-01', '1', '1', '0', '1', '0', now())", CHILD, T);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, consent_status, rescue_eligible, source, del_flag, create_time) values (?, ?, 'C-99052-2', '未绑定儿童', '1', '2018-06-01', '1', '1', '0', '1', '0', now())", OTHER_CHILD, T);
        jdbcTemplate.update("insert into focus_family_guardian (id, tenant_id, phone_enc, phone_hash, name, relation, status, notify_pref_json, del_flag, create_time) values (?, ?, 'enc-99052-a', 'hash-99052-a', '主监护人', '2', '1', null, '0', now())", G_PRIMARY, T);
        jdbcTemplate.update("insert into focus_family_guardian (id, tenant_id, phone_enc, phone_hash, name, relation, status, notify_pref_json, del_flag, create_time) values (?, ?, 'enc-99052-b', 'hash-99052-b', '次监护人', '1', '1', null, '0', now())", G_SECONDARY, T);
        jdbcTemplate.update("insert into focus_family_binding (id, tenant_id, guardian_id, child_id, bind_source, is_primary, status, bind_at, del_flag, create_time) values (?, ?, ?, ?, '1', 1, '1', now(), '0', now())", 9900524001L, T, G_PRIMARY, CHILD);
        jdbcTemplate.update("insert into focus_family_binding (id, tenant_id, guardian_id, child_id, bind_source, is_primary, status, bind_at, del_flag, create_time) values (?, ?, ?, ?, '1', 0, '1', now(), '0', now())", 9900524002L, T, G_SECONDARY, CHILD);
        String snapshot = "{\"child\":{\"childNo\":\"C-99052-1\",\"name\":\"报告测试儿童\",\"nameMask\":\"报**\"},\"summary\":\"本周期专注时长提升\",\"suggestions\":\"保持每日训练\",\"compliance\":\"本内容为家长版摘要，仅供家庭照护参考，不构成医学诊断；如有疑问请联系机构专业人员。\",\"assessments\":[{\"name\":\"量表\",\"score\":80}],\"hidden\":\"不应返回\"}";
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, report_type, period_start, period_end, status, snapshot_json, suggestions, del_flag, signed_at, create_time) values (?, ?, 'RP-99052-1', ?, '1', '2026-12-01', '2026-12-15', '2', ?, '保持每日训练', '0', now(), now())", REPORT_OK, T, CHILD, snapshot);
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, report_type, period_start, period_end, status, snapshot_json, suggestions, del_flag, create_time) values (?, ?, 'RP-99052-2', ?, '1', '2026-12-01', '2026-12-15', '1', ?, '草稿', '0', now())", REPORT_DRAFT, T, CHILD, snapshot);
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, report_type, period_start, period_end, status, snapshot_json, suggestions, del_flag, signed_at, create_time) values (?, ?, 'RP-99052-3', ?, '1', '2026-12-01', '2026-12-15', '2', ?, '其他', '0', now(), now())", REPORT_OTHER, T, OTHER_CHILD, snapshot);
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, is_current, cycle_start, cycle_end, status, source_assessment_id, summary, sign_record_json, del_flag, create_time) values (?, ?, 'IEP-99052-1', ?, '1', 1, '1', '2026-12-01', '2027-03-01', '4', 0, 'IEP 计划摘要', null, '0', now())", PLAN_OK, T, CHILD);
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, is_current, cycle_start, cycle_end, status, source_assessment_id, summary, sign_record_json, del_flag, create_time) values (?, ?, 'IEP-99052-2', ?, '1', 2, '0', '2026-12-01', '2027-03-01', '1', 0, '草稿计划', null, '0', now())", PLAN_DRAFT, T, CHILD);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, goal_desc, sort_order, status, del_flag, create_time) values (?, ?, ?, 'G-1', '1', '1', '长期目标：提升专注时长', 1, '1', '0', now())", GOAL_1, T, PLAN_OK);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, goal_desc, sort_order, status, del_flag, create_time) values (?, ?, ?, 'G-2', '2', '2', '短期目标：完成每日 10 分钟任务', 2, '1', '0', now())", GOAL_2, T, PLAN_OK);
        // 家庭任务与打卡、观察，供家庭周摘要与消息中心验证
        jdbcTemplate.update("insert into focus_home_task (id, tenant_id, task_no, child_id, issuer_id, title, status, due_date, del_flag, create_time) values (9900525001, ?, 'HT-99052-1', ?, 1001, '视觉专注小游戏', '0', CURRENT_DATE, '0', now())", T, CHILD);
        jdbcTemplate.update("insert into focus_home_task_checkin (id, tenant_id, task_id, guardian_id, checkin_at, completion, del_flag, create_time) values (9900526001, ?, 9900525001, ?, now(), '1', '0', now())", T, G_PRIMARY);
        jdbcTemplate.update("insert into focus_home_task_comment (id, tenant_id, task_id, author_id, content, del_flag, create_time) values (9900527001, ?, 9900525001, 1001, '完成得很好', '0', now())", T);
        jdbcTemplate.update("insert into focus_family_observation (id, tenant_id, child_id, guardian_id, scene, behavior_tags_json, context_desc, status, review_comment, reviewer_id, del_flag, create_time) values (9900528001, ?, ?, ?, '1', '[\"1\",\"2\"]', '观察描述', '2', '已复核', 1001, '0', now())", T, CHILD, G_PRIMARY);
    }

    private <R> R inTenant(Supplier<R> action) {
        return TenantHelper.dynamic(T, action);
    }

    private FocusParentSignBo checkbox() {
        FocusParentSignBo bo = new FocusParentSignBo();
        bo.setConfirm(true);
        bo.setMethod("checkbox");
        return bo;
    }

    private FocusParentSignBo handwriting(String fileId) {
        FocusParentSignBo bo = new FocusParentSignBo();
        bo.setConfirm(true);
        bo.setMethod("handwriting");
        bo.setSignImageFileId(fileId);
        return bo;
    }

    @Test
    @DisplayName("家长仅见已绑定儿童已签发报告与当前计划，快照脱敏")
    void readReportsAndPlans() {
        seed();
        List<FocusParentReportVo> reports = inTenant(() -> reportService.reports(G_PRIMARY, null));
        assertEquals(1, reports.size());
        assertEquals(REPORT_OK, reports.get(0).getId());
        assertFalse("1".equals(reports.get(0).getParentSigned()) || Boolean.TRUE.equals(reports.get(0).getParentSigned()));
        FocusParentReportVo detail = inTenant(() -> reportService.reportDetail(G_PRIMARY, REPORT_OK));
        assertNotNull(detail.getSnapshot());
        @SuppressWarnings("unchecked") Map<String, Object> child = (Map<String, Object>) detail.getSnapshot().get("child");
        assertEquals("C-99052-1", child.get("childNo"));
        assertEquals("报**", child.get("nameMask"));
        assertFalse(child.containsKey("name"));
        assertFalse(detail.getSnapshot().containsKey("hidden"));
        assertTrue(String.valueOf(detail.getCompliance()).contains("不构成医学诊断"));
        assertNotNull(detail.getSnapshot().get("familySummary"));
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.reportDetail(G_PRIMARY, REPORT_DRAFT)));
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.reportDetail(G_PRIMARY, REPORT_OTHER)));
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.reports(G_PRIMARY, OTHER_CHILD)));

        List<FocusParentPlanVo> plans = inTenant(() -> reportService.plans(G_PRIMARY, null));
        assertEquals(1, plans.size());
        FocusParentPlanVo plan = plans.get(0);
        assertEquals(PLAN_OK, plan.getId());
        assertEquals(Boolean.TRUE, plan.getCanSign());
        assertEquals(2, plan.getGoals().size());
        assertEquals("长期目标", plan.getGoals().get(0).get("goalTypeLabel"));
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.planDetail(G_PRIMARY, PLAN_DRAFT)));
    }

    @Test
    @DisplayName("报告签字：主监护人校验、必填校验与防重复签字")
    void signReport() {
        seed();
        FocusParentSignBo noConfirm = new FocusParentSignBo();
        noConfirm.setConfirm(false);
        ServiceException e = assertThrows(ServiceException.class, () -> inTenant(() -> reportService.signReport(G_PRIMARY, REPORT_OK, noConfirm)));
        assertEquals(400, e.getCode());
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.signReport(G_SECONDARY, REPORT_OK, checkbox())));
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.signReport(G_PRIMARY, REPORT_OK, handwriting("../a.png"))));
        FocusParentReportVo signed = inTenant(() -> reportService.signReport(G_PRIMARY, REPORT_OK, checkbox()));
        assertEquals(Boolean.TRUE, signed.getParentSigned());
        assertEquals("checkbox", signed.getParentSign().get("method"));
        assertEquals("主监护人", signed.getParentSign().get("guardianName"));
        ServiceException dup = assertThrows(ServiceException.class, () -> inTenant(() -> reportService.signReport(G_PRIMARY, REPORT_OK, checkbox())));
        assertEquals(40904, dup.getCode());
        String json = jdbcTemplate.queryForObject("select parent_sign_json from focus_report where id = ?", String.class, REPORT_OK);
        assertTrue(json.contains("checkbox") && json.contains(String.valueOf(G_PRIMARY)));
        Integer audits = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? and action = 'sign_report' and obj_id = ? and result = '1'", Integer.class, T, String.valueOf(REPORT_OK));
        assertEquals(1, audits);
    }

    @Test
    @DisplayName("计划签字手写签名、留痕合并与重复签字拦截")
    void signPlan() {
        seed();
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.signPlan(G_SECONDARY, PLAN_OK, checkbox())));
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.signPlan(G_PRIMARY, PLAN_OK, handwriting(null))));
        FocusParentPlanVo signed = inTenant(() -> reportService.signPlan(G_PRIMARY, PLAN_OK, handwriting("file-99052")));
        assertEquals(Boolean.TRUE, signed.getParentSigned());
        assertEquals(Boolean.FALSE, signed.getCanSign());
        assertEquals("handwriting", signed.getParentSign().get("method"));
        assertEquals("file-99052", signed.getParentSign().get("signImageFileId"));
        ServiceException dup = assertThrows(ServiceException.class, () -> inTenant(() -> reportService.signPlan(G_PRIMARY, PLAN_OK, checkbox())));
        assertEquals(40904, dup.getCode());
        String json = jdbcTemplate.queryForObject("select sign_record_json from focus_iep_plan where id = ?", String.class, PLAN_OK);
        assertTrue(json.contains("parentSign") && json.contains("file-99052"));
        Integer audits = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? and action = 'sign_plan' and obj_id = ? and result = '1'", Integer.class, T, String.valueOf(PLAN_OK));
        assertEquals(1, audits);
    }

    @Test
    @DisplayName("家庭周摘要统计与通知偏好 / 静默时段 / 提醒消息")
    void familySummaryAndNotifications() {
        seed();
        LocalDate monday = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
        Map<String, Object> summary = inTenant(() -> reportService.familySummary(G_PRIMARY, CHILD, monday));
        assertEquals(1, summary.get("taskCount"));
        assertEquals(1, summary.get("checkinCount"));
        assertEquals(1, summary.get("completedCount"));
        assertEquals(1, summary.get("commentCount"));
        assertEquals(1, summary.get("observationCount"));
        assertEquals(1, summary.get("reviewedObservationCount"));
        assertEquals(100.0, ((Number) summary.get("completionRate")).doubleValue(), 0.01);
        @SuppressWarnings("unchecked") List<Map<String, Object>> tags = (List<Map<String, Object>>) summary.get("topTags");
        assertEquals(2, tags.size());
        assertTrue(String.valueOf(summary.get("summaryText")).contains("本周"));
        assertThrows(ServiceException.class, () -> inTenant(() -> reportService.familySummary(G_PRIMARY, OTHER_CHILD, monday)));

        // 静默窗口覆盖当前时间，频率 daily
        LocalTime now = LocalTime.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
        String qs = now.minusHours(1).format(fmt);
        String qe = now.plusHours(1).format(fmt);
        String pref = "{\"enabled\":true,\"frequency\":\"daily\",\"inappEnabled\":true,\"templateEnabled\":true,\"quietStart\":\"" + qs + "\",\"quietEnd\":\"" + qe + "\"}";
        jdbcTemplate.update("update focus_family_guardian set notify_pref_json = ? where id = ?", pref, G_PRIMARY);
        Map<String, Object> meta = inTenant(() -> reportService.notifyMeta(G_PRIMARY));
        assertEquals(Boolean.TRUE, meta.get("quietNow"));
        assertEquals("daily", meta.get("frequency"));
        List<FocusParentMessageVo> messages = inTenant(() -> parentAppService.messages(G_PRIMARY, false));
        assertTrue(messages.stream().anyMatch(m -> m.getId().startsWith("report:" + REPORT_OK)));
        assertTrue(messages.stream().anyMatch(m -> m.getId().startsWith("task:9900525001")));
        assertTrue(messages.stream().anyMatch(m -> m.getId().startsWith("comment:9900527001")));
        assertTrue(messages.stream().anyMatch(m -> m.getId().startsWith("observation:9900528001")));
        assertTrue(messages.stream().filter(m -> m.getId().contains(":") && !m.getId().startsWith("bind")).allMatch(m -> Boolean.TRUE.equals(m.getQuietSuppressed())));

        // 关闭站内提醒后不再派生可选提醒
        jdbcTemplate.update("update focus_family_guardian set notify_pref_json = ? where id = ?", "{\"enabled\":true,\"inappEnabled\":false}", G_PRIMARY);
        List<FocusParentMessageVo> off = inTenant(() -> parentAppService.messages(G_PRIMARY, false));
        assertFalse(off.stream().anyMatch(m -> m.getId().startsWith("report:") || m.getId().startsWith("task:")));

        // weekly 频率生成周汇总
        jdbcTemplate.update("update focus_family_guardian set notify_pref_json = ? where id = ?", "{\"enabled\":true,\"frequency\":\"weekly\",\"inappEnabled\":true,\"quietStart\":\"00:00\",\"quietEnd\":\"00:01\"}", G_PRIMARY);
        List<FocusParentMessageVo> weekly = inTenant(() -> parentAppService.messages(G_PRIMARY, false));
        assertTrue(weekly.stream().anyMatch(m -> m.getId().equals("task:" + CHILD + ":weekly")));
        assertNull(weekly.stream().filter(m -> m.getId().equals("task:" + CHILD + ":weekly")).findFirst().orElseThrow().getQuietSuppressed() == Boolean.TRUE ? "unexpected" : null);
    }
}

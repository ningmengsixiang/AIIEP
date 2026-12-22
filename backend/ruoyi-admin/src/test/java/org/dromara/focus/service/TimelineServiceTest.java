package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.vo.FocusGuardianGrantViewVo;
import org.dromara.focus.domain.vo.FocusTimelineAuditVo;
import org.dromara.focus.domain.vo.FocusTimelineEventVo;
import org.dromara.focus.domain.vo.FocusTimelineVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T30 360 时间轴与家长授权中心：9 类事件 UNION、类型/时间筛选、跨机构已共享按范围读取与访问留痕、
 * 未共享仅占位不泄露机构/得分、审计摘要与家长授权只读视图。
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("360 时间轴与家长授权中心")
class TimelineServiceTest {

    private static final String T = "990030";
    private static final String PEER1 = "990031";
    private static final String PEER2 = "990032";
    private static final long CHILD = 9900300001L;
    private static final long GL = 9900301001L;
    private static final long SCREEN = 9900300101L;
    private static final long ASSESS = 9900300102L;
    private static final long ASSIST = 9900300103L;
    private static final long IEP = 9900300104L;
    private static final long TRAIN = 9900300105L;
    private static final long RX = 9900300106L;
    private static final long DTX = 9900300107L;
    private static final long HOME = 9900300108L;
    private static final long FAM_OBS = 9900300109L;
    private static final long CLASSROOM = 9900300110L;
    private static final long REFERRAL = 9900300111L;
    private static final long GRANT = 9900300112L;
    private static final long EVAL_REF = 9900300113L;
    private static final long REPORT = 9900300114L;
    private static final long GRANT_OUT = 9900300115L;
    private static final long PEER1_CHILD = 9900310001L;
    private static final long PEER1_ASSESS = 9900310101L;
    private static final long PEER1_TRAIN = 9900310102L;
    private static final long PEER1_REPORT = 9900310103L;
    private static final long PEER2_CHILD = 9900320001L;
    private static final long LINK1 = 9900300201L;
    private static final long LINK2 = 9900300202L;
    private static final long PEER1_LINK = 9900310201L;

    @Autowired
    private IFocusTimelineService timelineService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_data_access_log where grant_id in (?, ?)", GRANT, GRANT_OUT);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_eval_reference where id = ?", EVAL_REF);
        jdbcTemplate.update("delete from focus_data_share_grant where id in (?, ?)", GRANT, GRANT_OUT);
        jdbcTemplate.update("delete from focus_referral_event where referral_id = ?", REFERRAL);
        jdbcTemplate.update("delete from focus_cross_org_referral where id = ?", REFERRAL);
        jdbcTemplate.update("delete from focus_report where id = ?", REPORT);
        jdbcTemplate.update("delete from focus_classroom_observation where id = ?", CLASSROOM);
        jdbcTemplate.update("delete from focus_family_observation where id = ?", FAM_OBS);
        jdbcTemplate.update("delete from focus_home_task where id = ?", HOME);
        jdbcTemplate.update("delete from focus_dtx_session where id = ?", DTX);
        jdbcTemplate.update("delete from focus_dtx_prescription where id = ?", RX);
        jdbcTemplate.update("delete from focus_training_session where id in (?, ?)", TRAIN, PEER1_TRAIN);
        jdbcTemplate.update("delete from focus_iep_plan where id = ?", IEP);
        jdbcTemplate.update("delete from focus_assist_exam where id = ?", ASSIST);
        jdbcTemplate.update("delete from focus_assessment where id in (?, ?)", ASSESS, PEER1_ASSESS);
        jdbcTemplate.update("delete from focus_report where id = ?", PEER1_REPORT);
        jdbcTemplate.update("delete from focus_screen_record where id = ?", SCREEN);
        jdbcTemplate.update("delete from focus_child_index_link where id in (?, ?, ?)", LINK1, LINK2, PEER1_LINK);
        jdbcTemplate.update("delete from focus_child_global_index where id = ?", GL);
        jdbcTemplate.update("delete from focus_child where id in (?, ?, ?)", CHILD, PEER1_CHILD, PEER2_CHILD);
    }

    private void seedAll() {
        // 主索引 + 3 个机构档案（本机构 + 已共享跨机构 + 未共享跨机构）
        jdbcTemplate.update("insert into focus_child_global_index (id, tenant_id, global_no, name_enc, name_hash, birth_date, status, del_flag, create_time) "
            + "values (?, '000000', 'GL-2026-990030', 'enc-t30', 'hash-t30', '2018-06-01', '1', '0', now())", GL);
        insertChild(CHILD, T, "C-T30-001", "时间轴测试儿童", "1");
        jdbcTemplate.update("update focus_child set gl_id = ?, index_link_status = '1' where id = ?", GL, CHILD);
        insertChild(PEER1_CHILD, PEER1, "C-T30-P1", "跨机构已共享儿童", "1");
        insertChild(PEER2_CHILD, PEER2, "C-T30-P2", "跨机构未共享儿童", "2");
        insertLink(LINK1, T, CHILD, 1);
        insertLink(PEER1_LINK, PEER1, PEER1_CHILD, 2);
        insertLink(LINK2, PEER2, PEER2_CHILD, 3);

        jdbcTemplate.update("insert into focus_screen_record (id, tenant_id, screen_no, child_id, guardian_user_id, consent_id, status, result_level, analysis_finished_at, del_flag, create_time) "
            + "values (?, ?, 'SCR-T30-1', ?, 1, 9900300999, '2', 'B', now(), '0', now())", SCREEN, T, CHILD);
        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, assessor_id, status, total_score, submit_time, del_flag, create_time) "
            + "values (?, ?, 'AS-T30-1', ?, '1', curdate(), 1, '3', 72.5, now(), '0', now())", ASSESS, T, CHILD);
        jdbcTemplate.update("insert into focus_assist_exam (id, tenant_id, exam_no, child_id, assessment_id, exam_type, initiator_id, exam_date, consent_id, status, del_flag, create_time) "
            + "values (?, ?, 'AE-T30-1', ?, ?, '1', 1, curdate(), 9900300999, '3', '0', now())", ASSIST, T, CHILD, ASSESS);
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, cycle_start, cycle_end, status, source_assessment_id, effective_at, del_flag, create_time) "
            + "values (?, ?, 'IEP-T30-1', ?, '1', 1, curdate(), date_add(curdate(), interval 90 day), '4', ?, now(), '0', now())", IEP, T, CHILD, ASSESS);
        jdbcTemplate.update("insert into focus_training_session (id, tenant_id, session_id, child_id, start_time, end_time, duration_sec, status, create_time) "
            + "values (?, ?, 'TS-T30-1', ?, now(), now(), 600, '2', now())", TRAIN, T, CHILD);
        jdbcTemplate.update("insert into focus_dtx_prescription (id, tenant_id, rx_no, child_id, iep_plan_id, iep_version, goal_ids_json, cycle_start, cycle_end, prescriber_id, status) "
            + "values (?, ?, 'RX-T30-1', ?, ?, 1, '[1]', curdate(), date_add(curdate(), interval 30 day), 1, '1')", RX, T, CHILD, IEP);
        jdbcTemplate.update("insert into focus_dtx_session (id, tenant_id, session_id, rx_id, child_id, scene_id, scene_version, started_at, ended_at, duration_sec, duration_limit_snapshot) "
            + "values (?, ?, 'DS-T30-1', ?, ?, 1, 'v1', now(), now(), 300, 15)", DTX, T, RX, CHILD);
        jdbcTemplate.update("insert into focus_home_task (id, tenant_id, task_no, child_id, issuer_id, title, due_date, status, del_flag, create_time) "
            + "values (?, ?, 'HT-T30-1', ?, 1, '视觉追踪练习', date_add(curdate(), interval 3 day), '0', '0', now())", HOME, T, CHILD);
        jdbcTemplate.update("insert into focus_family_observation (id, tenant_id, child_id, guardian_id, scene, status, review_comment, del_flag, create_time) "
            + "values (?, ?, ?, 1, '1', '1', '写作业时容易分心', '0', now())", FAM_OBS, T, CHILD);
        jdbcTemplate.update("insert into focus_classroom_observation (id, tenant_id, obs_no, child_id, school_tenant_id, observer_id, scene, score_attention, score_emotion, score_peer, score_task, score_rule, observed_at, sync_key, status, del_flag, create_time) "
            + "values (?, ?, 'CO-T30-1', ?, ?, 1, '1', 3, 4, 4, 3, 4, now(), 'sync-t30', '1', '0', now())", CLASSROOM, T, CHILD, PEER1);
        jdbcTemplate.update("insert into focus_cross_org_referral (id, referral_no, child_id, global_id, from_tenant_id, to_tenant_id, source_type, share_scope, share_days, purpose, status, create_time) "
            + "values (?, 'RL-T30-1', ?, ?, ?, ?, '2', '3', 7, '跨机构评估协同', '2', now())", REFERRAL, CHILD, GL, T, PEER1);
        jdbcTemplate.update("insert into focus_data_share_grant (id, tenant_id, grant_no, child_id, global_id, from_tenant_id, to_tenant_id, scopes_json, share_days, start_time, expire_at, purpose, status, parent_guardian_id, receiver_confirmed_at, receiver_confirmed_by, renew_count, del_flag, create_time) "
            + "values (?, '000000', 'SG-T30-1', ?, ?, ?, ?, '[\"3\",\"4\"]', 7, now(), date_add(now(), interval 7 day), '跨机构评估协同', '1', 0, now(), 1, 0, '0', now())",
            GRANT, PEER1_CHILD, GL, PEER1, T);
        // 本机构对外授权（T → PEER1），eval_ref 关联该授权
        jdbcTemplate.update("insert into focus_data_share_grant (id, tenant_id, grant_no, child_id, global_id, from_tenant_id, to_tenant_id, scopes_json, share_days, start_time, expire_at, purpose, status, parent_guardian_id, receiver_confirmed_at, receiver_confirmed_by, renew_count, del_flag, create_time) "
            + "values (?, '000000', 'SG-T30-2', ?, ?, ?, ?, '[\"3\",\"4\"]', 10, now(), date_add(now(), interval 10 day), '本机构对外评估协同', '1', 0, now(), 1, 0, '0', now())",
            GRANT_OUT, CHILD, GL, T, PEER1);
        jdbcTemplate.update("insert into focus_eval_reference (id, tenant_id, ref_no, grant_id, source_tenant_id, to_tenant_id, source_assessment_id, source_assessment_no, referenced_at, purpose, status, del_flag, create_time) "
            + "values (?, '000000', 'ER-T30-1', ?, ?, ?, ?, 'AS-T30-1', now(), '跨机构评估协同', '1', '0', now())",
            EVAL_REF, GRANT_OUT, T, PEER1, ASSESS);
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, report_type, period_start, period_end, status, ai_flag, signed_at, del_flag, create_time) "
            + "values (?, ?, 'RP-T30-1', ?, '1', curdate(), curdate(), '2', '0', now(), '0', now())", REPORT, T, CHILD);
        // 已共享跨机构档案：3 条事件，但授权范围仅 3/4，报告不在范围内
        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, assessor_id, status, total_score, submit_time, del_flag, create_time) "
            + "values (?, ?, 'AS-T30-P1', ?, '1', curdate(), 1, '3', 88.0, now(), '0', now())", PEER1_ASSESS, PEER1, PEER1_CHILD);
        jdbcTemplate.update("insert into focus_training_session (id, tenant_id, session_id, child_id, start_time, end_time, duration_sec, status, create_time) "
            + "values (?, ?, 'TS-T30-P1', ?, now(), now(), 900, '2', now())", PEER1_TRAIN, PEER1, PEER1_CHILD);
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, report_type, period_start, period_end, status, ai_flag, signed_at, del_flag, create_time) "
            + "values (?, ?, 'RP-T30-P1', ?, '3', curdate(), curdate(), '2', '0', now(), '0', now())", PEER1_REPORT, PEER1, PEER1_CHILD);
    }

    private void insertChild(long id, String tenant, String no, String name, String gender) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, consent_status, rescue_eligible, source, del_flag, create_time) "
            + "values (?, ?, ?, ?, ?, '2018-06-01', '1', '1', '0', '1', '0', now())", id, tenant, no, name, gender);
    }

    private void insertLink(long id, String tenant, long childId, long srcType) {
        jdbcTemplate.update("insert into focus_child_index_link (id, tenant_id, global_id, child_id, source_type, link_status, linked_at, del_flag, create_time) "
            + "values (?, ?, ?, ?, ?, '1', now(), '0', now())", id, tenant, GL, childId, String.valueOf(srcType));
    }

    @Test
    void timelineAggregatesNineBucketsWithCrossOrgShareAndPlaceholder() {
        seedAll();
        FocusTimelineVo vo = TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, null, null, null));

        assertEquals("C-T30-001", vo.getChildNo());
        assertEquals("时**", vo.getChildNameMask());
        assertEquals("GL-2026-990030", vo.getGlobalNo());
        assertTrue(vo.getIndexLinked());
        assertEquals(9, vo.getTypes().size());
        assertEquals(9, vo.getTypeCounts().size());
        assertEquals(17, vo.getTotal(), "本机构 13 条 + 已共享跨机构 3 条（含共享授权事件）+ 未共享占位 1 条");
        assertEquals(13, vo.getOwnCount());
        assertEquals(3, vo.getCrossOrgCount());
        assertEquals(1, vo.getPlaceholderCount());
        assertEquals(2, vo.getCrossOrgSummary().get("linkedOrgCount"));
        assertEquals(1, vo.getCrossOrgSummary().get("sharedOrgCount"));
        assertEquals(1, vo.getCrossOrgSummary().get("unsharedOrgCount"));

        Map<String, Long> byType = vo.getEvents().stream()
            .collect(Collectors.groupingBy(FocusTimelineEventVo::getType, Collectors.counting()));
        assertEquals(1L, byType.get("screen"));
        assertEquals(2L, byType.get("assessment"));
        assertEquals(1L, byType.get("assist"));
        assertEquals(1L, byType.get("iep"));
        assertEquals(3L, byType.get("training"));
        assertEquals(2L, byType.get("family"));
        assertEquals(1L, byType.get("classroom"));
        assertEquals(5L, byType.get("referral"));
        assertEquals(1L, byType.get("report"));
        assertFalse(byType.containsKey("dtx"), "数疗归入训练桶，不产生第 10 类");

        // 已共享跨机构：报告不在授权范围（仅 3/4）→ 不返回；机构名可展示；评估/训练可读
        assertTrue(vo.getEvents().stream().noneMatch(e -> e.getEventId().equals("report-" + PEER1_REPORT)));
        FocusTimelineEventVo peerAssess = vo.getEvents().stream()
            .filter(e -> e.getEventId().equals("assessment-" + PEER1_ASSESS)).findFirst().orElse(null);
        assertNotNull(peerAssess);
        assertTrue(peerAssess.getCrossOrg());
        assertTrue(peerAssess.getShared());
        assertFalse(peerAssess.getPlaceholder());
        assertNotNull(peerAssess.getInstitutionName());
        assertTrue(peerAssess.getReadOnly());
        assertNull(peerAssess.getTargetPath());

        // 未授权跨机构：仅占位，不泄露机构名 / 人员 / 得分
        FocusTimelineEventVo ph = vo.getEvents().stream()
            .filter(e -> Boolean.TRUE.equals(e.getPlaceholder())).findFirst().orElseThrow();
        assertEquals("referral", ph.getType());
        assertEquals("placeholder", ph.getSubType());
        assertNull(ph.getInstitutionName());
        assertNull(ph.getOriginTenantId());
        assertTrue(ph.getTitle().contains("未共享"));
        assertTrue(ph.getSummary().contains("不展示机构、人员与得分"));
        assertFalse(ph.getSummary().contains("跨机构未共享儿童"));
        assertFalse(ph.getSummary().contains("88"));

        // 已授权跨机构访问写入访问日志（scope_key=timeline）
        Integer logs = jdbcTemplate.queryForObject(
            "select count(*) from focus_data_access_log where grant_id = ? and scope_key = 'timeline'", Integer.class, GRANT);
        assertEquals(1, logs);

        // 按时间倒序
        for (int i = 1; i < vo.getEvents().size(); i++) {
            assertTrue(!vo.getEvents().get(i).getOccurredAt().after(vo.getEvents().get(i - 1).getOccurredAt()));
        }
    }

    @Test
    void timelineFiltersByTypeAliasAndTime() {
        seedAll();
        // 别名 dtx → training，仅本机构数字疗法场次
        FocusTimelineVo dtx = TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, "dtx", null, null));
        assertEquals(List.of("training"), dtx.getSelectedTypes());
        // dtx 归入训练桶：本机构训练场次 + 数疗场次 + 已共享跨机构训练场次
        assertEquals(3, dtx.getTotal());
        assertTrue(dtx.getEvents().stream().anyMatch(e -> "dtx".equals(e.getSubType())));

        // 别名 share → referral 桶（包含转介/共享/评估复用/占位）
        FocusTimelineVo share = TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, "share", null, null));
        assertEquals(List.of("referral"), share.getSelectedTypes());
        assertEquals(5, share.getTotal());
        assertTrue(share.getEvents().stream().anyMatch(e -> "share".equals(e.getSubType())));

        // 多类型 + 中文别名
        FocusTimelineVo multi = TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, "筛查,学校", null, null));
        assertEquals(List.of("screen", "classroom"), multi.getSelectedTypes());
        assertEquals(2, multi.getTotal());

        // 报告筛选：跨机构报告受 scope 限制不返回
        FocusTimelineVo report = TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, "report", null, null));
        assertEquals(1, report.getTotal());
        assertEquals("report-" + REPORT, report.getEvents().get(0).getEventId());

        // 未来时间范围 → 0 条（占位也遵守时间筛选）
        String tomorrow = LocalDate.now().plusDays(1).toString();
        FocusTimelineVo future = TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, null, tomorrow, null));
        assertEquals(0, future.getTotal());

        // 超范围时间 → 0 条
        String yesterday = LocalDate.now().minusDays(2).toString();
        FocusTimelineVo past = TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, null, null, yesterday));
        assertEquals(0, past.getTotal());

        // 非法类型 / 非法时间 / 起止倒置 → 400
        ServiceException badType = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, "unknown", null, null)));
        assertEquals(400, badType.getCode());
        ServiceException badTime = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, null, "2026/01/01", null)));
        assertEquals(400, badTime.getCode());
        ServiceException badRange = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, null, "2026-12-31", "2026-12-01")));
        assertEquals(400, badRange.getCode());

        // 未挂接儿童：0 跨机构，无占位
        long lonely = 9900300002L;
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, consent_status, del_flag, create_time) "
            + "values (?, ?, 'C-T30-002', '孤立儿童', '2', '2019-01-01', '1', '1', '0', now())", lonely, T);
        try {
            FocusTimelineVo none = TenantHelper.dynamic(T, () -> timelineService.queryTimeline(lonely, null, null, null));
            assertEquals(0, none.getTotal());
            assertEquals(0, none.getCrossOrgSummary().get("linkedOrgCount"));
            assertFalse(none.getIndexLinked());
        } finally {
            jdbcTemplate.update("delete from focus_child where id = ?", lonely);
        }
    }

    @Test
    void guardianGrantCenterAuditSummaryAndChildGuard() {
        seedAll();
        TenantHelper.dynamic(T, () -> timelineService.queryTimeline(CHILD, null, null, null));

        FocusGuardianGrantViewVo view = TenantHelper.dynamic(T, () -> timelineService.queryGuardianGrants(CHILD));
        assertEquals("时**", view.getChildNameMask());
        assertEquals(2, view.getTotal(), "1 条本机构对外授权 + 1 条本机构接收的跨机构共享");
        assertEquals(2, view.getActiveCount());
        assertEquals(0, view.getRevokedCount());
        FocusGuardianGrantViewVo.GrantItem g = view.getGrants().stream()
            .filter(x -> "SG-T30-1".equals(x.getGrantNo())).findFirst().orElseThrow();
        FocusGuardianGrantViewVo.GrantItem out = view.getGrants().stream()
            .filter(x -> "SG-T30-2".equals(x.getGrantNo())).findFirst().orElseThrow();
        assertEquals("in", g.getDirection());
        assertEquals("out", out.getDirection());
        assertEquals(List.of("3", "4"), g.getScopeKeys());
        assertEquals(List.of("评估", "计划"), g.getScopeLabels());
        assertTrue(g.getRemainingDays() >= 1 && g.getRemainingDays() <= 7);
        assertTrue(g.getReceiverConfirmed());
        assertEquals(1, g.getAccessCount());
        assertEquals(1, g.getRecentAccesses().size());
        assertEquals("timeline", g.getLastAccessScopeKey());
        assertEquals("360 时间轴", g.getLastAccessScopeLabel());
        assertTrue(view.getTrails().stream().anyMatch(t -> "grant".equals(t.getAction())));
        assertTrue(view.getTrails().stream().anyMatch(t -> "confirm".equals(t.getAction())));

        Map<String, Object> audit = TenantHelper.dynamic(T, () -> timelineService.queryChildAudit(CHILD, 50));
        assertEquals(CHILD, audit.get("childId"));
        @SuppressWarnings("unchecked")
        List<FocusTimelineAuditVo> items = (List<FocusTimelineAuditVo>) audit.get("items");
        assertFalse(items.isEmpty());
        assertTrue(((Number) audit.get("accessCount")).intValue() >= 1);
        assertTrue(((Number) audit.get("auditCount")).intValue() >= 1);
        FocusTimelineAuditVo accessItem = items.stream()
            .filter(m -> "access".equals(m.getSource())).findFirst().orElse(null);
        assertNotNull(accessItem);
        assertEquals("跨机构共享数据访问", accessItem.getActionLabel());
        assertTrue(accessItem.getSummary().contains("360 时间轴"));
        // 操作人脱敏（user_name 若存在只保留首字 + **）
        if (accessItem.getOperatorMask() != null) {
            assertTrue(accessItem.getOperatorMask().endsWith("**") || "*".equals(accessItem.getOperatorMask()));
        }
        FocusTimelineAuditVo auditItem = items.stream()
            .filter(m -> "audit".equals(m.getSource())).findFirst().orElse(null);
        assertNotNull(auditItem);
        assertFalse(auditItem.getActionLabel().isEmpty());

        // 同租户无权限访问其他租户儿童 → 400
        ServiceException ex = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> timelineService.queryTimeline(PEER1_CHILD, null, null, null)));
        assertEquals(400, ex.getCode());
        assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> timelineService.queryGuardianGrants(PEER1_CHILD)));
    }
}
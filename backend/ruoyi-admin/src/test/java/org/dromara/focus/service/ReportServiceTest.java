package org.dromara.focus.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.FocusReport;
import org.dromara.focus.domain.bo.FocusReportDraftBo;
import org.dromara.focus.domain.bo.FocusReportGenerateBo;
import org.dromara.focus.domain.bo.FocusReportInvalidateBo;
import org.dromara.focus.domain.bo.FocusReportSignBo;
import org.dromara.focus.domain.vo.FocusReportExportVo;
import org.dromara.focus.domain.vo.FocusReportTrendVo;
import org.dromara.focus.domain.vo.FocusReportVo;
import org.dromara.focus.service.support.ReportPdfBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * 阶段报告聚合 / ReportSnapshotService 验证（T21 / F8.1 / F8.2 / R06 / DS09）。
 *
 * <p>覆盖报告生成与数据齐备性（40907）、快照内容（雷达 / 目标达成 / 训练统计 / 趋势 / 建议 / 合规声明 / 来源标识）、
 * 草稿编辑与禁用词、提交审核、签发封存与事件、作废与更正编号（-C1）、状态机 40904、数据范围 40303 与跨租户 404。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("Report 阶段报告 / ReportSnapshotService")
class ReportServiceTest {

    private static final String T = "990200";
    private static final String OTHER = "990201";
    private static final long ADMIN = 9902000001L;
    private static final long TEACHER_A = 9902000002L;
    private static final long TEACHER_B = 9902000003L;
    private static final long OTHER_ADMIN = 9902010001L;
    private static final long DEPT = 9902003001L;
    private static final long CHILD_A = 9902001001L;
    private static final long CHILD_B = 9902001002L;
    private static final long CHILD_OTHER = 9902011001L;
    private static final long PLAN_A = 9902004001L;
    private static final long GOAL_LONG = 9902005001L;
    private static final long GOAL_A = 9902005002L;
    private static final long GOAL_B = 9902005003L;
    private static final long GOAL_CANCELLED = 9902005004L;
    private static final long LEVEL_A = 9902007001L;
    private static final long ITEM_A1 = 9902008001L;
    private static final long REVIEW_1 = 9902009001L;
    private static final long REVIEW_PENDING = 9902009002L;
    private static final long REVIEW_ITEM_1 = 9902009101L;
    private static final long REVIEW_ITEM_2 = 9902009102L;
    private static final long ASSESS_BASE = 9902009501L;
    private static final long ASSESS_CURRENT = 9902009502L;
    private static final long OBS_1 = 9902009601L;

    @Autowired
    private IFocusReportService reportService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ReportPdfBuilder reportPdfBuilder;

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_report where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_stage_review_item where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_stage_review where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_schedule where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_session where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_goal where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_observation where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assessment where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assess_task where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child_member where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_level where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_dimension where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_user where tenant_id in (?, ?)", T, OTHER);
    }

    @BeforeEach
    void setUp() {
        cleanup();
        seed();
    }

    private void seed() {
        insertUser(ADMIN, T, "t21_admin", "机构管理员");
        insertUser(TEACHER_A, T, "t21_teacher_a", "教师甲");
        insertUser(TEACHER_B, T, "t21_teacher_b", "教师乙");
        insertUser(OTHER_ADMIN, OTHER, "t21_other_admin", "对照机构管理员");

        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, status, "
            + "del_flag, create_time) values (9902007501, ?, 'D-R-A', '注意力', 1, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, status, "
            + "del_flag, create_time) values (9902007502, ?, 'D-R-B', '视觉追踪', 2, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, "
            + "guide_text, result_options, score_rule, weight, level_code, sort_order, status, del_flag, create_time) "
            + "values (9902007601, ?, 'D-R-A', 'T21-A1', '注意力观察任务', '1.0', '指导语', '1,2,3,4', 'LEVEL', 4.00, "
            + "'L1', 1, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, "
            + "guide_text, result_options, score_rule, weight, level_code, sort_order, status, del_flag, create_time) "
            + "values (9902007602, ?, 'D-R-B', 'T21-B1', '视觉追踪观察任务', '1.0', '指导语', '1,2,3,4', 'LEVEL', 6.00, "
            + "'L1', 2, '0', '0', now())", T);

        insertChild(CHILD_A, T, "C-T21-A", "报告测试儿童甲");
        insertChild(CHILD_B, T, "C-T21-B", "报告测试儿童乙");
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T21-C', '对照机构儿童', '1', '2018-01-01', 9902013001, '1', '1', '0', '1', '0', now())",
            CHILD_OTHER, OTHER);
        insertMember(9902002001L, T, CHILD_A, TEACHER_A);
        insertMember(9902002002L, T, CHILD_B, TEACHER_B);
        insertConsent(9902003001L, T, "CT-T21-A", CHILD_A, LocalDate.now().plusDays(30));
        insertConsent(9902003002L, T, "CT-T21-B", CHILD_B, LocalDate.now().plusDays(30));

        insertLevel(LEVEL_A, T, "LV-T21-1", "视觉追踪 L1");
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
                + "is_current, cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, create_time) "
                + "values (?, ?, 'IEP-T21-001', ?, '1', 2, '1', '2026-01-01', '2026-12-31', '4', ?, 'T21 测试计划', '0', now())",
            PLAN_A, T, CHILD_A, ASSESS_BASE);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, del_flag, create_time) values (?, ?, ?, 'G-01', '1', 'D-R-A', "
            + "'长期目标：提升注意力', '1', 0, '0', now())", GOAL_LONG, T, PLAN_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, baseline_value, target_value, measure_method, measure_freq, start_date, "
            + "end_date, del_flag, create_time) values (?, ?, ?, 'G-02', '2', 'D-R-A', '短期目标：独立完成视觉追踪', "
            + "'2', 1, '2轮', '5轮', '2', '每周', '2026-01-01', '2026-12-31', '0', now())", GOAL_A, T, PLAN_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, baseline_value, target_value, measure_method, measure_freq, start_date, "
            + "end_date, del_flag, create_time) values (?, ?, ?, 'G-03', '2', 'D-R-B', '短期目标：延长专注时长', "
            + "'2', 2, '3分钟', '10分钟', '3', '每月', '2026-01-01', '2026-12-31', '0', now())", GOAL_B, T, PLAN_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, del_flag, create_time) values (?, ?, ?, 'G-04', '2', 'D-R-A', "
            + "'已取消目标不应出现', '6', 3, '0', now())", GOAL_CANCELLED, T, PLAN_A);

        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, "
                + "assess_date, assessor_id, status, dim_scores_json, total_score, data_source, del_flag, create_time) "
                + "values (?, ?, 'AS-T21-0001', ?, '1', '2026-01-15', ?, '3', '{\"D-R-A\":2.0,\"D-R-B\":3.0}', 5.00, "
                + "'1', '0', now())", ASSESS_BASE, T, CHILD_A, TEACHER_A);
        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, "
                + "assess_date, assessor_id, status, dim_scores_json, total_score, data_source, del_flag, create_time) "
                + "values (?, ?, 'AS-T21-0002', ?, '2', '2026-05-15', ?, '3', '{\"D-R-A\":3.2,\"D-R-B\":4.8}', 8.00, "
                + "'1', '0', now())", ASSESS_CURRENT, T, CHILD_A, TEACHER_A);

        jdbcTemplate.update("insert into focus_training_plan (id, tenant_id, plan_item_no, plan_id, plan_version, goal_id, "
                + "child_id, level_id, weekly_times, minutes, implementer_id, place, start_date, end_date, status, "
                + "exec_status, change_flag, remark, del_flag, create_time) "
                + "values (?, ?, 'TP-T21-001', ?, 2, ?, ?, ?, 3, 15, ?, '训练室', '2026-01-01', '2026-12-31', "
                + "'1', '1', '0', null, '0', now())",
            ITEM_A1, T, PLAN_A, GOAL_A, CHILD_A, LEVEL_A, TEACHER_A);

        insertSession(9902006001L, T, "T21-S1", CHILD_A, PLAN_A, ITEM_A1, GOAL_A, LEVEL_A,
            LocalDateTime.of(2026, 5, 12, 10, 0), 600, "1", "1");
        insertSession(9902006002L, T, "T21-S2", CHILD_A, PLAN_A, ITEM_A1, GOAL_B, LEVEL_A,
            LocalDateTime.of(2026, 5, 14, 9, 0), 300, "1", "2");
        insertSession(9902006003L, T, "T21-S3", CHILD_A, PLAN_A, ITEM_A1, GOAL_A, LEVEL_A,
            LocalDateTime.of(2026, 6, 2, 9, 0), 300, "1", "1");

        insertSchedule(9902006501L, T, CHILD_A, ITEM_A1, LocalDate.of(2026, 5, 12), "1");
        insertSchedule(9902006502L, T, CHILD_A, ITEM_A1, LocalDate.of(2026, 5, 13), "4");

        jdbcTemplate.update("insert into focus_stage_review (id, tenant_id, review_no, plan_id, plan_version, child_id, "
                + "review_date, reviewer_id, status, overall_rate, comment, del_flag, create_time) "
                + "values (?, ?, 'SM-T21-001', ?, 2, ?, '2026-05-16', ?, '2', 0.75, '阶段进步明显', '0', now())",
            REVIEW_1, T, PLAN_A, CHILD_A, TEACHER_A);
        jdbcTemplate.update("insert into focus_stage_review (id, tenant_id, review_no, plan_id, plan_version, child_id, "
                + "review_date, reviewer_id, status, del_flag, create_time) "
                + "values (?, ?, 'SM-T21-002', ?, 2, ?, '2026-05-17', ?, '1', '0', now())",
            REVIEW_PENDING, T, PLAN_A, CHILD_A, TEACHER_A);
        jdbcTemplate.update("insert into focus_stage_review_item (id, tenant_id, review_id, goal_id, goal_desc, "
                + "achieve_level, basis, suggestion, sort_order, create_time) "
                + "values (?, ?, ?, ?, '短期目标：独立完成视觉追踪', '1', '能独立完成', '继续保持', 1, now())",
            REVIEW_ITEM_1, T, REVIEW_1, GOAL_A);
        jdbcTemplate.update("insert into focus_stage_review_item (id, tenant_id, review_id, goal_id, goal_desc, "
                + "achieve_level, basis, suggestion, sort_order, create_time) "
                + "values (?, ?, ?, ?, '短期目标：延长专注时长', '2', '部分完成', '增加频次', 2, now())",
            REVIEW_ITEM_2, T, REVIEW_1, GOAL_B);

        jdbcTemplate.update("insert into focus_observation (id, tenant_id, child_id, scene, tags, content, obs_time, "
                + "recorder_id, data_source, del_flag, create_time) "
                + "values (?, ?, ?, '1', '1,3', '课堂观察注意力集中', '2026-05-13 10:00:00', ?, '2', '0', now())",
            OBS_1, T, CHILD_A, TEACHER_A);
    }

    @Test
    @DisplayName("生成：数据齐备校验 40907、快照字段、编号、来源标识与审计")
    void generateSnapshotAndMissingData() {
        FocusReportGenerateBo missing = generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));
        missing.setPlanId(999L);
        missing.setReviewId(999L);
        ServiceException incomplete = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.generate(missing)));
        assertEquals(40907, incomplete.getCode());
        assertTrue(incomplete.getMessage().contains("个别化计划"));
        assertTrue(incomplete.getMessage().contains("已确认阶段评量"));

        // 无训练记录的周期
        ServiceException noTraining = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.generate(generateBo(CHILD_A, PLAN_A, REVIEW_1,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))));
        assertEquals(40907, noTraining.getCode());
        assertTrue(noTraining.getMessage().contains("周期内训练记录"));

        // 未确认阶段评量
        ServiceException unconfirmed = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.generate(generateBo(CHILD_A, PLAN_A, REVIEW_PENDING,
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31)))));
        assertEquals(40907, unconfirmed.getCode());
        assertTrue(unconfirmed.getMessage().contains("已确认阶段评量"));

        // 正常生成
        FocusReportVo vo = asTeacherA(() -> reportService.generate(generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31))));
        assertNotNull(vo.getId());
        assertTrue(vo.getReportNo().startsWith("RP-"));
        assertEquals("0", vo.getStatus());
        assertEquals(2, vo.getPlanVersion());
        assertEquals("报告测试儿童甲", vo.getChildName());
        assertEquals("IEP-T21-001", vo.getPlanNo());
        assertEquals("SM-T21-001", vo.getReviewNo());
        assertEquals(0, vo.getExportCount());
        assertEquals("0", vo.getAiFlag());
        assertTrue(vo.getAssessmentIds().contains(String.valueOf(ASSESS_BASE)));
        assertTrue(vo.getAssessmentIds().contains(String.valueOf(ASSESS_CURRENT)));
        assertEquals("提高", vo.getTrend());
        assertEquals(0, vo.getBaseAvgRatio().compareTo(new java.math.BigDecimal("50.00")));
        assertEquals(0, vo.getCurrentAvgRatio().compareTo(new java.math.BigDecimal("80.00")));

        JSONObject snap = vo.getSnapshot();
        assertNotNull(snap);
        assertEquals("报告测试儿童甲", snap.getJSONObject("child").getStr("name"));
        JSONObject baseRadar = snap.getJSONObject("radar").getJSONObject("base");
        assertEquals(0, baseRadar.getBigDecimal("D-R-A").compareTo(new java.math.BigDecimal("50.00")));
        assertEquals(0, baseRadar.getBigDecimal("D-R-B").compareTo(new java.math.BigDecimal("50.00")));
        JSONObject currentRadar = snap.getJSONObject("radar").getJSONObject("current");
        assertEquals(0, currentRadar.getBigDecimal("D-R-A").compareTo(new java.math.BigDecimal("80.00")));
        assertEquals(0, currentRadar.getBigDecimal("D-R-B").compareTo(new java.math.BigDecimal("80.00")));
        JSONArray goals = snap.getJSONArray("goalAchievement");
        assertEquals(3, goals.size(), "长期目标 + 两个短期目标，排除已取消目标");
        assertEquals("1", goals.getJSONObject(0).getStr("goalType"));
        assertEquals("1", goals.getJSONObject(1).getStr("achieveLevel"));
        assertEquals("达成", goals.getJSONObject(1).getStr("achieveLabel"));
        assertEquals("2", goals.getJSONObject(2).getStr("achieveLevel"));
        assertEquals("部分达成", goals.getJSONObject(2).getStr("achieveLabel"));
        JSONObject training = snap.getJSONObject("training");
        assertEquals(2, training.getInt("sessions"));
        assertEquals(15, training.getInt("totalMinutes"));
        assertEquals(0, training.getBigDecimal("attendanceRate").compareTo(new java.math.BigDecimal("0.5000")));
        assertEquals(1, snap.getJSONObject("observations").getInt("count"));
        assertEquals("提高", snap.getStr("trend"));
        assertEquals("本评估为能力表现观察，不作为医学诊断依据", snap.getStr("disclaimer"));
        List<String> legend = snap.getJSONArray("dataSourceLegend").toList(String.class);
        assertTrue(legend.contains("真实采集"));
        assertTrue(legend.contains("人工录入"));
        assertTrue(legend.contains("专业观察"));
        assertTrue(snap.getStr("suggestions").contains("趋势：提高"));

        assertEquals(1, count("select count(*) from focus_report where tenant_id = ? and id = ? and status = '0' "
            + "and export_count = 0", T, vo.getId()));
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and module = 'report' "
            + "and action = 'generate' and obj_id = ?", T, String.valueOf(vo.getId())));

        // 同一评量存在有效报告时禁止重复生成
        FocusReportGenerateBo duplicate = generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.generate(duplicate))).getCode());
    }

    @Test
    @DisplayName("草稿编辑 / 提交 / 签发封存 / 作废 / 更正编号（-C1）与状态机")
    void lifecycleDraftSubmitSignInvalidateCorrection() {
        FocusReportVo created = asTeacherA(() -> reportService.generate(generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31))));

        // 草稿编辑 + 禁用词拦截
        FocusReportDraftBo draft = new FocusReportDraftBo();
        draft.setId(created.getId());
        draft.setSuggestions("调整后建议：增加视觉追踪训练频次，保持每周记录。");
        draft.setRemark("教师复核草稿");
        FocusReportVo edited = asTeacherA(() -> reportService.updateDraft(draft));
        assertEquals("调整后建议：增加视觉追踪训练频次，保持每周记录。", edited.getSuggestions());
        assertEquals("调整后建议：增加视觉追踪训练频次，保持每周记录。", edited.getSnapshot().getStr("suggestions"));
        assertEquals("教师复核草稿", edited.getRemark());
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and module = 'report' "
            + "and action = 'edit' and obj_id = ?", T, String.valueOf(created.getId())));
        FocusReportDraftBo dirty = new FocusReportDraftBo();
        dirty.setId(created.getId());
        dirty.setSuggestions("该方案可以治愈儿童注意力问题");
        assertEquals(40022, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.updateDraft(dirty))).getCode());

        // 作废草稿 / 签发草稿拒绝 40904
        FocusReportInvalidateBo invalid = new FocusReportInvalidateBo();
        invalid.setReason("测试");
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.invalidate(created.getId(), invalid))).getCode());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.sign(created.getId(), null))).getCode());

        // 提交审核
        FocusReportVo submitted = asTeacherA(() -> reportService.submit(created.getId()));
        assertEquals("1", submitted.getStatus());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.submit(created.getId()))).getCode());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.updateDraft(draft))).getCode());

        // 签发：非法签发人拒绝；正常签发写入签名与时间戳并封存快照
        FocusReportSignBo badSigner = new FocusReportSignBo();
        badSigner.setSignedBy(123456789L);
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.sign(created.getId(), badSigner))).getCode());
        FocusReportSignBo signBo = new FocusReportSignBo();
        signBo.setSignedBy(ADMIN);
        FocusReportVo signed = asAdmin(() -> reportService.sign(created.getId(), signBo));
        assertEquals("2", signed.getStatus());
        assertEquals(ADMIN, signed.getSignedBy());
        assertEquals("机构管理员", signed.getSignedByName());
        assertNotNull(signed.getSignedAt());
        JSONObject signature = signed.getSnapshot().getJSONObject("signature");
        assertEquals("机构管理员", signature.getStr("signedBy"));
        assertTrue(signature.getStr("signedAt").matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));
        String frozen = jdbcTemplate.queryForObject(
            "select snapshot_json from focus_report where tenant_id = ? and id = ?", String.class, T, created.getId());

        // 签发后不可改 / 重复签发 40904
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.updateDraft(draft))).getCode());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.sign(created.getId(), signBo))).getCode());
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and module = 'report' "
            + "and action = 'sign' and obj_id = ?", T, String.valueOf(created.getId())));

        // 作废：原因必填；作废后快照保持不变
        FocusReportInvalidateBo blank = new FocusReportInvalidateBo();
        blank.setReason("  ");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.invalidate(created.getId(), blank))).getCode());
        FocusReportInvalidateBo reason = new FocusReportInvalidateBo();
        reason.setReason("评量数据更正，重新出具");
        FocusReportVo invalidated = asAdmin(() -> reportService.invalidate(created.getId(), reason));
        assertEquals("3", invalidated.getStatus());
        assertEquals("评量数据更正，重新出具", invalidated.getInvalidReason());
        assertEquals(frozen, jdbcTemplate.queryForObject(
            "select snapshot_json from focus_report where tenant_id = ? and id = ?", String.class, T, created.getId()),
            "作废不改变已封存快照");
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.invalidate(created.getId(), reason))).getCode());

        // 更正版：编号追加 -C1，origin_report_id 指向原报告
        FocusReportGenerateBo correction = generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));
        correction.setOriginReportId(created.getId());
        FocusReportVo corrected = asAdmin(() -> reportService.generate(correction));
        assertEquals(created.getReportNo() + "-C1", corrected.getReportNo());
        assertEquals(created.getId(), corrected.getOriginReportId());
        assertEquals(created.getReportNo(), corrected.getOriginReportNo());
        assertEquals("0", corrected.getStatus());
        assertNull(corrected.getSignedBy());

        // 非作废报告不可作为更正来源
        FocusReportGenerateBo wrongOrigin = generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));
        wrongOrigin.setOriginReportId(corrected.getId());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.generate(wrongOrigin))).getCode());
    }

    @Test
    @DisplayName("校验、时间范围 40908、数据范围 40303、跨租户 404 与列表筛选")
    void validationScopeAndList() {
        FocusReportGenerateBo reverse = generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 31), LocalDate.of(2026, 5, 1));
        assertEquals(40908, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.generate(reverse))).getCode());
        FocusReportGenerateBo nullPeriod = generateBo(CHILD_A, PLAN_A, REVIEW_1, null, null);
        assertEquals(40908, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.generate(nullPeriod))).getCode());

        // 教师乙无权访问儿童甲；跨租户不可见
        FocusReportGenerateBo boA = generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> reportService.generate(boA))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> reportService.generate(boA))).getCode());

        FocusReportVo created = asTeacherA(() -> reportService.generate(boA));
        ServiceException teacherBEx = assertThrows(ServiceException.class,
            () -> asTeacherB(() -> reportService.queryDetail(created.getId())));
        assertEquals(40303, teacherBEx.getCode());
        ServiceException otherEx = assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> reportService.queryDetail(created.getId())));
        assertEquals(404, otherEx.getCode());
        // 教师乙列表为空；教师甲可见；管理员可见；关键词按儿童姓名 / 报告编号
        var teacherB = asTeacherB(() -> reportService.queryPageList(null, null, null, null, new PageQuery(20, 1)));
        assertEquals(0, teacherB.getTotal());
        var byName = asTeacherA(() -> reportService.queryPageList(null, null, null, "儿童甲", new PageQuery(20, 1)));
        assertEquals(1, byName.getTotal());
        var byNo = asAdmin(() -> reportService.queryPageList(CHILD_A, "0", "1", created.getReportNo(),
            new PageQuery(20, 1)));
        assertEquals(1, byNo.getTotal());
        assertEquals("提高", byNo.getRows().get(0).getTrend());
        assertNull(byNo.getRows().get(0).getSnapshot(), "列表不返回完整快照");
        var byStatus = asAdmin(() -> reportService.queryPageList(null, "2", null, null, new PageQuery(20, 1)));
        assertEquals(0, byStatus.getTotal());
        var other = asOtherAdmin(() -> reportService.queryPageList(null, null, null, null, new PageQuery(20, 1)));
        assertEquals(0, other.getTotal());

        // 非法筛选参数
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.queryPageList(null, "9", null, null, new PageQuery(20, 1)))).getCode());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.queryPageList(null, null, "9", null, new PageQuery(20, 1)))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.queryDetail(999999L))).getCode());
    }

    @Test
    @DisplayName("导出校验、双模板 PDF 水印/合规与合规声明、历史趋势按周期排序（排除草稿/作废）")
    void exportValidationTrendAndPdfBuilder() {
        FocusReportVo created = asTeacherA(() -> reportService.generate(generateBo(CHILD_A, PLAN_A, REVIEW_1,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31))));
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.exportReport(created.getId(), "standard"))).getCode());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> reportService.exportReport(created.getId(), "unknown"))).getCode());
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> reportService.exportReport(created.getId(), "standard"))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> reportService.exportReport(created.getId(), "standard"))).getCode());

        asTeacherA(() -> reportService.submit(created.getId()));
        FocusReportSignBo signBo = new FocusReportSignBo();
        signBo.setSignedBy(ADMIN);
        FocusReportVo signed = asAdmin(() -> reportService.sign(created.getId(), signBo));
        assertEquals("2", signed.getStatus());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.exportReport(created.getId(), "bad"))).getCode());
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> reportService.exportReport(created.getId(), "parent"))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> reportService.exportReport(created.getId(), "parent"))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.exportReport(999999L, "standard"))).getCode());

        // 双模板 PDF Builder：标准版 / 家长版均可生成且内容不同、含水印与合规声明代码路径
        FocusReport entity = new FocusReport();
        entity.setId(created.getId());
        entity.setReportNo(signed.getReportNo());
        entity.setReportType(signed.getReportType());
        entity.setPeriodStart(signed.getPeriodStart());
        entity.setPeriodEnd(signed.getPeriodEnd());
        entity.setPlanVersion(signed.getPlanVersion());
        entity.setSuggestions(signed.getSuggestions());
        entity.setRemark("测试备注");
        String watermark = "测试机构 | 2026-12-22 10:00:00 | 操作人:机构管理员 | 版本:标准版·计划V2 | AI-IEP";
        byte[] standardPdf = reportPdfBuilder.buildPdf(entity, signed.getSnapshot(), "standard", watermark);
        byte[] parentPdf = reportPdfBuilder.buildPdf(entity, signed.getSnapshot(), "parent",
            watermark.replace("标准版", "家长版"));
        assertTrue(standardPdf.length > 1500, "标准版 PDF 应有实质内容");
        assertTrue(parentPdf.length > 1500, "家长版 PDF 应有实质内容");
        assertEquals("%PDF", new String(standardPdf, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
        assertEquals("%PDF", new String(parentPdf, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
        assertTrue(standardPdf.length > parentPdf.length, "标准版信息更完整，应大于家长版");

        // 趋势：草稿/待审核/作废不应计入；仅已签发报告按周期升序
        FocusReportTrendVo emptyTrend = asAdmin(() -> reportService.queryTrend(CHILD_B));
        assertEquals(0, emptyTrend.getReportCount());
        assertTrue(emptyTrend.getPoints().isEmpty());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.queryTrend(null))).getCode());
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> reportService.queryTrend(CHILD_A))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> reportService.queryTrend(CHILD_A))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asAdmin(() -> reportService.queryTrend(999999L))).getCode());

        FocusReportTrendVo one = asAdmin(() -> reportService.queryTrend(CHILD_A));
        assertEquals(1, one.getReportCount());
        assertEquals("报告测试儿童甲", one.getChildName());
        List<String> dimCodes = one.getDimensionCodes();
        assertTrue(dimCodes.containsAll(List.of("D-R-A", "D-R-B")));
        assertEquals("注意力", one.getDimensionNames().get("D-R-A"));
        var p1 = one.getPoints().get(0);
        assertEquals(signed.getId(), p1.getReportId());
        assertEquals("提高", p1.getTrend());
        assertEquals("机构管理员", p1.getSignedByName());
        assertEquals(0, p1.getCurrentRatios().get("D-R-A").compareTo(new java.math.BigDecimal("80.00")));
        assertEquals(0, p1.getBaseRatios().get("D-R-A").compareTo(new java.math.BigDecimal("50.00")));

        // 克隆一条更晚周期的已签发报告与一条已作废报告，验证排序与过滤
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, report_type, plan_id, "
            + "plan_version, assessment_ids, review_id, period_start, period_end, status, snapshot_json, suggestions, "
            + "ai_flag, signed_by, signed_at, export_count, remark, del_flag, create_dept, create_by, create_time) "
            + "select 9902009702, tenant_id, 'RP-T22-0002', child_id, report_type, plan_id, plan_version, "
            + "assessment_ids, review_id, '2026-06-01', '2026-07-31', '2', "
            + "json_set(snapshot_json, '$.trendDetail.currentAvgRatio', 90, '$.trendDetail.delta', 40), "
            + "suggestions, ai_flag, signed_by, '2026-06-20 10:00:00', 0, remark, '0', create_dept, create_by, now() "
            + "from focus_report where tenant_id = ? and id = ?", T, created.getId());
        jdbcTemplate.update("insert into focus_report (id, tenant_id, report_no, child_id, report_type, plan_id, "
            + "plan_version, assessment_ids, review_id, period_start, period_end, status, snapshot_json, suggestions, "
            + "ai_flag, signed_by, signed_at, export_count, remark, del_flag, create_dept, create_by, create_time) "
            + "select 9902009703, tenant_id, 'RP-T22-0003', child_id, report_type, plan_id, plan_version, "
            + "assessment_ids, review_id, '2026-07-01', '2026-08-31', '3', "
            + "json_set(snapshot_json, '$.trendDetail.currentAvgRatio', 95), "
            + "suggestions, ai_flag, signed_by, '2026-07-20 10:00:00', 0, remark, '0', create_dept, create_by, now() "
            + "from focus_report where tenant_id = ? and id = ?", T, created.getId());

        FocusReportTrendVo two = asAdmin(() -> reportService.queryTrend(CHILD_A));
        assertEquals(2, two.getReportCount(), "已作废报告不计入趋势");
        assertEquals(2, two.getPoints().size());
        assertEquals("2026-05-31", two.getPoints().get(0).getPeriodEnd().toString());
        assertEquals("2026-07-31", two.getPoints().get(1).getPeriodEnd().toString());
        assertEquals("RP-T22-0002", two.getPoints().get(1).getReportNo());
        assertEquals(0, two.getPoints().get(1).getCurrentAvgRatio().compareTo(new java.math.BigDecimal("90")));
    }

    // ==================== 工具 ====================

    private FocusReportGenerateBo generateBo(long childId, long planId, long reviewId, LocalDate start, LocalDate end) {
        FocusReportGenerateBo bo = new FocusReportGenerateBo();
        bo.setChildId(childId);
        bo.setPlanId(planId);
        bo.setReviewId(reviewId);
        bo.setPeriodStart(start);
        bo.setPeriodEnd(end);
        return bo;
    }

    private <R> R asTeacherA(Supplier<R> body) {
        return asUser(T, TEACHER_A, false, body);
    }

    private <R> R asTeacherB(Supplier<R> body) {
        return asUser(T, TEACHER_B, false, body);
    }

    private <R> R asAdmin(Supplier<R> body) {
        return asUser(T, ADMIN, true, body);
    }

    private <R> R asOtherAdmin(Supplier<R> body) {
        return asUser(OTHER, OTHER_ADMIN, true, body);
    }

    private <R> R asUser(String tenant, long userId, boolean admin, Supplier<R> body) {
        try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
            mocked.when(LoginHelper::getUserId).thenReturn(userId);
            mocked.when(LoginHelper::isSuperAdmin).thenReturn(admin);
            mocked.when(LoginHelper::isTenantAdmin).thenReturn(admin);
            mocked.when(LoginHelper::isLogin).thenReturn(false);
            mocked.when(LoginHelper::getLoginUser).thenReturn(null);
            return TenantHelper.dynamic(tenant, body);
        }
    }

    private int count(String sql, Object... args) {
        Integer n = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private void insertUser(long id, String tenant, String username, String nick) {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, ?, ?, '0', '0', now())", id, tenant, username, nick);
    }

    private void insertChild(long id, String tenant, String no, String name) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', '2018-01-01', ?, '1', '1', '0', '1', '0', now())",
            id, tenant, no, name, DEPT);
    }

    private void insertMember(long id, String tenant, long childId, long userId) {
        jdbcTemplate.update("insert into focus_child_member (id, tenant_id, child_id, user_id, member_role, is_primary, "
            + "del_flag, create_time) values (?, ?, ?, ?, '1', '1', '0', now())", id, tenant, childId, userId);
    }

    private void insertConsent(long id, String tenant, String no, long childId, LocalDate expire) {
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, "
                + "signer_name, sign_time, expire_date, status, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', 1, '测试监护人', now(), ?, '1', '0', now())",
            id, tenant, no, childId, java.sql.Date.valueOf(expire));
    }

    private void insertLevel(long id, String tenant, String code, String name) {
        jdbcTemplate.update("insert into focus_level (id, tenant_id, level_code, level_name, dimensions, difficulty, "
                + "play_desc, duration_sec, age_range, asset_version, game_type, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, ?, 'D-R-A', '2', '追踪目标', 300, '4-9', 'v1', '2d_touch', '1', 1, '0', now())",
            id, tenant, code, name);
    }

    private void insertSession(long id, String tenant, String sessionNo, long childId, long planId, long itemId,
                               Long goalId, long levelId, LocalDateTime start, int durationSec, String status,
                               String dataSource) {
        jdbcTemplate.update("insert into focus_training_session (id, tenant_id, session_id, child_id, plan_id, "
                + "plan_item_id, goal_id, level_id, start_time, end_time, duration_sec, status, source, operator_id, "
                + "offline_flag, duration_exceeded, data_source, create_time) values "
                + "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '2', ?, '0', '0', ?, now())",
            id, tenant, sessionNo, childId, planId, itemId, goalId, levelId,
            Timestamp.valueOf(start), Timestamp.valueOf(start.plusSeconds(durationSec)),
            durationSec, status, TEACHER_A, dataSource);
    }

    private void insertSchedule(long id, String tenant, long childId, long itemId, LocalDate date, String att) {
        jdbcTemplate.update("insert into focus_schedule (id, tenant_id, child_id, plan_item_id, plan_date, start_time, "
                + "end_time, implementer_id, attendance, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, '09:00', '10:00', ?, ?, '0', now())",
            id, tenant, childId, itemId, java.sql.Date.valueOf(date), TEACHER_A, att);
    }
}

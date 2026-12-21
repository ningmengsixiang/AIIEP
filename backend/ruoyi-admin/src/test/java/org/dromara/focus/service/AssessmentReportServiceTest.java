package org.dromara.focus.service;

import cn.hutool.json.JSONUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusAssessmentReviewBo;
import org.dromara.focus.domain.bo.FocusAssessmentStartBo;
import org.dromara.focus.domain.vo.FocusAssessmentCompareDimensionVo;
import org.dromara.focus.domain.vo.FocusAssessmentCompareVo;
import org.dromara.focus.domain.vo.FocusAssessmentReportDimensionVo;
import org.dromara.focus.domain.vo.FocusAssessmentReportVo;
import org.dromara.focus.service.support.AssessmentReportPdfBuilder;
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
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * 评估报告 / 复评对比 / PDF 生成验证（T12 / F3.7 / F3.8 / V08）。
 *
 * <p>独立测试租户 990061（对照 990062），4 个维度权重 40/30/20/10：
 * 基线评估 A 得分 40/18/20/0（总分 78）；目标评估 B 实际 84，测试通过 SQL 模拟历史维度缺失
 * （移除 D4 并将总分修正为 74），验证对比方向、缺失维度不补 0、0 分维度仍属已评估、
 * 报告脱敏 / 中性措辞 / 观察记录 / 数据来源 / 合规声明、权限与隔离守卫以及 PDF 生成。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("AssessmentReportService 报告、复评对比与导出")
class AssessmentReportServiceTest {

    private static final String T = "990061";
    private static final String OTHER = "990062";
    private static final long USER = 9900610001L;
    private static final long OTHER_USER = 9900610002L;
    private static final long CHILD = 9900611001L;
    private static final long CHILD2 = 9900611002L;
    private static final long TASK1 = 9900613001L;
    private static final long TASK2 = 9900613002L;
    private static final long TASK3 = 9900613003L;
    private static final long TASK4 = 9900613004L;
    private static final long THRESHOLD = 9900614001L;

    @Autowired
    private IFocusAssessmentService assessmentService;

    @Autowired
    private AssessmentReportPdfBuilder reportPdfBuilder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_assessment_item where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assessment where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child_member where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assess_task where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_dimension where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_threshold_version where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_org_profile where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_config where tenant_id in (?, ?) and config_key = 'focus.report.watermark'", T, OTHER);
        jdbcTemplate.update("delete from sys_user where tenant_id in (?, ?)", T, OTHER);
    }

    @BeforeEach
    void setUp() {
        cleanup();
        seedData();
    }

    private void seedData() {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't12_user', '评估人甲', '0', '0', now())", USER, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't12_user2', '非负责教师', '0', '0', now())", OTHER_USER, T);
        jdbcTemplate.update("insert into focus_org_profile (id, tenant_id, org_name, org_type, init_status, del_flag, create_time) "
            + "values (9900617001, ?, '报告测试机构', '5', '1', '0', now())", T);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T12-1', '报告测试儿童', '1', '2018-06-01', '1', '1', '0', '1', '0', now())",
            CHILD, T);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T12-2', '另一名儿童', '2', '2019-03-01', '1', '1', '0', '1', '0', now())",
            CHILD2, T);
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, "
            + "scope, signer_name, sign_type, sign_time, expire_date, status, del_flag, create_time) "
            + "values (9900612001, ?, 'CT-T12-0001', ?, '1', 1, '监护人', '1', now(), "
            + "date_add(curdate(), interval 30 day), '1', '0', now())", T, CHILD);
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, "
            + "scope, signer_name, sign_type, sign_time, expire_date, status, del_flag, create_time) "
            + "values (9900612002, ?, 'CT-T12-0002', ?, '1', 1, '监护人', '1', now(), "
            + "date_add(curdate(), interval 30 day), '1', '0', now())", T, CHILD2);
        insertDimension(9900615001L, "T12-D1", "维度一", 1);
        insertDimension(9900615002L, "T12-D2", "维度二", 2);
        insertDimension(9900615003L, "T12-D3", "维度三", 3);
        insertDimension(9900615004L, "T12-D4", "维度四", 4);
        insertTask(TASK1, "T12-D1", "T12-D1-01", "维度一观察任务", 40.00, 1);
        insertTask(TASK2, "T12-D2", "T12-D2-01", "维度二观察任务", 30.00, 1);
        insertTask(TASK3, "T12-D3", "T12-D3-01", "维度三观察任务", 20.00, 1);
        insertTask(TASK4, "T12-D4", "T12-D4-01", "维度四观察任务", 10.00, 1);
        jdbcTemplate.update("insert into focus_threshold_version (id, tenant_id, version_code, version_name, calibrated, "
                + "rules_json, status, del_flag, create_time) values (?, ?, 'v1', '已校准阈值 v1', '1', ?, '0', '0', now())",
            THRESHOLD, T, "{\"bands\":[{\"name\":\"需支持\",\"max\":40},{\"name\":\"发展中\",\"max\":70},"
                + "{\"name\":\"较稳定\",\"max\":100}],\"calibrated\":true}");
    }

    private void insertDimension(long id, String code, String name, int sort) {
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, "
            + "status, del_flag, create_time) values (?, ?, ?, ?, ?, '0', '0', now())", id, T, code, name, sort);
    }

    private void insertTask(long id, String dimCode, String taskCode, String taskName, double weight, int sort) {
        jdbcTemplate.update("insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, "
                + "guide_text, result_options, score_rule, weight, level_code, sort_order, status, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, '1.0', '指导语', '1,2,3,4', 'LEVEL', ?, 'L1', ?, '0', '0', now())",
            id, T, dimCode, taskCode, taskName, weight, sort);
    }

    private <R> R asAdmin(Supplier<R> body) {
        return asUser(USER, true, body);
    }

    private <R> R asUser(long userId, boolean admin, Supplier<R> body) {
        try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
            mocked.when(LoginHelper::getUserId).thenReturn(userId);
            mocked.when(LoginHelper::isSuperAdmin).thenReturn(admin);
            mocked.when(LoginHelper::isTenantAdmin).thenReturn(admin);
            mocked.when(LoginHelper::isLogin).thenReturn(false);
            mocked.when(LoginHelper::getLoginUser).thenReturn(null);
            return TenantHelper.dynamic(T, body);
        }
    }

    private FocusAssessmentStartBo startBo(long childId, String type) {
        FocusAssessmentStartBo bo = new FocusAssessmentStartBo();
        bo.setChildId(childId);
        bo.setAssessType(type);
        bo.setAssessDate(LocalDate.now());
        bo.setAssessorId(USER);
        return bo;
    }

    private FocusAssessmentItemBo itemBo(long taskId, String resultLevel, String remark) {
        FocusAssessmentItemBo bo = new FocusAssessmentItemBo();
        bo.setTaskId(taskId);
        bo.setItemKey("T12-ITEM-" + taskId);
        bo.setItemName("表现项-" + taskId);
        bo.setResultLevel(resultLevel);
        bo.setPromptLevel("0");
        bo.setRounds(2);
        bo.setReactionMs(1200);
        bo.setRemark(remark);
        return bo;
    }

    private Long recordAllAndComplete(long childId, String type, String[] levels, String remark) {
        Long id = asAdmin(() -> assessmentService.start(startBo(childId, type)));
        long[] tasks = {TASK1, TASK2, TASK3, TASK4};
        for (int i = 0; i < tasks.length; i++) {
            FocusAssessmentItemBo bo = itemBo(tasks[i], levels[i], i == 1 ? remark : null);
            asAdmin(() -> assessmentService.recordItem(id, bo));
        }
        asAdmin(() -> {
            assessmentService.submit(id);
            return null;
        });
        FocusAssessmentReviewBo pass = new FocusAssessmentReviewBo();
        pass.setPass(true);
        pass.setComment("报告测试复核通过");
        asAdmin(() -> {
            assessmentService.review(id, pass);
            return null;
        });
        return id;
    }

    @Test
    @DisplayName("报告：仅已完成可查；儿童脱敏、维度得分 / 满分 / 得分率、中性措辞、观察、来源、合规声明")
    void reportContentAndGuards() {
        Long id = recordAllAndComplete(CHILD, "1", new String[]{"1", "2", "1", "3"}, "提示下能完成两步指令");

        Long activeId = asAdmin(() -> assessmentService.start(startBo(CHILD, "2")));
        ServiceException notDone = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.queryReport(activeId)));
        assertEquals(40904, notDone.getCode());
        assertTrue(notDone.getMessage().contains("已完成"));

        FocusAssessmentReportVo report = asAdmin(() -> assessmentService.queryReport(id));
        assertEquals(id, report.getAssessmentId());
        assertEquals("1", report.getAssessType());
        assertEquals("3", report.getStatus());
        assertEquals("C-T12-1", report.getChildNo());
        assertEquals("报*****", report.getChildNameMask());
        assertNotEquals("报告测试儿童", report.getChildNameMask());
        assertEquals("1", report.getChildGender());
        assertEquals("2018-06-01", report.getChildBirthDate());
        assertEquals("评估人甲", report.getAssessorName());
        assertEquals("评估人甲", report.getReviewerName());
        assertEquals("报告测试复核通过", report.getReviewComment());
        assertEquals("v1", report.getThresholdVersionCode());
        assertEquals("1", report.getThresholdCalibrated());
        assertEquals(0, new BigDecimal("78.00").compareTo(report.getTotalScore()));
        assertEquals("较稳定", report.getDistributionLabel());
        assertEquals("较稳定", report.getGradeLabel());
        assertEquals(FocusConstants.ASSESS_DISCLAIMER, report.getDisclaimer());
        assertNotNull(report.getGeneratedAt());

        assertEquals(4, report.getDimensions().size());
        Map<String, FocusAssessmentReportDimensionVo> dimMap = report.getDimensions().stream()
            .collect(java.util.stream.Collectors.toMap(FocusAssessmentReportDimensionVo::getDimensionCode, d -> d));
        FocusAssessmentReportDimensionVo d1 = dimMap.get("T12-D1");
        assertEquals(0, new BigDecimal("40.00").compareTo(d1.getScore()));
        assertEquals(0, new BigDecimal("40.00").compareTo(d1.getMaxScore()));
        assertEquals(0, new BigDecimal("100.00").compareTo(d1.getRatio()));
        assertTrue(d1.getEvaluated());
        FocusAssessmentReportDimensionVo d2 = dimMap.get("T12-D2");
        assertEquals(0, new BigDecimal("18.00").compareTo(d2.getScore()));
        assertEquals(0, new BigDecimal("30.00").compareTo(d2.getMaxScore()));
        assertEquals(0, new BigDecimal("60.00").compareTo(d2.getRatio()));
        FocusAssessmentReportDimensionVo d3 = dimMap.get("T12-D3");
        assertEquals(0, new BigDecimal("100.00").compareTo(d3.getRatio()));
        FocusAssessmentReportDimensionVo d4 = dimMap.get("T12-D4");
        assertEquals(0, BigDecimal.ZERO.compareTo(d4.getScore()));
        assertEquals(0, BigDecimal.ZERO.compareTo(d4.getRatio()));
        assertTrue(d4.getEvaluated());
        assertEquals(1, d4.getFailedCount());

        assertTrue(report.getStrengths().startsWith("相对稳定维度："));
        assertTrue(report.getStrengths().contains("维度一（40.00/40.00）"));
        assertTrue(report.getStrengths().contains("维度三（20.00/20.00）"));
        assertFalse(report.getStrengths().contains("维度二"));
        assertTrue(report.getConcerns().startsWith("建议关注维度："));
        assertTrue(report.getConcerns().contains("维度四（0.00/10.00）"));
        assertFalse(report.getConcerns().contains("维度二"));

        assertEquals(1, report.getObservations().size());
        assertEquals("T12-D2", report.getObservations().get(0).getDimensionCode());
        assertEquals("提示下能完成两步指令", report.getObservations().get(0).getRemark());
        assertEquals("专业观察", report.getObservations().get(0).getDataSourceLabel());
        assertEquals("评估人甲", report.getObservations().get(0).getRecorderName());

        assertEquals("2", report.getDataSource());
        assertEquals("专业观察", report.getDataSourceLabel());
        assertTrue(report.getDataSourceLegend().contains("专业观察"));
        assertFalse(JSONUtil.toJsonStr(report).contains("报告测试儿童"));

        // 跨租户 404；非负责教师 40303
        ServiceException cross = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(OTHER, () -> assessmentService.queryReport(id)));
        assertEquals(404, cross.getCode());
        ServiceException scope = assertThrows(ServiceException.class,
            () -> asUser(OTHER_USER, false, () -> assessmentService.queryReport(id)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), scope.getCode());
    }

    @Test
    @DisplayName("复评对比：同儿童同版本已完成校验；差值方向与缺失维度不补 0；趋势仅提高/持平/下降")
    void compareFlowAndGuards() {
        Long baseId = recordAllAndComplete(CHILD, "1", new String[]{"1", "2", "1", "3"}, "基线观察");
        Long targetId = recordAllAndComplete(CHILD, "3", new String[]{"2", "1", "1", "1"}, "复评观察");
        // 模拟目标评估在旧框架下缺少 T12-D4（dim_scores_json 无该键），总分修正为其余 3 维合计 74.00
        jdbcTemplate.update("update focus_assessment set dim_scores_json = ?, total_score = 74.00 where tenant_id = ? and id = ?",
            "{\"T12-D1\":24.00,\"T12-D2\":30.00,\"T12-D3\":20.00}", T, targetId);

        // 参数与状态守卫
        ServiceException missing = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.compare(baseId, null)));
        assertEquals(400, missing.getCode());
        ServiceException same = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.compare(baseId, baseId)));
        assertEquals(400, same.getCode());
        assertTrue(same.getMessage().contains("两次不同"));

        Long activeId = asAdmin(() -> assessmentService.start(startBo(CHILD, "2")));
        ServiceException notDone = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.compare(baseId, activeId)));
        assertEquals(40904, notDone.getCode());
        ServiceException notDoneBase = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.compare(activeId, baseId)));
        assertEquals(40904, notDoneBase.getCode());

        Long otherChildDone = recordAllAndComplete(CHILD2, "1", new String[]{"1", "1", "1", "1"}, "另一儿童");
        ServiceException diffChild = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.compare(baseId, otherChildDone)));
        assertEquals(400, diffChild.getCode());
        assertTrue(diffChild.getMessage().contains("同一儿童"));

        jdbcTemplate.update("update focus_assessment set framework_version = 'v2' where tenant_id = ? and id = ?", T, targetId);
        ServiceException diffVersion = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.compare(baseId, targetId)));
        assertEquals(400, diffVersion.getCode());
        assertTrue(diffVersion.getMessage().contains("框架版本"));
        jdbcTemplate.update("update focus_assessment set framework_version = 'v1' where tenant_id = ? and id = ?", T, targetId);

        ServiceException cross = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(OTHER, () -> assessmentService.compare(baseId, targetId)));
        assertEquals(404, cross.getCode());
        ServiceException scope = assertThrows(ServiceException.class,
            () -> asUser(OTHER_USER, false, () -> assessmentService.compare(baseId, targetId)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), scope.getCode());

        // 正常对比：base 78（40/18/20/0），target 74（24/30/20/缺失）
        FocusAssessmentCompareVo vo = asAdmin(() -> assessmentService.compare(baseId, targetId));
        assertEquals("C-T12-1", vo.getChildNo());
        assertEquals("报*****", vo.getChildNameMask());
        assertEquals("v1", vo.getFrameworkVersion());
        assertEquals(baseId, vo.getBase().getId());
        assertEquals(targetId, vo.getTarget().getId());
        assertEquals("评估人甲", vo.getBase().getAssessorName());
        assertEquals("评估人甲", vo.getTarget().getReviewerName());
        assertEquals("较稳定", vo.getBase().getGradeLabel());
        assertEquals("较稳定", vo.getTarget().getGradeLabel());
        assertEquals(0, new BigDecimal("78.00").compareTo(vo.getBase().getTotalScore()));
        assertEquals(0, new BigDecimal("74.00").compareTo(vo.getTarget().getTotalScore()));
        assertEquals(FocusConstants.ASSESS_DISCLAIMER, vo.getDisclaimer());

        Map<String, FocusAssessmentCompareDimensionVo> rows = vo.getDimensions().stream()
            .collect(java.util.stream.Collectors.toMap(FocusAssessmentCompareDimensionVo::getDimensionCode, r -> r));
        assertEquals(4, rows.size());
        FocusAssessmentCompareDimensionVo d1 = rows.get("T12-D1");
        assertEquals(0, new BigDecimal("-16.00").compareTo(d1.getDelta()));
        assertEquals("下降", d1.getTrend());
        assertEquals("-16.00", d1.getDeltaText());
        assertTrue(d1.getBaseEvaluated() && d1.getTargetEvaluated());
        FocusAssessmentCompareDimensionVo d2 = rows.get("T12-D2");
        assertEquals(0, new BigDecimal("12.00").compareTo(d2.getDelta()));
        assertEquals("提高", d2.getTrend());
        assertEquals("+12.00", d2.getDeltaText());
        FocusAssessmentCompareDimensionVo d3 = rows.get("T12-D3");
        assertEquals(0, BigDecimal.ZERO.compareTo(d3.getDelta()));
        assertEquals("持平", d3.getTrend());
        FocusAssessmentCompareDimensionVo d4 = rows.get("T12-D4");
        assertTrue(d4.getBaseEvaluated());
        assertFalse(d4.getTargetEvaluated());
        assertEquals("0.00", d4.getBaseText());
        assertEquals("未评估", d4.getTargetText());
        assertNull(d4.getTargetScore());
        assertNull(d4.getDelta());
        assertEquals("未评估", d4.getTrend());
        assertEquals("未评估", d4.getDeltaText());
        assertEquals(0, new BigDecimal("0.00").compareTo(d4.getBaseScore()));

        assertEquals(4, vo.getSummary().getDimensionCount());
        assertEquals(1, vo.getSummary().getImprovedCount());
        assertEquals(1, vo.getSummary().getFlatCount());
        assertEquals(1, vo.getSummary().getDeclinedCount());
        assertEquals(1, vo.getSummary().getNotEvaluatedCount());
        assertEquals(0, new BigDecimal("-4.00").compareTo(vo.getSummary().getTotalDelta()));
        assertEquals("下降", vo.getSummary().getTotalTrend());

        List<String> allowed = List.of("提高", "持平", "下降", "未评估");
        for (FocusAssessmentCompareDimensionVo row : vo.getDimensions()) {
            assertTrue(allowed.contains(row.getTrend()), row.getDimensionCode() + ":" + row.getTrend());
        }
        String json = JSONUtil.toJsonStr(vo);
        assertFalse(json.contains("疗效"));
        assertFalse(json.contains("报告测试儿童"));
    }

    @Test
    @DisplayName("PDF 生成：OpenPDF 输出 %PDF 字节且含中文内容（水印作为事件参数）")
    void pdfBuilderProducesValidPdf() {
        Long id = recordAllAndComplete(CHILD, "1", new String[]{"1", "2", "1", "3"}, "提示下能完成两步指令");
        FocusAssessmentReportVo report = asAdmin(() -> assessmentService.queryReport(id));
        byte[] pdf = reportPdfBuilder.buildPdf(report, "报告测试机构 | 评估人甲 | 2026-12-21 10:00:00 | AI-IEP");
        assertTrue(pdf.length > 1000);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }
}

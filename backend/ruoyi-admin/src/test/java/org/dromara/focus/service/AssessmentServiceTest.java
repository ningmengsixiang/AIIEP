package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusAssessmentBo;
import org.dromara.focus.domain.bo.FocusAssessmentInvalidateBo;
import org.dromara.focus.domain.bo.FocusAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusAssessmentReviewBo;
import org.dromara.focus.domain.bo.FocusAssessmentStartBo;
import org.dromara.focus.domain.vo.FocusAssessmentDetailVo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusAssessmentVo;
import org.dromara.system.service.ISysConfigService;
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
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * 评估聚合服务验证（T11 / F3.1–F3.9）。
 *
 * <p>使用独立测试租户 990051（对照 990052），用例前后清理该租户的评估、儿童、配置与编号序列；
 * 通过 Mockito 静态注入登录人，验证发起评估同意 / 在训 / 同类型唯一校验、明细增改删、
 * 提交覆盖校验与计分、复核自审开关与退回、作废引用拦截与软删、跨租户隔离及审计。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("AssessmentService 评估聚合与计分")
class AssessmentServiceTest {

    private static final String T = "990051";
    private static final String OTHER = "990052";
    private static final long USER = 9900510001L;
    private static final long OTHER_USER = 9900510002L;
    private static final long CHILD = 9900511001L;
    private static final long TASK1 = 9900513001L;
    private static final long TASK2 = 9900513002L;
    private static final long THRESHOLD = 9900514001L;

    @Autowired
    private IFocusAssessmentService assessmentService;

    @Autowired
    private ISysConfigService sysConfigService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_assessment_item where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assessment where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assessment_item where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child_member where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assess_task where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_dimension where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_threshold_version where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_config where tenant_id in (?, ?) and config_key = 'focus.review.self.allow'", T, OTHER);
        jdbcTemplate.update("delete from sys_user where tenant_id in (?, ?)", T, OTHER);
        try {
            asAdmin(() -> {
                sysConfigService.resetConfigCache();
                return null;
            });
        } catch (Exception ignored) {
        }
    }

    @BeforeEach
    void setUp() {
        cleanup();
        seedData();
    }

    private void seedData() {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't11_user', '评估人甲', '0', '0', now())", USER, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't11_user2', '评估人乙', '0', '0', now())", OTHER_USER, T);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T11-1', '评估测试儿童', '1', '2018-01-01', '1', '1', '0', '1', '0', now())",
            CHILD, T);
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, "
                + "scope, signer_name, sign_type, sign_time, expire_date, status, del_flag, create_time) "
                + "values (9900512001, ?, 'CT-T11-0001', ?, '1', 1, '监护人', '1', now(), "
                + "date_add(curdate(), interval 30 day), '1', '0', now())", T, CHILD);
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, "
            + "status, del_flag, create_time) values (9900515001, ?, 'T11-D1', '维度一', 1, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, "
            + "status, del_flag, create_time) values (9900515002, ?, 'T11-D2', '维度二', 2, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, "
                + "guide_text, result_options, score_rule, weight, level_code, sort_order, status, del_flag, create_time) "
                + "values (?, ?, 'T11-D1', 'T11-D1-01', '维度一观察任务', '1.0', '指导语', '1,2,3,4', 'LEVEL', 60.00, "
                + "'L1', 1, '0', '0', now())", TASK1, T);
        jdbcTemplate.update("insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, "
                + "guide_text, result_options, score_rule, weight, level_code, sort_order, status, del_flag, create_time) "
                + "values (?, ?, 'T11-D2', 'T11-D2-01', '维度二观察任务', '1.0', '指导语', '1,2,3,4', 'LEVEL', 40.00, "
                + "'L1', 1, '0', '0', now())", TASK2, T);
        jdbcTemplate.update("insert into focus_threshold_version (id, tenant_id, version_code, version_name, calibrated, "
                + "rules_json, status, del_flag, create_time) values (?, ?, 'v1', '未校准阈值 v1', '0', ?, '0', '0', now())",
            THRESHOLD, T, "{\"bands\":[{\"name\":\"需支持\",\"max\":40},{\"name\":\"发展中\",\"max\":70},"
                + "{\"name\":\"较稳定\",\"max\":100}],\"calibrated\":false}");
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

    private FocusAssessmentStartBo startBo(String type) {
        FocusAssessmentStartBo bo = new FocusAssessmentStartBo();
        bo.setChildId(CHILD);
        bo.setAssessType(type);
        bo.setAssessDate(LocalDate.now());
        bo.setAssessorId(USER);
        return bo;
    }

    private FocusAssessmentItemBo itemBo(long taskId, String resultLevel) {
        FocusAssessmentItemBo bo = new FocusAssessmentItemBo();
        bo.setTaskId(taskId);
        bo.setItemName("表现项-" + taskId);
        bo.setResultLevel(resultLevel);
        bo.setPromptLevel("0");
        bo.setRounds(2);
        bo.setReactionMs(1200);
        return bo;
    }

    private Long startActive(String type) {
        return asAdmin(() -> assessmentService.start(startBo(type)));
    }

    private void recordAll(Long id) {
        asAdmin(() -> {
            FocusAssessmentItemBo i1 = itemBo(TASK1, "2");
            i1.setItemKey("T11-D1-01:001");
            return assessmentService.recordItem(id, i1);
        });
        asAdmin(() -> {
            FocusAssessmentItemBo i2 = itemBo(TASK2, "2");
            i2.setItemKey("T11-D2-01:001");
            return assessmentService.recordItem(id, i2);
        });
    }

    @Test
    @DisplayName("发起评估：同意 / 在训 / 模拟数据 / 同类型唯一校验，编号 AS-YYMM-0001")
    void startGuards() {
        // 无有效同意 → 40301
        jdbcTemplate.update("update focus_consent_record set status = '2' where tenant_id = ? and child_id = ?", T, CHILD);
        ServiceException consentEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> {
                try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
                    mocked.when(LoginHelper::getUserId).thenReturn(USER);
                    mocked.when(LoginHelper::isSuperAdmin).thenReturn(true);
                    mocked.when(LoginHelper::isTenantAdmin).thenReturn(true);
                    mocked.when(LoginHelper::isLogin).thenReturn(false);
                    return assessmentService.start(startBo("1"));
                }
            }));
        assertEquals(FocusErrorCode.CONSENT_REQUIRED.getCode(), consentEx.getCode());
        jdbcTemplate.update("update focus_consent_record set status = '1' where tenant_id = ? and child_id = ?", T, CHILD);

        // 非在训儿童 → 40904
        jdbcTemplate.update("update focus_child set status = '2' where tenant_id = ? and id = ?", T, CHILD);
        ServiceException statusEx = assertThrows(ServiceException.class, () -> startActive("1"));
        assertEquals(40904, statusEx.getCode());
        jdbcTemplate.update("update focus_child set status = '1' where tenant_id = ? and id = ?", T, CHILD);

        // 生产 demo-enabled=false 时 data_source=3 → 40030
        FocusAssessmentStartBo demoBo = startBo("1");
        demoBo.setDataSource("3");
        ServiceException demoEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.start(demoBo)));
        assertEquals(FocusErrorCode.DEMO_DATA_FORBIDDEN.getCode(), demoEx.getCode());

        // 正常发起
        Long id = startActive("1");
        assertNotNull(id);
        FocusAssessmentDetailVo detail = asAdmin(() -> assessmentService.queryDetail(id));
        assertEquals("1", detail.getStatus());
        assertEquals("评估测试儿童", detail.getChildName());
        assertEquals("评估人甲", detail.getAssessorName());
        assertTrue(detail.getAssessmentNo().startsWith("AS-"));
        assertEquals("v1", detail.getThresholdVersionCode());
        assertEquals("0", detail.getThresholdCalibrated());
        assertEquals("2", detail.getDataSource());
        assertEquals(2, detail.getDimensions().size());
        assertNull(detail.getGradeLabel());

        // 同儿童同类型进行中 → 40901
        ServiceException dupEx = assertThrows(ServiceException.class, () -> startActive("1"));
        assertEquals(FocusErrorCode.ASSESS_IN_PROGRESS.getCode(), dupEx.getCode());
        // 不同类型允许
        Long id2 = startActive("2");
        assertNotNull(id2);
        assertEquals(2, asAdmin(() -> assessmentService.queryPageList(new FocusAssessmentBo(), new PageQuery(1, 10))).getTotal());
    }

    @Test
    @DisplayName("明细覆盖 / 计分（L1=1.0, L2=0.6, L3=0）与提交覆盖校验")
    void itemAndSubmitScoring() {
        Long id = startActive("1");

        // 仅录入 D1 时提交被拦截并定位缺失维度
        FocusAssessmentItemVo first = asAdmin(() -> {
            FocusAssessmentItemBo bo = itemBo(TASK1, "1");
            return assessmentService.recordItem(id, bo);
        });
        assertEquals("T11-D1-01:001", first.getItemKey());
        assertEquals(0, new BigDecimal("60.00").compareTo(first.getScore()));
        assertEquals("T11-D1", first.getDimensionCode());
        assertEquals("评估人甲", first.getRecorderName());

        ServiceException missingEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                assessmentService.submit(id);
                return null;
            }));
        assertEquals(400, missingEx.getCode());
        assertTrue(missingEx.getMessage().contains("维度二(T11-D2)"));

        // 同 itemKey 覆盖：T1 改为 L2（0.6），T2 录 L2（0.6）
        asAdmin(() -> {
            FocusAssessmentItemBo overwrite = itemBo(TASK1, "2");
            overwrite.setItemKey("T11-D1-01:001");
            assessmentService.recordItem(id, overwrite);
            return null;
        });
        // 自动生成 itemKey
        FocusAssessmentItemBo second = itemBo(TASK2, "2");
        FocusAssessmentItemVo secondVo = asAdmin(() -> assessmentService.recordItem(id, second));
        assertEquals("T11-D2-01:001", secondVo.getItemKey());
        assertEquals(1, jdbcTemplate.queryForObject(
            "select count(*) from focus_assessment_item where tenant_id = ? and assessment_id = ? and task_id = ?",
            Integer.class, T, id, TASK1));

        // 同时存在 L4（未评估）不会被计入覆盖：新增第三个维度不是必要；验证计分中 L4 被忽略
        asAdmin(() -> {
            FocusAssessmentItemBo unscored = itemBo(TASK2, "4");
            unscored.setItemKey("T11-D2-01:002");
            assessmentService.recordItem(id, unscored);
            return null;
        });
        // 删除未评估明细
        Long item4Id = jdbcTemplate.queryForObject(
            "select id from focus_assessment_item where tenant_id = ? and assessment_id = ? and item_key = 'T11-D2-01:002'",
            Long.class, T, id);
        asAdmin(() -> {
            assessmentService.deleteItem(item4Id);
            return null;
        });
        assertEquals(0, jdbcTemplate.queryForObject(
            "select count(*) from focus_assessment_item where tenant_id = ? and id = ?", Integer.class, T, item4Id));

        asAdmin(() -> {
            assessmentService.submit(id);
            return null;
        });
        FocusAssessmentDetailVo detail = asAdmin(() -> assessmentService.queryDetail(id));
        assertEquals("2", detail.getStatus());
        assertEquals(0, new BigDecimal("60.00").compareTo(detail.getTotalScore()));
        assertEquals(0, new BigDecimal("36.00").compareTo(detail.getDimScores().get("T11-D1")));
        assertEquals(0, new BigDecimal("24.00").compareTo(detail.getDimScores().get("T11-D2")));
        assertEquals("发展中", detail.getDistributionLabel());
        assertNull(detail.getGradeLabel());
        assertEquals(2, detail.getDimensions().size());
        assertEquals(1, detail.getDimensions().get(0).getItems().size());
        assertEquals(0, new BigDecimal("36.00").compareTo(detail.getDimensions().get(0).getScore()));

        // 待复核状态下明细只读
        ServiceException lockedEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.recordItem(id, itemBo(TASK1, "1"))));
        assertEquals(40904, lockedEx.getCode());
        ServiceException submitAgain = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                assessmentService.submit(id);
                return null;
            }));
        assertEquals(40904, submitAgain.getCode());

        // 审计动作：add + edit*4 + submit
        Integer audit = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'assessment' and obj_id = ? "
                + "and action in ('add','edit','submit')", Integer.class, T, String.valueOf(id));
        assertTrue(audit != null && audit >= 6);
        Integer submitAudit = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'assessment' and obj_id = ? "
                + "and action = 'submit' and result = '1'", Integer.class, T, String.valueOf(id));
        assertEquals(1, submitAudit);
    }

    @Test
    @DisplayName("复核：通过 / 退回必填原因 / 自审开关 / 状态守卫")
    void reviewFlow() {
        Long id = startActive("1");
        recordAll(id);
        asAdmin(() -> {
            assessmentService.submit(id);
            return null;
        });

        // 退回必须填写原因
        FocusAssessmentReviewBo reject = new FocusAssessmentReviewBo();
        reject.setPass(false);
        ServiceException reasonEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                assessmentService.review(id, reject);
                return null;
            }));
        assertEquals(400, reasonEx.getCode());

        // 退回修改 → 1，可继续改明细
        reject.setComment("补充观察记录");
        asAdmin(() -> {
            assessmentService.review(id, reject);
            return null;
        });
        FocusAssessmentDetailVo afterReject = asAdmin(() -> assessmentService.queryDetail(id));
        assertEquals("1", afterReject.getStatus());
        assertEquals("补充观察记录", afterReject.getReviewComment());
        assertNotNull(afterReject.getReviewTime());
        asAdmin(() -> {
            FocusAssessmentItemBo update = itemBo(TASK1, "1");
            update.setItemKey("T11-D1-01:001");
            assessmentService.recordItem(id, update);
            return null;
        });
        asAdmin(() -> {
            assessmentService.submit(id);
            return null;
        });

        // 自审默认允许：同一评估人复核通过 → 3，复核字段落库
        FocusAssessmentReviewBo pass = new FocusAssessmentReviewBo();
        pass.setPass(true);
        pass.setComment("同意");
        asAdmin(() -> {
            assessmentService.review(id, pass);
            return null;
        });
        FocusAssessmentDetailVo done = asAdmin(() -> assessmentService.queryDetail(id));
        assertEquals("3", done.getStatus());
        assertEquals(USER, done.getReviewerId());
        assertEquals("评估人甲", done.getReviewerName());
        assertEquals("同意", done.getReviewComment());
        // 阈值未校准：只展示表现分布，不给分级结论
        assertEquals("0", done.getThresholdCalibrated());
        assertNull(done.getGradeLabel());
        assertEquals(0, new BigDecimal("84.00").compareTo(done.getTotalScore()));

        ServiceException reviewAgain = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                assessmentService.review(id, pass);
                return null;
            }));
        assertEquals(40904, reviewAgain.getCode());

        // 关闭自审：同一人复核被拒 400；换复核人通过
        jdbcTemplate.update("insert into sys_config (config_id, tenant_id, config_name, config_key, config_value, "
            + "config_type, create_time) values (9900519001, ?, '允许自审', 'focus.review.self.allow', 'false', 'N', now())", T);
        asAdmin(() -> {
            sysConfigService.resetConfigCache();
            return null;
        });
        Long id2 = startActive("2");
        recordAll(id2);
        asAdmin(() -> {
            assessmentService.submit(id2);
            return null;
        });
        ServiceException selfEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                assessmentService.review(id2, pass);
                return null;
            }));
        assertEquals(400, selfEx.getCode());
        assertTrue(selfEx.getMessage().contains("复核人不能与评估人相同"));
        asUser(OTHER_USER, true, () -> {
            assessmentService.review(id2, pass);
            return null;
        });
        FocusAssessmentDetailVo done2 = asAdmin(() -> assessmentService.queryDetail(id2));
        assertEquals("3", done2.getStatus());
        assertEquals(OTHER_USER, done2.getReviewerId());
        assertEquals("评估人乙", done2.getReviewerName());
    }

    @Test
    @DisplayName("已校准阈值：提交后展示表现分布，仅复核通过后输出分级结论")
    void calibratedFlow() {
        jdbcTemplate.update("update focus_threshold_version set calibrated = '1', rules_json = ? "
                + "where tenant_id = ? and id = ?",
            "{\"bands\":[{\"name\":\"需支持\",\"max\":40},{\"name\":\"发展中\",\"max\":70},"
                + "{\"name\":\"较稳定\",\"max\":100}],\"calibrated\":true}", T, THRESHOLD);
        Long id = startActive("1");
        recordAll(id);
        asAdmin(() -> {
            assessmentService.submit(id);
            return null;
        });
        FocusAssessmentDetailVo pending = asAdmin(() -> assessmentService.queryDetail(id));
        assertEquals("2", pending.getStatus());
        assertEquals("1", pending.getThresholdCalibrated());
        assertEquals("发展中", pending.getDistributionLabel());
        assertNull(pending.getGradeLabel());

        FocusAssessmentReviewBo pass = new FocusAssessmentReviewBo();
        pass.setPass(true);
        asAdmin(() -> {
            assessmentService.review(id, pass);
            return null;
        });
        FocusAssessmentDetailVo done = asAdmin(() -> assessmentService.queryDetail(id));
        assertEquals("3", done.getStatus());
        assertEquals("发展中", done.getDistributionLabel());
        assertEquals("发展中", done.getGradeLabel());
        assertEquals(0, new BigDecimal("60.00").compareTo(done.getTotalScore()));
    }

    @Test
    @DisplayName("作废：计划引用拦截 40904；成功作废 status=4 软删并写审计（带原因）；列表 / 详情不可见")
    void invalidateFlow() {
        Long id = startActive("1");
        recordAll(id);
        asAdmin(() -> {
            assessmentService.submit(id);
            return null;
        });
        FocusAssessmentReviewBo pass = new FocusAssessmentReviewBo();
        pass.setPass(true);
        asAdmin(() -> {
            assessmentService.review(id, pass);
            return null;
        });
        assertTrue(jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'assessment' and action = 'review' "
                + "and result = '1'", Integer.class, T) >= 1);

        // 被计划引用 → 40904
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
            + "is_current, cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, create_time) "
            + "values (9900516001, ?, 'IEP-T11-0001', ?, '1', 1, '1', date_sub(curdate(), interval 90 day), "
            + "curdate(), '3', ?, '引用评估测试计划', '0', now())", T, CHILD, id);
        FocusAssessmentInvalidateBo invalid = new FocusAssessmentInvalidateBo();
        invalid.setReason("录入错误");
        ServiceException refEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                assessmentService.invalidate(id, invalid);
                return null;
            }));
        assertEquals(40904, refEx.getCode());
        assertTrue(refEx.getMessage().contains("已被计划或报告引用"));
        jdbcTemplate.update("delete from focus_iep_plan where id = 9900516001");

        // 作废成功
        asAdmin(() -> {
            assessmentService.invalidate(id, invalid);
            return null;
        });
        assertEquals("4", jdbcTemplate.queryForObject(
            "select status from focus_assessment where tenant_id = ? and id = ?", String.class, T, id));
        assertEquals("1", jdbcTemplate.queryForObject(
            "select del_flag from focus_assessment where tenant_id = ? and id = ?", String.class, T, id));
        Integer audit = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'assessment' and action = 'invalidate' "
                + "and obj_id = ? and result = '1' and after_json like '%录入错误%'", Integer.class, T, String.valueOf(id));
        assertEquals(1, audit);

        ServiceException missingEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> assessmentService.queryDetail(id)));
        assertEquals(404, missingEx.getCode());
        TableDataInfo<FocusAssessmentVo> page = asAdmin(
            () -> assessmentService.queryPageList(new FocusAssessmentBo(), new PageQuery(1, 10)));
        assertEquals(0, page.getTotal());
    }

    @Test
    @DisplayName("跨租户与儿童数据范围：其他租户不可见；非负责教师 40303 且写 scope_denied")
    void isolationAndScope() {
        Long id = startActive("1");
        // 其他租户视角：列表无记录、详情 404
        TableDataInfo<FocusAssessmentVo> otherPage = TenantHelper.dynamic(OTHER, () ->
            assessmentService.queryPageList(new FocusAssessmentBo(), new PageQuery(1, 10)));
        assertEquals(0, otherPage.getTotal());
        ServiceException crossEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(OTHER, () -> assessmentService.queryDetail(id)));
        assertEquals(404, crossEx.getCode());

        // 同租户非负责教师：管理员身份关闭且非团队成员 → 40303
        ServiceException scopeEx = assertThrows(ServiceException.class,
            () -> asUser(OTHER_USER, false, () -> assessmentService.queryDetail(id)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), scopeEx.getCode());
        TableDataInfo<FocusAssessmentVo> emptyForTeacher = asUser(OTHER_USER, false, () ->
            assessmentService.queryPageList(new FocusAssessmentBo(), new PageQuery(1, 10)));
        assertEquals(0, emptyForTeacher.getTotal());
        Integer denied = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'child' and action = 'scope_denied' "
                + "and result = '0'", Integer.class, T);
        assertTrue(denied != null && denied >= 1);

        // 列表筛选：儿童姓名 / 状态 / 类型
        FocusAssessmentBo q = new FocusAssessmentBo();
        q.setChildName("评估测试");
        q.setStatus("1");
        q.setAssessType("1");
        TableDataInfo<FocusAssessmentVo> filtered = asAdmin(() -> assessmentService.queryPageList(q, new PageQuery(1, 10)));
        assertEquals(1, filtered.getTotal());
        assertEquals("评估测试儿童", filtered.getRows().get(0).getChildName());
        assertEquals("评估人甲", filtered.getRows().get(0).getAssessorName());
        assertEquals("v1", filtered.getRows().get(0).getThresholdVersionCode());
        assertFalse(filtered.getRows().isEmpty());
    }
}

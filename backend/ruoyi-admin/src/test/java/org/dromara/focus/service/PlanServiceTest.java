package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusPlanBo;
import org.dromara.focus.domain.bo.FocusPlanCloseBo;
import org.dromara.focus.domain.bo.FocusPlanCreateBo;
import org.dromara.focus.domain.bo.FocusPlanGoalBo;
import org.dromara.focus.domain.bo.FocusPlanReviewBo;
import org.dromara.focus.domain.bo.FocusPlanReviseBo;
import org.dromara.focus.domain.bo.FocusPlanServiceBo;
import org.dromara.focus.domain.bo.FocusPlanSignBo;
import org.dromara.focus.domain.bo.FocusPlanUpdateBo;
import org.dromara.focus.domain.vo.FocusPlanBoardVo;
import org.dromara.focus.domain.vo.FocusPlanCompareVo;
import org.dromara.focus.domain.vo.FocusPlanDetailVo;
import org.dromara.focus.domain.vo.FocusPlanSignVo;
import org.dromara.focus.domain.vo.FocusPlanVersionVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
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
 * 个别化计划聚合服务验证（T14 / F4.1–F4.11 / R03–R07 / AC-06–AC-08）。
 *
 * <p>测试租户 990081（对照 990082），覆盖草稿 / 目标 / 服务 / 提交 / 审核 / 双签生效 / 修订版本链 /
 * 版本对比 / 结案只读 / 执行看板 / 可引用评估过滤 / 数据范围与跨租户隔离 / 审计。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("PlanService 个别化计划聚合与版本链")
class PlanServiceTest {

    private static final String T = "990081";
    private static final String OTHER = "990082";
    private static final long USER = 9900810001L;
    private static final long TEACHER_A = 9900810002L;
    private static final long TEACHER_B = 9900810003L;
    private static final long CHILD = 9900811001L;
    private static final long DONE_ASSESS = 9900812001L;
    private static final long PENDING_ASSESS = 9900812002L;

    @Autowired
    private IFocusPlanService planService;

    @Autowired
    private IFocusAssessmentService assessmentService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_iep_goal where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_service where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_session where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_schedule where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_stage_review where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_team_meeting where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assessment where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child_member where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_user where tenant_id in (?, ?)", T, OTHER);
    }

    @BeforeEach
    void setUp() {
        cleanup();
        seedData();
    }

    private void seedData() {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't14_admin', '机构管理员', '0', '0', now())", USER, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't14_teacher_a', '教师甲', '0', '0', now())", TEACHER_A, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't14_teacher_b', '教师乙', '0', '0', now())", TEACHER_B, T);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T14-1', '计划测试儿童', '1', '2018-06-01', '1', '1', '0', '1', '0', now())",
            CHILD, T);
        jdbcTemplate.update("insert into focus_child_member (id, tenant_id, child_id, user_id, member_role, is_primary, "
            + "del_flag, create_time) values (9900813001, ?, ?, ?, '1', '1', '0', now())", T, CHILD, TEACHER_A);
        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, "
                + "assessor_id, status, framework_version, dim_scores_json, total_score, strengths, concerns, reviewer_id, "
                + "review_comment, review_time, data_source, submit_time, del_flag, create_time) "
                + "values (?, ?, 'AS-2612-9001', ?, '1', curdate(), ?, '3', 'v1', ?, 80.00, '目光跟随较好', '转换较慢', ?, "
                + "'复核通过', now(), '2', now(), '0', now())",
            DONE_ASSESS, T, CHILD, USER, "{\"D1\":80.00}", USER);
        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, "
                + "assessor_id, status, framework_version, data_source, del_flag, create_time) "
                + "values (?, ?, 'AS-2612-9002', ?, '2', curdate(), ?, '2', 'v1', '2', '0', now())",
            PENDING_ASSESS, T, CHILD, USER);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (9900821001, ?, 'C-T14-X', '对照租户儿童', '1', '2018-06-01', '1', '1', '0', '1', '0', now())",
            OTHER);
    }

    private <R> R asAdmin(Supplier<R> body) {
        return asUser(USER, true, body);
    }

    private <R> R asTeacher(long userId, Supplier<R> body) {
        return asUser(userId, false, body);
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

    private <R> R asOtherTenantAdmin(Supplier<R> body) {
        long otherUser = 9900820001L;
        try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
            mocked.when(LoginHelper::getUserId).thenReturn(otherUser);
            mocked.when(LoginHelper::isSuperAdmin).thenReturn(true);
            mocked.when(LoginHelper::isTenantAdmin).thenReturn(true);
            mocked.when(LoginHelper::isLogin).thenReturn(false);
            mocked.when(LoginHelper::getLoginUser).thenReturn(null);
            return TenantHelper.dynamic(OTHER, body);
        }
    }

    private FocusPlanCreateBo createBo(String planType, long assessmentId) {
        FocusPlanCreateBo bo = new FocusPlanCreateBo();
        bo.setChildId(CHILD);
        bo.setPlanType(planType);
        bo.setCycleStart(LocalDate.now());
        bo.setCycleEnd(LocalDate.now().plusMonths(6));
        bo.setSourceAssessmentId(assessmentId);
        bo.setSummary("现状摘要：注意力持续时间较短，需结构化支持");
        bo.setRemark("T14 测试草稿");
        return bo;
    }

    private FocusPlanGoalBo goalBo(Long planId, String goalType, String desc) {
        FocusPlanGoalBo bo = new FocusPlanGoalBo();
        bo.setPlanId(planId);
        bo.setGoalType(goalType);
        bo.setDimensionCode("D1");
        bo.setGoalDesc(desc);
        bo.setRemark("目标备注");
        if ("2".equals(goalType)) {
            bo.setBaselineValue("3 分钟");
            bo.setTargetValue("10 分钟");
            bo.setMeasureMethod("1");
            bo.setMeasureFreq("每周 1 次");
            bo.setOwnerUserId(USER);
            bo.setStartDate(LocalDate.now());
            bo.setEndDate(LocalDate.now().plusMonths(1));
        }
        return bo;
    }

    private FocusPlanServiceBo serviceBo(Long planId) {
        FocusPlanServiceBo bo = new FocusPlanServiceBo();
        bo.setPlanId(planId);
        bo.setServiceType("2");
        bo.setServiceName("一对一注意力训练");
        bo.setFreqDesc("每周 2 次");
        bo.setDurationMin(30);
        bo.setProvider("康复治疗师");
        bo.setPlace("训练室");
        bo.setStartDate(LocalDate.now());
        bo.setEndDate(LocalDate.now().plusMonths(3));
        return bo;
    }

    private FocusPlanSignBo signBo() {
        FocusPlanSignBo bo = new FocusPlanSignBo();
        FocusPlanSignBo.GuardianSign g = new FocusPlanSignBo.GuardianSign();
        g.setName("张监护人");
        g.setRelation("母亲");
        g.setTime("2026-12-21 10:00:00");
        g.setAttachmentId(123456L);
        FocusPlanSignBo.OrgSign o = new FocusPlanSignBo.OrgSign();
        o.setName("机构签发人");
        o.setTime("2026-12-21 11:00:00");
        bo.setGuardianSign(g);
        bo.setOrgSign(o);
        return bo;
    }

    private void submitAndPass(Long planId) {
        asAdmin(() -> {
            planService.submit(planId);
            return null;
        });
        FocusPlanReviewBo review = new FocusPlanReviewBo();
        review.setPass(true);
        review.setComment("审核通过");
        asAdmin(() -> {
            planService.review(planId, review);
            return null;
        });
    }

    private Long effectivePlan(String planType, long assessmentId) {
        Long planId = asAdmin(() -> planService.createDraft(createBo(planType, assessmentId)));
        asAdmin(() -> planService.addGoal(goalBo(planId, "1", "长期目标：提升课堂专注持续时间")));
        asAdmin(() -> planService.addGoal(goalBo(planId, "2", "短期目标：独立完成 10 分钟任务")));
        asAdmin(() -> planService.addService(serviceBo(planId)));
        submitAndPass(planId);
        asAdmin(() -> planService.sign(planId, signBo()));
        return planId;
    }

    private int auditCount(String action, Long objId) {
        Integer n = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? "
            + "and module = 'plan' and action = ? and obj_id = ?", Integer.class, T, action, String.valueOf(objId));
        return n == null ? 0 : n;
    }

    @Test
    @DisplayName("AC-04/R03/R04：可引用评估仅已完成；待复核不可引用；同童同类型唯一，IEP+IRP 可并行；数据范围与跨租户")
    void createDraftGuards() {
        // 待复核评估不可引用（AC-04 / 40902）
        ServiceException pendingEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.createDraft(createBo("1", PENDING_ASSESS))));
        assertEquals(FocusErrorCode.ASSESS_NOT_REVIEWED.getCode(), pendingEx.getCode());

        // 可引用评估只返回 status=3
        var references = asAdmin(() -> assessmentService.listReferenceable(CHILD));
        assertEquals(1, references.size());
        assertEquals(DONE_ASSESS, references.get(0).getId());
        assertEquals("AS-2612-9001", references.get(0).getAssessmentNo());

        // 周期非法 → 40908
        FocusPlanCreateBo badCycle = createBo("1", DONE_ASSESS);
        badCycle.setCycleEnd(LocalDate.now().minusDays(1));
        ServiceException cycleEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.createDraft(badCycle)));
        assertEquals(FocusErrorCode.TIME_RANGE_INVALID.getCode(), cycleEx.getCode());

        // 禁用词 → 40022
        FocusPlanCreateBo forbidden = createBo("1", DONE_ASSESS);
        forbidden.setSummary("本计划确保治愈儿童注意力问题");
        ServiceException forbidEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.createDraft(forbidden)));
        assertEquals(FocusErrorCode.TEXT_FORBIDDEN_WORD.getCode(), forbidEx.getCode());

        // 正常创建 IEP v1 草稿
        Long iepId = asAdmin(() -> planService.createDraft(createBo("1", DONE_ASSESS)));
        assertNotNull(iepId);
        FocusPlanDetailVo detail = asAdmin(() -> planService.queryDetail(iepId));
        assertEquals("0", detail.getStatus());
        assertEquals(1, detail.getVersionNo());
        assertEquals("1", detail.getIsCurrent());
        assertTrue(detail.getPlanNo().startsWith("IEP-"));
        assertEquals(DONE_ASSESS, detail.getSourceAssessmentId());
        assertEquals("AS-2612-9001", detail.getSourceAssessmentNo());
        assertEquals("目光跟随较好", detail.getSourceStrengths());
        assertEquals("转换较慢", detail.getSourceConcerns());
        assertEquals(0, detail.getSourceDimScores().get("D1").compareTo(new java.math.BigDecimal("80.00")));

        // 草稿不占用 R04 活跃名额（仅 status 3/4/5 拦截，生效后的 40903 见 AC-06 用例）

        // 同童不同类型 IRP 可并行
        Long irpId = asAdmin(() -> planService.createDraft(createBo("2", DONE_ASSESS)));
        assertTrue(asAdmin(() -> planService.queryDetail(irpId)).getPlanNo().startsWith("IRP-"));

        // 教师 A（负责成员）可查看；教师 B（非成员）40303 并写 scope_denied 审计
        assertEquals(iepId, asTeacher(TEACHER_A, () -> planService.queryDetail(iepId)).getId());
        ServiceException denied = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_B, () -> planService.queryDetail(iepId)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), denied.getCode());
        Integer deniedAudits = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? "
            + "and module = 'child' and action = 'scope_denied' and obj_id = ?", Integer.class, T, String.valueOf(CHILD));
        assertEquals(1, deniedAudits == null ? 0 : deniedAudits);

        // 跨租户：列表为空、详情 404
        assertEquals(0, asOtherTenantAdmin(() -> planService.queryPageList(new FocusPlanBo(), new PageQuery(1, 10))).getTotal());
        ServiceException cross = assertThrows(ServiceException.class,
            () -> asOtherTenantAdmin(() -> planService.queryDetail(iepId)));
        assertEquals(404, cross.getCode());

        // 列表可见：管理员 2 条，教师 A 2 条，教师 B 0 条
        assertEquals(2, asAdmin(() -> planService.queryPageList(new FocusPlanBo(), new PageQuery(1, 10))).getTotal());
        assertEquals(2, asTeacher(TEACHER_A, () -> planService.queryPageList(new FocusPlanBo(), new PageQuery(1, 10))).getTotal());
        assertEquals(0, asTeacher(TEACHER_B, () -> planService.queryPageList(new FocusPlanBo(), new PageQuery(1, 10))).getTotal());
        assertEquals(1, asAdmin(() -> planService.queryPageList(
            withType("1"), new PageQuery(1, 10))).getTotal());
    }

    private FocusPlanBo withType(String type) {
        FocusPlanBo bo = new FocusPlanBo();
        bo.setPlanType(type);
        return bo;
    }

    @Test
    @DisplayName("AC-08/R07：短期目标缺目标值提交被拦截并定位缺失字段；禁用词 40022；退回原因与再次提交")
    void quantifyAndReview() {
        Long planId = asAdmin(() -> planService.createDraft(createBo("1", DONE_ASSESS)));
        // 禁用词（目标描述）→ 40022
        ServiceException forbiddenGoal = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.addGoal(goalBo(planId, "1", "长期目标：确保根治"))));
        assertEquals(FocusErrorCode.TEXT_FORBIDDEN_WORD.getCode(), forbiddenGoal.getCode());

        asAdmin(() -> planService.addGoal(goalBo(planId, "1", "长期目标：提升课堂专注持续时间")));
        FocusPlanGoalBo incompleteShort = goalBo(planId, "2", "短期目标：独立完成 10 分钟任务");
        incompleteShort.setTargetValue(null);
        Long shortId = asAdmin(() -> planService.addGoal(incompleteShort));

        // 短期六项量化字段缺失：提交时报 40021 并定位「目标值」
        ServiceException missing = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                planService.submit(planId);
                return null;
            }));
        assertEquals(FocusErrorCode.GOAL_QUANTIFY_MISSING.getCode(), missing.getCode());
        assertTrue(missing.getMessage().contains("目标值"), "应定位缺失字段：目标值，实际：" + missing.getMessage());

        // 补齐目标值后可提交
        FocusPlanGoalBo fixed = goalBo(planId, "2", "短期目标：独立完成 10 分钟任务");
        fixed.setId(shortId);
        fixed.setPlanId(null);
        asAdmin(() -> {
            planService.updateGoal(fixed);
            return null;
        });
        Long serviceId = asAdmin(() -> planService.addService(serviceBo(planId)));
        // 草稿中删除服务再重新添加，覆盖逻辑删除
        asAdmin(() -> {
            planService.deleteService(serviceId);
            return null;
        });
        Long serviceId2 = asAdmin(() -> planService.addService(serviceBo(planId)));
        assertNotEquals(serviceId, serviceId2);

        asAdmin(() -> {
            planService.submit(planId);
            return null;
        });
        FocusPlanDetailVo submitted = asAdmin(() -> planService.queryDetail(planId));
        assertEquals("1", submitted.getStatus());
        assertEquals(2, submitted.getGoals().size());
        assertEquals(1, submitted.getServices().size());
        assertEquals(1, auditCount("submit", planId));

        // 非草稿不可编辑（R05）
        FocusPlanUpdateBo update = new FocusPlanUpdateBo();
        update.setId(planId);
        update.setCycleStart(LocalDate.now());
        update.setCycleEnd(LocalDate.now().plusMonths(6));
        update.setSourceAssessmentId(DONE_ASSESS);
        ServiceException locked = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                planService.updateDraft(update);
                return null;
            }));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), locked.getCode());

        // 退回无原因 → 400
        FocusPlanReviewBo rejectNoReason = new FocusPlanReviewBo();
        rejectNoReason.setPass(false);
        ServiceException noReason = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                planService.review(planId, rejectNoReason);
                return null;
            }));
        assertEquals(400, noReason.getCode());

        // 退回需原因并写 reject_reason，状态回草稿
        FocusPlanReviewBo reject = new FocusPlanReviewBo();
        reject.setPass(false);
        reject.setComment("目标描述需更具体");
        asAdmin(() -> {
            planService.review(planId, reject);
            return null;
        });
        FocusPlanDetailVo rejected = asAdmin(() -> planService.queryDetail(planId));
        assertEquals("0", rejected.getStatus());
        assertEquals("目标描述需更具体", rejected.getRejectReason());
    }

    @Test
    @DisplayName("AC-06：提交→审核通过→双签生效，记录 v1 与签署人，编辑入口关闭，审计齐全")
    void ac06ReviewSignEffective() {
        Long planId = asAdmin(() -> planService.createDraft(createBo("1", DONE_ASSESS)));
        asAdmin(() -> planService.addGoal(goalBo(planId, "1", "长期目标：提升课堂专注持续时间")));
        asAdmin(() -> planService.addGoal(goalBo(planId, "2", "短期目标：独立完成 10 分钟任务")));
        asAdmin(() -> planService.addService(serviceBo(planId)));
        asAdmin(() -> {
            planService.submit(planId);
            return null;
        });
        FocusPlanReviewBo pass = new FocusPlanReviewBo();
        pass.setPass(true);
        asAdmin(() -> {
            planService.review(planId, pass);
            return null;
        });
        assertEquals("2", asAdmin(() -> planService.queryDetail(planId)).getStatus());

        // 单签 / 缺签字件均 40904（禁止机构单签）
        FocusPlanSignBo onlyOrg = signBo();
        onlyOrg.setGuardianSign(null);
        ServiceException missingGuardian = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.sign(planId, onlyOrg)));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), missingGuardian.getCode());
        FocusPlanSignBo noAttachment = signBo();
        noAttachment.getGuardianSign().setAttachmentId(null);
        ServiceException missingAttachment = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.sign(planId, noAttachment)));
        assertEquals(40904, missingAttachment.getCode());

        FocusPlanSignVo signVo = asAdmin(() -> planService.sign(planId, signBo()));
        assertEquals(planId, signVo.getPlanId());
        assertEquals(1, signVo.getVersionNo());
        assertEquals("3", signVo.getStatus());
        assertNotNull(signVo.getEffectiveAt());

        FocusPlanDetailVo detail = asAdmin(() -> planService.queryDetail(planId));
        assertEquals("3", detail.getStatus());
        assertNotNull(detail.getEffectiveAt());
        assertNotNull(detail.getSignRecord());
        @SuppressWarnings("unchecked")
        var guardian = (java.util.Map<String, Object>) detail.getSignRecord().get("guardianSign");
        @SuppressWarnings("unchecked")
        var org = (java.util.Map<String, Object>) detail.getSignRecord().get("orgSign");
        assertEquals("张监护人", guardian.get("name"));
        assertEquals("母亲", guardian.get("relation"));
        assertEquals(123456L, ((Number) guardian.get("attachmentId")).longValue());
        assertEquals("机构签发人", org.get("name"));

        // 生效锁定：草稿更新 / 目标新增 / 服务新增 / 再次提交均 40904
        ServiceException addAfterEffective = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.addGoal(goalBo(planId, "1", "生效后新增目标"))));
        assertEquals(40904, addAfterEffective.getCode());
        ServiceException closeFromEffective = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                FocusPlanCloseBo close = new FocusPlanCloseBo();
                close.setCloseSummary("未执行直接结案");
                planService.close(planId, close);
                return null;
            }));
        assertEquals(40904, closeFromEffective.getCode());

        // 同类型再次 createDraft 仍 40903
        ServiceException dup = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.createDraft(createBo("1", DONE_ASSESS))));
        assertEquals(FocusErrorCode.PLAN_RUNNING_EXISTS.getCode(), dup.getCode());

        assertTrue(auditCount("submit", planId) >= 1);
        assertTrue(auditCount("review", planId) >= 1);
        assertEquals(1, auditCount("sign", planId));
    }

    @Test
    @DisplayName("AC-07：已生效 IEP 修订生成 v2 草稿且 v1 保留；v2 生效后 v1 标记已修订；版本对比可见差异")
    void ac07RevisionAndCompare() {
        Long v1Id = effectivePlan("1", DONE_ASSESS);
        FocusPlanDetailVo v1 = asAdmin(() -> planService.queryDetail(v1Id));
        assertEquals("3", v1.getStatus());
        assertEquals(1, v1.getVersionNo());
        assertEquals(2, v1.getGoals().size());
        assertEquals(1, v1.getServices().size());

        // 修订原因必填
        ServiceException noReason = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.revise(v1Id, new FocusPlanReviseBo())));
        assertEquals(400, noReason.getCode());

        FocusPlanReviseBo revise = new FocusPlanReviseBo();
        revise.setReason("阶段评量后目标调整为更高频次");
        Long v2Id = asAdmin(() -> planService.revise(v1Id, revise));
        assertNotNull(v2Id);
        assertNotEquals(v1Id, v2Id);

        FocusPlanDetailVo v2 = asAdmin(() -> planService.queryDetail(v2Id));
        assertEquals(2, v2.getVersionNo());
        assertEquals(v1Id, v2.getParentPlanId());
        assertEquals("1", v2.getIsCurrent());
        assertEquals("0", v2.getStatus());
        assertEquals("阶段评量后目标调整为更高频次", v2.getReviseReason());
        assertEquals(2, v2.getGoals().size());
        assertEquals(1, v2.getServices().size());
        assertTrue(v2.getPlanNo().startsWith("IEP-"));

        // v1 仍可查看，is_current=0 但状态仍为 3
        FocusPlanDetailVo v1AfterRevise = asAdmin(() -> planService.queryDetail(v1Id));
        assertEquals("0", v1AfterRevise.getIsCurrent());
        assertEquals("3", v1AfterRevise.getStatus());

        // 旧版非当前版本不可再次修订
        ServiceException oldRevise = assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.revise(v1Id, revise)));
        assertEquals(40904, oldRevise.getCode());

        // 修改 v2 短期目标并走完流程生效
        var goal = v2.getGoals().stream().filter(g -> "2".equals(g.getGoalType())).findFirst().orElseThrow();
        FocusPlanGoalBo changed = goalBo(v2Id, "2", "短期目标：独立完成 15 分钟任务");
        changed.setId(goal.getId());
        changed.setPlanId(null);
        changed.setTargetValue("15 分钟");
        asAdmin(() -> {
            planService.updateGoal(changed);
            return null;
        });
        submitAndPass(v2Id);
        asAdmin(() -> planService.sign(v2Id, signBo()));

        FocusPlanDetailVo v2Effective = asAdmin(() -> planService.queryDetail(v2Id));
        assertEquals("3", v2Effective.getStatus());
        assertEquals(2, v2Effective.getVersionNo());
        FocusPlanDetailVo v1Superseded = asAdmin(() -> planService.queryDetail(v1Id));
        assertEquals(FocusPlanConstantsHelper.STATUS_REVISED, v1Superseded.getStatus());
        assertEquals("0", v1Superseded.getIsCurrent());

        // 版本链
        List<FocusPlanVersionVo> versions = asAdmin(() -> planService.versions(v2Id));
        assertEquals(2, versions.size());
        assertEquals(1, versions.get(0).getVersionNo());
        assertEquals(2, versions.get(1).getVersionNo());
        assertEquals("7", versions.get(0).getStatus());
        assertEquals("3", versions.get(1).getStatus());

        // 版本差异：目标值 10 分钟 → 15 分钟，版本号 1 → 2
        FocusPlanCompareVo compare = asAdmin(() -> planService.compare(v1Id, v2Id));
        assertEquals(1, compare.getOldVersionNo());
        assertEquals(2, compare.getNewVersionNo());
        assertEquals("7", compare.getOldStatus());
        assertEquals("3", compare.getNewStatus());
        assertEquals(v1.getPlanNo(), compare.getOldPlanNo());
        assertEquals(v2.getPlanNo(), compare.getNewPlanNo());
        assertEquals("计划测试儿童", compare.getChildName());
        assertEquals(1, compare.getGoalChangedCount());
        assertEquals(0, compare.getGoalAddedCount());
        assertEquals(0, compare.getGoalRemovedCount());
        assertEquals(0, compare.getServiceChangedCount());
        var changedGoal = compare.getGoalDiffs().stream()
            .filter(item -> "changed".equals(item.getChangeType())).findFirst().orElseThrow();
        assertTrue(changedGoal.getTitle().contains("独立完成 15 分钟任务"));
        var targetDiff = changedGoal.getChanges().stream()
            .filter(c -> "targetValue".equals(c.getField())).findFirst().orElseThrow();
        assertEquals("10 分钟", targetDiff.getOldValue());
        assertEquals("15 分钟", targetDiff.getNewValue());
        assertTrue(Boolean.TRUE.equals(targetDiff.getChanged()));
        // 对比校验：同版本 / 非法参数 400
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.compare(v1Id, v1Id))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asOtherTenantAdmin(() -> planService.compare(v1Id, v2Id))).getCode());
        // 修订审计
        assertEquals(1, auditCount("revise", v2Id));
    }

    @Test
    @DisplayName("F4.9/F4.11：执行看板超期目标与训练统计；结案后只读")
    void boardAndClose() {
        Long planId = effectivePlan("2", DONE_ASSESS);
        // 模拟训练执行：状态 4 执行中、目标状态与训练场次 / 排课数据
        jdbcTemplate.update("update focus_iep_plan set status = '4' where tenant_id = ? and id = ?", T, planId);
        jdbcTemplate.update("update focus_iep_goal set status = '2', end_date = ? where tenant_id = ? and plan_id = ? "
            + "and goal_type = '2'", LocalDate.now().minusDays(3), T, planId);
        jdbcTemplate.update("insert into focus_training_session (id, tenant_id, session_id, child_id, plan_id, start_time, "
                + "end_time, duration_sec, status, source, offline_flag, duration_exceeded, data_source, create_time) "
                + "values (9900816001, ?, 't14-session-1', ?, ?, now(), now(), 900, '1', '1', '0', '0', '2', now())",
            T, CHILD, planId);
        jdbcTemplate.update("insert into focus_training_plan (id, tenant_id, plan_item_no, plan_id, plan_version, goal_id, "
                + "child_id, level_id, weekly_times, minutes, start_date, end_date, status, exec_status, change_flag, "
                + "del_flag, create_time) values (9900816101, ?, 'TP-T14-1', ?, 1, 0, ?, 1, 2, 15, curdate(), "
                + "date_add(curdate(), interval 30 day), '1', '1', '0', '0', now())", T, planId, CHILD);
        LocalDate monday = LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        jdbcTemplate.update("insert into focus_schedule (id, tenant_id, child_id, plan_item_id, plan_date, attendance, "
                + "del_flag, create_time) values (9900816201, ?, ?, 9900816101, ?, '1', '0', now())", T, CHILD, monday);

        FocusPlanBoardVo board = asAdmin(() -> planService.board(planId));
        assertEquals(planId, board.getPlanId());
        assertEquals(1L, board.getTrainingSessionCount());
        assertEquals(15L, board.getTrainingMinutes());
        assertEquals(1, board.getWeeklyPlannedCount());
        assertEquals(1, board.getWeeklyCompletedCount());
        assertEquals(0, board.getWeeklyPlanCompletionRate().compareTo(new java.math.BigDecimal("100.00")));
        assertEquals(1, board.getOverdueGoals().size());
        assertTrue(board.getOverdueGoals().get(0).getOverdue());
        assertEquals(3L, board.getOverdueGoals().get(0).getOverdueDays());
        assertTrue(board.getOverdueTips().get(0).contains("已超期 3 天"));
        assertEquals(1, board.getGoalStatusCounts().get("2"));

        // 结案：空总结 400；禁用词 40022；成功 4→6 写入总结与时间
        ServiceException blank = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                planService.close(planId, new FocusPlanCloseBo());
                return null;
            }));
        assertEquals(400, blank.getCode());
        FocusPlanCloseBo forbidden = new FocusPlanCloseBo();
        forbidden.setCloseSummary("训练达到治愈效果");
        ServiceException forbidEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                planService.close(planId, forbidden);
                return null;
            }));
        assertEquals(FocusErrorCode.TEXT_FORBIDDEN_WORD.getCode(), forbidEx.getCode());

        FocusPlanCloseBo close = new FocusPlanCloseBo();
        close.setCloseSummary("周期结束，短期目标部分达成，建议升班后继续支持");
        asAdmin(() -> {
            planService.close(planId, close);
            return null;
        });
        FocusPlanDetailVo closed = asAdmin(() -> planService.queryDetail(planId));
        assertEquals("6", closed.getStatus());
        assertEquals("周期结束，短期目标部分达成，建议升班后继续支持", closed.getCloseSummary());
        assertNotNull(closed.getCloseTime());

        // 结案后只读：修订 / 再次结案 / 编辑 40904
        FocusPlanReviseBo revise = new FocusPlanReviseBo();
        revise.setReason("结案后修订");
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asAdmin(() -> planService.revise(planId, revise))).getCode());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                planService.close(planId, close);
                return null;
            })).getCode());
        FocusPlanUpdateBo update = new FocusPlanUpdateBo();
        update.setId(planId);
        update.setCycleStart(LocalDate.now());
        update.setCycleEnd(LocalDate.now().plusMonths(6));
        update.setSourceAssessmentId(DONE_ASSESS);
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                planService.updateDraft(update);
                return null;
            })).getCode());
    }

    /** 避免硬编码魔法值 */
    private static final class FocusPlanConstantsHelper {
        private static final String STATUS_REVISED = "7";
    }
}
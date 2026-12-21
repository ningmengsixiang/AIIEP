package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusMeetingArchiveBo;
import org.dromara.focus.domain.bo.FocusMeetingAttendeeBo;
import org.dromara.focus.domain.bo.FocusMeetingBo;
import org.dromara.focus.domain.bo.FocusMeetingSaveBo;
import org.dromara.focus.domain.bo.FocusStageReviewAuditBo;
import org.dromara.focus.domain.bo.FocusStageReviewBo;
import org.dromara.focus.domain.bo.FocusStageReviewCreateBo;
import org.dromara.focus.domain.bo.FocusStageReviewInvalidateBo;
import org.dromara.focus.domain.bo.FocusStageReviewRateBo;
import org.dromara.focus.domain.bo.FocusStageReviewReviseBo;
import org.dromara.focus.domain.bo.FocusStageReviewSubmitBo;
import org.dromara.focus.domain.event.PlanDueSoonEvent;
import org.dromara.focus.domain.event.StageReviewConfirmedEvent;
import org.dromara.focus.domain.vo.FocusExpiryScanVo;
import org.dromara.focus.domain.vo.FocusMeetingVo;
import org.dromara.focus.domain.vo.FocusStageReviewDetailVo;
import org.dromara.focus.domain.vo.FocusStageReviewVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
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
 * T15 团队会议与阶段评量服务验证（F4.5 / F4.8 / F4.10 / R09 / R16 / AC-09 / AC-15 / V09）。
 *
 * <p>测试租户 990083（对照 990084，到期任务 990085）：覆盖 TeamMeeting 生命周期与版本绑定、
 * StageReview 快照 / 逐条评分 / 提交 / 复核通过退回 / 不可增删 / 达成率参考值 / 目标联动、
 * 越权与跨租户隔离、一键带入修订、到期自动开评量与幂等扫描。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@RecordApplicationEvents
@DisplayName("T15 团队会议与阶段评量服务")
class MeetingReviewServiceTest {

    private static final String T = "990083";
    private static final String OTHER = "990084";
    private static final String EXP = "990085";

    private static final long USER = 9900830001L;
    private static final long TEACHER_A = 9900830002L;
    private static final long TEACHER_B = 9900830003L;
    private static final long CHILD = 9900831001L;
    private static final long DONE_ASSESS = 9900832001L;
    private static final long OTHER_CHILD = 9900841001L;
    private static final long OTHER_USER = 9900840001L;
    private static final long EXP_USER = 9900850001L;
    private static final long EXP_CHILD = 9900851001L;

    private static final long PLAN1 = 9900834001L;
    private static final long PLAN_VOID = 9900834002L;
    private static final long PLAN_REVISE = 9900834003L;
    private static final long PLAN_OTHER = 9900844001L;

    private static final long LONG1 = 9900835001L;
    private static final long SHORT1 = 9900835002L;
    private static final long SHORT2 = 9900835003L;
    private static final long SHORT3 = 9900835004L;
    private static final long VOID_SHORT1 = 9900835011L;
    private static final long VOID_SHORT2 = 9900835012L;
    private static final long REV_SHORT1 = 9900835021L;
    private static final long REV_SHORT2 = 9900835022L;

    private static final long EXP_PAST_PLAN = 9900854001L;
    private static final long EXP_SOON_PLAN = 9900854002L;
    private static final long EXP_FAR_PLAN = 9900854003L;
    private static final long EXP_PAST_G1 = 9900855001L;
    private static final long EXP_PAST_G2 = 9900855002L;
    private static final long EXP_PAST_LONG = 9900855003L;
    private static final long EXP_SOON_G1 = 9900855004L;

    @Autowired
    private IFocusMeetingService meetingService;

    @Autowired
    private IFocusStageReviewService reviewService;

    @Autowired
    private IFocusExpiryService expiryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ApplicationEvents events;

    @AfterEach
    void cleanup() {
        for (String tenant : List.of(T, OTHER, EXP)) {
            jdbcTemplate.update("delete from focus_stage_review_item where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_stage_review where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_team_meeting where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_iep_goal where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_iep_service where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_iep_plan where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_training_session where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_assessment where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_child_member where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_child where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_audit_log where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from focus_number_seq where tenant_id = ?", tenant);
            jdbcTemplate.update("delete from sys_user where tenant_id = ?", tenant);
        }
    }

    @BeforeEach
    void setUp() {
        cleanup();
        seedBase();
    }

    private void seedBase() {
        seedUser(USER, T, "t15_admin", "机构管理员");
        seedUser(TEACHER_A, T, "t15_teacher_a", "教师甲");
        seedUser(TEACHER_B, T, "t15_teacher_b", "教师乙");
        seedUser(OTHER_USER, OTHER, "t15_other_admin", "对照管理员");
        seedChild(CHILD, T, "C-T15-1", "测试儿童");
        seedChild(OTHER_CHILD, OTHER, "C-T15-X", "对照儿童");
        jdbcTemplate.update("insert into focus_child_member (id, tenant_id, child_id, user_id, member_role, is_primary, "
            + "del_flag, create_time) values (9900833001, ?, ?, ?, '1', '1', '0', now())", T, CHILD, TEACHER_A);
        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, "
                + "assess_date, assessor_id, status, framework_version, total_score, data_source, del_flag, create_time) "
                + "values (?, ?, 'AS-2612-9501', ?, '1', curdate(), ?, '3', 'v1', 80.00, '2', '0', now())",
            DONE_ASSESS, T, CHILD, USER);
        LocalDate today = LocalDate.now();
        seedPlan(PLAN1, T, "IEP-26-9501", CHILD, "1", "3", 1, today.minusMonths(1), today.plusMonths(1),
            today.plusWeeks(2), DONE_ASSESS);
        seedGoal(LONG1, T, PLAN1, "G-001", "1", "长期目标：提升课堂专注持续时间", null, null, "1", 1, "长期备注");
        seedGoal(SHORT1, T, PLAN1, "G-002", "2", "短期目标一：独立完成 10 分钟任务", today.minusDays(20),
            today.plusDays(20), "1", 2, "原备注");
        seedGoal(SHORT2, T, PLAN1, "G-003", "2", "短期目标二：完成两步指令", today.minusDays(20),
            today.plusDays(20), "1", 3, null);
        seedGoal(SHORT3, T, PLAN1, "G-004", "2", "短期目标三：安静就座 15 分钟", today.minusDays(20),
            today.plusDays(20), "1", 4, null);

        seedPlan(PLAN_VOID, T, "IRP-26-9502", CHILD, "2", "4", 1, today.minusMonths(1), today.plusMonths(1),
            today.plusWeeks(2), DONE_ASSESS);
        seedGoal(VOID_SHORT1, T, PLAN_VOID, "G-001", "2", "待作废评量目标一", today.minusDays(10),
            today.plusDays(10), "1", 1, null);
        seedGoal(VOID_SHORT2, T, PLAN_VOID, "G-002", "2", "待作废评量目标二", today.minusDays(10),
            today.plusDays(10), "1", 2, null);

        seedPlan(PLAN_REVISE, T, "IEP-26-9503", CHILD, "1", "4", 1, today.minusMonths(1), today.plusMonths(1),
            today.plusWeeks(2), DONE_ASSESS);
        seedGoal(REV_SHORT1, T, PLAN_REVISE, "G-001", "2", "修订带入目标一", today.minusDays(10),
            today.plusDays(10), "1", 1, "原备注");
        seedGoal(REV_SHORT2, T, PLAN_REVISE, "G-002", "2", "修订带入目标二", today.minusDays(10),
            today.plusDays(10), "1", 2, "原备注");

        seedPlan(PLAN_OTHER, OTHER, "IEP-26-9504", OTHER_CHILD, "1", "4", 1, today.minusMonths(1),
            today.minusDays(1), today.minusDays(5), DONE_ASSESS);
        seedGoal(9900845001L, OTHER, PLAN_OTHER, "G-001", "2", "对照租户目标", today.minusDays(10),
            today.plusDays(2), "1", 1, null);
    }

    private void seedUser(long id, String tenant, String username, String nick) {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, "
            + "create_time) values (?, ?, ?, ?, '0', '0', now())", id, tenant, username, nick);
    }

    private void seedChild(long id, String tenant, String no, String name) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', '2018-06-01', '1', '1', '0', '1', '0', now())",
            id, tenant, no, name);
    }

    private void seedPlan(long id, String tenant, String planNo, long childId, String planType, String status,
                          int version, LocalDate start, LocalDate end, LocalDate nextReview, long assessmentId) {
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
                + "is_current, cycle_start, cycle_end, status, source_assessment_id, summary, next_review_date, "
                + "del_flag, create_time) values (?, ?, ?, ?, ?, ?, '1', ?, ?, ?, ?, 'T15 测试计划', ?, '0', now())",
            id, tenant, planNo, childId, planType, version, start, end, status, assessmentId, nextReview);
    }

    private void seedGoal(long id, String tenant, long planId, String goalNo, String goalType, String desc,
                          LocalDate start, LocalDate end, String status, int sort, String remark) {
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
                + "goal_desc, baseline_value, target_value, measure_method, measure_freq, start_date, end_date, "
                + "owner_user_id, status, sort_order, remark, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, 'D1', ?, '3 分钟', '10 分钟', '1', '每周 1 次', ?, ?, ?, ?, ?, ?, '0', now())",
            id, tenant, planId, goalNo, goalType, desc, start, end, TEACHER_A, status, sort, remark);
    }

    private <R> R asAdmin(Supplier<R> body) {
        return asTenantUser(T, USER, true, body);
    }

    private <R> R asTeacher(long userId, Supplier<R> body) {
        return asTenantUser(T, userId, false, body);
    }

    private <R> R asOtherAdmin(Supplier<R> body) {
        return asTenantUser(OTHER, OTHER_USER, true, body);
    }

    private <R> R asExpAdmin(Supplier<R> body) {
        return asTenantUser(EXP, EXP_USER, true, body);
    }

    private <R> R asTenantUser(String tenant, long userId, boolean admin, Supplier<R> body) {
        try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
            mocked.when(LoginHelper::getUserId).thenReturn(userId);
            mocked.when(LoginHelper::isSuperAdmin).thenReturn(admin);
            mocked.when(LoginHelper::isTenantAdmin).thenReturn(admin);
            mocked.when(LoginHelper::isLogin).thenReturn(false);
            mocked.when(LoginHelper::getLoginUser).thenReturn(null);
            return TenantHelper.dynamic(tenant, body);
        }
    }

    private FocusMeetingSaveBo meetingBo(Long planId, int attendeeCount) {
        FocusMeetingSaveBo bo = new FocusMeetingSaveBo();
        bo.setPlanId(planId);
        bo.setMeetingTime(new Date());
        bo.setPlace("康复楼会议室");
        bo.setGuardianAttended("1");
        bo.setMinutes("初稿纪要");
        bo.setDecision("初稿决议");
        bo.setAttachmentIds("101,102");
        List<FocusMeetingAttendeeBo> attendees = new ArrayList<>();
        for (int i = 1; i <= attendeeCount; i++) {
            FocusMeetingAttendeeBo a = new FocusMeetingAttendeeBo();
            a.setName(i == 1 ? "教师甲" : "家长" + i);
            a.setRole(i == 1 ? "班主任" : "监护人");
            a.setAttended(i != 2);
            attendees.add(a);
        }
        bo.setAttendees(attendees);
        return bo;
    }

    private FocusStageReviewCreateBo createBo(Long planId) {
        FocusStageReviewCreateBo bo = new FocusStageReviewCreateBo();
        bo.setPlanId(planId);
        return bo;
    }

    private FocusStageReviewRateBo rateBo(long goalId, String level, String basis, String suggestion) {
        FocusStageReviewRateBo bo = new FocusStageReviewRateBo();
        bo.setGoalId(goalId);
        bo.setAchieveLevel(level);
        bo.setBasis(basis);
        bo.setSuggestion(suggestion);
        return bo;
    }

    private FocusStageReviewAuditBo auditBo(boolean pass, String comment) {
        FocusStageReviewAuditBo bo = new FocusStageReviewAuditBo();
        bo.setPass(pass);
        bo.setComment(comment);
        return bo;
    }

    private FocusStageReviewSubmitBo submitBo(String comment) {
        FocusStageReviewSubmitBo bo = new FocusStageReviewSubmitBo();
        bo.setComment(comment);
        return bo;
    }

    private int auditCount(String module, String action, String objId) {
        Integer n = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? "
            + "and module = ? and action = ? and obj_id = ?", Integer.class, T, module, action, objId);
        return n == null ? 0 : n;
    }

    private void approveReview(long reviewId) {
        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(SHORT1, "1", "课堂观察达成 10 分钟任务", "保持并泛化到集体课堂"));
            return null;
        });
        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(SHORT2, "2", "两步指令完成其中一步", "增加提示层级训练"));
            return null;
        });
        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(SHORT3, "3", "安静就座时长未达到 15 分钟", "拆分任务步骤"));
            return null;
        });
        asTeacher(TEACHER_A, () -> {
            reviewService.submit(reviewId, submitBo("阶段评量提交"));
            return null;
        });
        asAdmin(() -> {
            reviewService.audit(reviewId, auditBo(true, "复核通过"));
            return null;
        });
    }

    @Test
    @DisplayName("F4.5：团队会议创建绑定计划版本、参会人≥2、编辑、归档只读、数据范围与跨租户")
    void meetingLifecycle() {
        // 参会人不足 2 人拒绝
        ServiceException tooFew = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> meetingService.create(meetingBo(PLAN1, 1))));
        assertEquals(400, tooFew.getCode());

        Long meetingId = asTeacher(TEACHER_A, () -> meetingService.create(meetingBo(PLAN1, 2)));
        assertNotNull(meetingId);
        FocusMeetingVo created = asTeacher(TEACHER_A, () -> meetingService.queryDetail(meetingId));
        assertNotNull(created);
        assertTrue(created.getMeetingNo().startsWith("MT-"));
        assertEquals(PLAN1, created.getPlanId());
        assertEquals("IEP-26-9501", created.getPlanNo());
        assertEquals(1, created.getPlanVersion());
        assertEquals(CHILD, created.getChildId());
        assertEquals("测试儿童", created.getChildName());
        assertEquals("1", created.getStatus());
        assertEquals(TEACHER_A, created.getHostUserId());
        assertEquals("教师甲", created.getHostName());
        assertEquals(2, created.getAttendees().size());
        assertTrue(created.getAttendees().get(0).getAttended());
        assertFalse(created.getAttendees().get(1).getAttended());
        assertEquals("1", created.getGuardianAttended());
        assertEquals("101,102", created.getAttachmentIds());
        assertEquals(1, auditCount("meeting", "add", String.valueOf(meetingId)));

        // 修改待补充会议：不可跨计划
        FocusMeetingSaveBo crossPlan = meetingBo(PLAN_VOID, 2);
        crossPlan.setId(meetingId);
        ServiceException crossEx = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                meetingService.update(crossPlan);
                return null;
            }));
        assertEquals(400, crossEx.getCode());

        FocusMeetingSaveBo edit = meetingBo(PLAN1, 3);
        edit.setId(meetingId);
        edit.setPlace("线上会议");
        asTeacher(TEACHER_A, () -> {
            meetingService.update(edit);
            return null;
        });
        FocusMeetingVo updated = asAdmin(() -> meetingService.queryDetail(meetingId));
        assertEquals("线上会议", updated.getPlace());
        assertEquals(3, updated.getAttendees().size());
        assertEquals("1", updated.getStatus());
        assertEquals(1, auditCount("meeting", "edit", String.valueOf(meetingId)));

        // 归档必须纪要 + 决议
        FocusMeetingArchiveBo incomplete = new FocusMeetingArchiveBo();
        incomplete.setMinutes(" ");
        incomplete.setDecision("决议");
        ServiceException archiveEx = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                meetingService.archive(meetingId, incomplete);
                return null;
            }));
        assertEquals(400, archiveEx.getCode());

        FocusMeetingArchiveBo archive = new FocusMeetingArchiveBo();
        archive.setMinutes("归档纪要：确定下阶段训练重点");
        archive.setDecision("决议：每周增加 1 次个别训练");
        asTeacher(TEACHER_A, () -> {
            meetingService.archive(meetingId, archive);
            return null;
        });
        FocusMeetingVo archived = asAdmin(() -> meetingService.queryDetail(meetingId));
        assertEquals("2", archived.getStatus());
        assertEquals("归档纪要：确定下阶段训练重点", archived.getMinutes());
        assertEquals(1, auditCount("meeting", "archive", String.valueOf(meetingId)));

        // 归档后不可修改 / 重复归档
        ServiceException archivedEditEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                meetingService.update(edit);
                return null;
            }));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), archivedEditEx.getCode());
        ServiceException archiveAgainEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                meetingService.archive(meetingId, archive);
                return null;
            }));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), archiveAgainEx.getCode());

        // 列表筛选计划 & 数据范围：教师乙越权 40303 + scope_denied 审计，列表为空
        FocusMeetingBo q = new FocusMeetingBo();
        q.setPlanId(PLAN1);
        q.setChildName("测试");
        var adminPage = asAdmin(() -> meetingService.queryPageList(q, new PageQuery(1, 20)));
        assertEquals(1, adminPage.getTotal());
        var teacherBPage = asTeacher(TEACHER_B, () -> meetingService.queryPageList(new FocusMeetingBo(), new PageQuery(1, 20)));
        assertEquals(0, teacherBPage.getTotal());
        ServiceException denied = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_B, () -> meetingService.queryDetail(meetingId)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), denied.getCode());
        Integer deniedAudit = jdbcTemplate.queryForObject("select count(*) from focus_audit_log where tenant_id = ? "
            + "and module = 'child' and action = 'scope_denied' and obj_id = ?", Integer.class, T, String.valueOf(CHILD));
        assertEquals(1, deniedAudit);

        // 跨租户访问 404 / 列表空
        ServiceException crossTenant = assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> meetingService.queryDetail(meetingId)));
        assertEquals(404, crossTenant.getCode());
        assertEquals(0L, asOtherAdmin(() -> meetingService.queryPageList(new FocusMeetingBo(),
            new PageQuery(1, 20))).getTotal());
    }

    @Test
    @DisplayName("F4.8/R09/AC-09：阶段评量快照短期目标、逐条评分、提交复核、退回、通过计算达成率并联动目标")
    void stageReviewLifecycle() {
        Long reviewId = asTeacher(TEACHER_A, () -> reviewService.create(createBo(PLAN1)));
        assertNotNull(reviewId);
        // 计划 3 已生效 → 5 待复评
        assertEquals("5", jdbcTemplate.queryForObject("select status from focus_iep_plan where id = ?",
            String.class, PLAN1));

        // 同版本重复创建 40905
        ServiceException dup = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> reviewService.create(createBo(PLAN1))));
        assertEquals(FocusErrorCode.REVIEW_EXISTS_FOR_VERSION.getCode(), dup.getCode());

        // 快照仅短期目标（3 项），评量项未评分无默认值
        FocusStageReviewDetailVo detail = asTeacher(TEACHER_A, () -> reviewService.queryDetail(reviewId));
        assertTrue(detail.getReviewNo().startsWith("SM-"));
        assertEquals("0", detail.getStatus());
        assertEquals(PLAN1, detail.getPlanId());
        assertEquals(1, detail.getPlanVersion());
        assertEquals(CHILD, detail.getChildId());
        assertEquals(TEACHER_A, detail.getReviewerId());
        assertEquals("教师甲", detail.getReviewerName());
        assertEquals(LocalDate.now(), detail.getReviewDate());
        assertEquals(3, detail.getItems().size());
        assertEquals(3, detail.getItemCount());
        assertEquals(0, detail.getRatedCount());
        assertNull(detail.getOverallRate());
        for (var item : detail.getItems()) {
            assertNull(item.getAchieveLevel());
            assertNotNull(item.getDataSnapshot());
            assertEquals(0, ((Number) item.getDataSnapshot().get("trainingCount")).intValue());
            assertNotEquals(LONG1, item.getGoalId());
        }
        assertEquals("短期目标一：独立完成 10 分钟任务", detail.getItems().get(0).getGoalDesc());
        assertEquals("G-002", detail.getItems().get(0).getGoalNo());
        assertEquals(1, auditCount("review", "add", String.valueOf(reviewId)));
        Integer planOpenAudit = jdbcTemplate.queryForObject("select count(*) from focus_audit_log "
            + "where tenant_id = ? and module = 'plan' and action = 'edit' and obj_id = ? "
            + "and after_json like '%open_review%'", Integer.class, T, String.valueOf(PLAN1));
        assertTrue(planOpenAudit != null && planOpenAudit >= 1);

        // 快照不随后续目标变更 / 新增而变化
        jdbcTemplate.update("update focus_iep_goal set goal_desc = '创建后修改的目标描述' where id = ?", SHORT1);
        FocusStageReviewDetailVo afterGoalChange = asTeacher(TEACHER_A, () -> reviewService.queryDetail(reviewId));
        assertEquals(3, afterGoalChange.getItems().size());
        assertEquals("短期目标一：独立完成 10 分钟任务", afterGoalChange.getItems().get(0).getGoalDesc());

        // 未评分不可提交
        ServiceException unrated = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                reviewService.submit(reviewId, submitBo(null));
                return null;
            }));
        assertEquals(400, unrated.getCode());

        // 评量项只来自快照不可增删；达成程度无默认且只能 1-4；依据必填
        ServiceException unknownGoal = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                reviewService.rate(reviewId, rateBo(LONG1, "1", "依据", null));
                return null;
            }));
        assertEquals(400, unknownGoal.getCode());
        ServiceException badLevel = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                reviewService.rate(reviewId, rateBo(SHORT1, "5", "依据", null));
                return null;
            }));
        assertEquals(400, badLevel.getCode());
        ServiceException noBasis = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                reviewService.rate(reviewId, rateBo(SHORT1, "1", " ", null));
                return null;
            }));
        assertEquals(400, noBasis.getCode());

        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(SHORT1, "1", "课堂观察达成", "保持并泛化到集体课堂"));
            return null;
        });
        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(SHORT2, "2", "完成部分步骤", "增加提示层级训练"));
            return null;
        });
        // 未评完 3 项前仍不可提交
        ServiceException partial = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                reviewService.submit(reviewId, submitBo(null));
                return null;
            }));
        assertEquals(400, partial.getCode());
        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(SHORT3, "3", "未能达成", "拆分任务步骤"));
            return null;
        });
        asTeacher(TEACHER_A, () -> {
            reviewService.submit(reviewId, submitBo("评量整体说明"));
            return null;
        });
        assertEquals("1", jdbcTemplate.queryForObject("select status from focus_stage_review where id = ?",
            String.class, reviewId));
        assertEquals(1, auditCount("review", "submit", String.valueOf(reviewId)));

        // 待复核不可再评分
        ServiceException rateSubmitted = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                reviewService.rate(reviewId, rateBo(SHORT3, "3", "再次评分", null));
                return null;
            }));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), rateSubmitted.getCode());

        // 退回必须填意见；退回回到待评，可重新评分再提交
        ServiceException rejectNoComment = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                reviewService.audit(reviewId, auditBo(false, " "));
                return null;
            }));
        assertEquals(400, rejectNoComment.getCode());
        asAdmin(() -> {
            reviewService.audit(reviewId, auditBo(false, "依据需补充"));
            return null;
        });
        Map<String, Object> rejected = jdbcTemplate.queryForMap(
            "select status, overall_rate, audit_comment, auditor_id from focus_stage_review where id = ?", reviewId);
        assertEquals("0", rejected.get("status"));
        assertNull(rejected.get("overall_rate"));
        assertEquals("依据需补充", rejected.get("audit_comment"));
        assertEquals(USER, ((Number) rejected.get("auditor_id")).longValue());

        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(SHORT3, "3", "未达成（补充观察记录）", "分层任务训练"));
            return null;
        });
        asTeacher(TEACHER_A, () -> {
            reviewService.submit(reviewId, submitBo("补充后再次提交"));
            return null;
        });
        asAdmin(() -> {
            reviewService.audit(reviewId, auditBo(true, "复核通过"));
            return null;
        });

        // 复核通过：达成率 =（1 达成 + 0.5×1 部分达成）/ 3 = 50.00；目标状态联动；事件发布
        FocusStageReviewDetailVo confirmed = asAdmin(() -> reviewService.queryDetail(reviewId));
        assertEquals("2", confirmed.getStatus());
        assertEquals(0, new BigDecimal("50.00").compareTo(confirmed.getOverallRate()));
        assertEquals(USER, confirmed.getAuditorId());
        assertEquals("机构管理员", confirmed.getAuditorName());
        assertEquals("复核通过", confirmed.getAuditComment());
        assertNotNull(confirmed.getAuditTime());
        assertEquals(3, confirmed.getRatedCount());
        assertEquals("3", jdbcTemplate.queryForObject("select status from focus_iep_goal where id = ?",
            String.class, SHORT1));
        assertEquals("2", jdbcTemplate.queryForObject("select status from focus_iep_goal where id = ?",
            String.class, SHORT2));
        assertEquals("4", jdbcTemplate.queryForObject("select status from focus_iep_goal where id = ?",
            String.class, SHORT3));
        assertEquals("1", jdbcTemplate.queryForObject("select status from focus_iep_goal where id = ?",
            String.class, LONG1));
        assertEquals(1, events.stream(StageReviewConfirmedEvent.class).count());
        StageReviewConfirmedEvent event = events.stream(StageReviewConfirmedEvent.class).findFirst().orElseThrow();
        assertEquals(reviewId, event.reviewId());
        assertEquals(PLAN1, event.planId());
        assertEquals(0, new BigDecimal("50.00").compareTo(event.overallRate()));
        assertEquals(2, auditCount("review", "review", String.valueOf(reviewId)));
        assertEquals(2, auditCount("review", "submit", String.valueOf(reviewId)));

        // 已确认不可改 / 不可再作废 / 同版本仍不可重复创建
        ServiceException confirmedRate = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                reviewService.rate(reviewId, rateBo(SHORT1, "1", "修改", null));
                return null;
            }));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), confirmedRate.getCode());
        ServiceException confirmedSubmit = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> {
                reviewService.submit(reviewId, submitBo(null));
                return null;
            }));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), confirmedSubmit.getCode());
        ServiceException confirmedAudit = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                reviewService.audit(reviewId, auditBo(true, "再次复核"));
                return null;
            }));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), confirmedAudit.getCode());
        ServiceException confirmedInvalidate = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                reviewService.invalidate(reviewId, new FocusStageReviewInvalidateBo());
                return null;
            }));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), confirmedInvalidate.getCode());
        ServiceException dupConfirmed = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> reviewService.create(createBo(PLAN1))));
        assertEquals(FocusErrorCode.REVIEW_EXISTS_FOR_VERSION.getCode(), dupConfirmed.getCode());

        // 列表筛选与字段、数据范围、跨租户
        FocusStageReviewBo query = new FocusStageReviewBo();
        query.setPlanId(PLAN1);
        query.setStatus("2");
        query.setChildName("测试");
        var adminPage = asAdmin(() -> reviewService.queryPageList(query, new PageQuery(1, 20)));
        assertEquals(1, adminPage.getTotal());
        FocusStageReviewVo row = adminPage.getRows().get(0);
        assertEquals(reviewId, row.getId());
        assertEquals("IEP-26-9501", row.getPlanNo());
        assertEquals(3, row.getItemCount());
        assertEquals(3, row.getRatedCount());
        assertEquals(0, new BigDecimal("50.00").compareTo(row.getOverallRate()));
        var teacherBPage = asTeacher(TEACHER_B, () -> reviewService.queryPageList(new FocusStageReviewBo(),
            new PageQuery(1, 20)));
        assertEquals(0, teacherBPage.getTotal());
        ServiceException denied = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_B, () -> reviewService.queryDetail(reviewId)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), denied.getCode());
        ServiceException crossTenant = assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> reviewService.queryDetail(reviewId)));
        assertEquals(404, crossTenant.getCode());
        assertEquals(0, asOtherAdmin(() -> reviewService.queryPageList(new FocusStageReviewBo(),
            new PageQuery(1, 20))).getTotal());
    }

    @Test
    @DisplayName("F4.8：阶段评量作废后同版本可重新发起；待评/待复核才可作废")
    void stageReviewInvalidate() {
        Long firstId = asTeacher(TEACHER_A, () -> reviewService.create(createBo(PLAN_VOID)));
        assertEquals("5", jdbcTemplate.queryForObject("select status from focus_iep_plan where id = ?",
            String.class, PLAN_VOID));
        FocusStageReviewInvalidateBo invalidate = new FocusStageReviewInvalidateBo();
        invalidate.setReason("重复发起，作废重评");
        asAdmin(() -> {
            reviewService.invalidate(firstId, invalidate);
            return null;
        });
        Map<String, Object> row = jdbcTemplate.queryForMap(
            "select status, remark from focus_stage_review where id = ?", firstId);
        assertEquals("3", row.get("status"));
        assertEquals("重复发起，作废重评", row.get("remark"));
        assertEquals(1, auditCount("review", "invalidate", String.valueOf(firstId)));

        // 作废后同版本允许重新创建（计划已为待复评 5）
        Long secondId = asTeacher(TEACHER_A, () -> reviewService.create(createBo(PLAN_VOID)));
        assertNotEquals(firstId, secondId);
        FocusStageReviewDetailVo second = asTeacher(TEACHER_A, () -> reviewService.queryDetail(secondId));
        assertEquals("0", second.getStatus());
        assertEquals(2, second.getItems().size());
        ServiceException dup = assertThrows(ServiceException.class,
            () -> asTeacher(TEACHER_A, () -> reviewService.create(createBo(PLAN_VOID))));
        assertEquals(FocusErrorCode.REVIEW_EXISTS_FOR_VERSION.getCode(), dup.getCode());
    }

    @Test
    @DisplayName("AC-09：已确认阶段评量一键带入修订生成 vN+1 草稿并写入调整建议，旧版保留")
    void stageReviewRevise() {
        Long reviewId = asTeacher(TEACHER_A, () -> reviewService.create(createBo(PLAN_REVISE)));
        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(REV_SHORT1, "2", "部分达成", "增加视觉提示日程表"));
            return null;
        });
        asTeacher(TEACHER_A, () -> {
            reviewService.rate(reviewId, rateBo(REV_SHORT2, "1", "已达成", null));
            return null;
        });
        asTeacher(TEACHER_A, () -> {
            reviewService.submit(reviewId, submitBo("提交修订前评量"));
            return null;
        });
        asAdmin(() -> {
            reviewService.audit(reviewId, auditBo(true, "复核通过"));
            return null;
        });
        // 评量通过后计划为 5 待复评且仍为当前版本
        assertEquals("5", jdbcTemplate.queryForObject("select status from focus_iep_plan where id = ?",
            String.class, PLAN_REVISE));
        String reviewNo = jdbcTemplate.queryForObject("select review_no from focus_stage_review where id = ?",
            String.class, reviewId);

        FocusStageReviewReviseBo revise = new FocusStageReviewReviseBo();
        Long newPlanId = asAdmin(() -> reviewService.revisePlan(reviewId, revise));
        assertNotNull(newPlanId);
        assertNotEquals(PLAN_REVISE, newPlanId);
        Map<String, Object> oldPlan = jdbcTemplate.queryForMap(
            "select status, is_current from focus_iep_plan where id = ?", PLAN_REVISE);
        assertEquals("5", oldPlan.get("status"));
        assertEquals("0", oldPlan.get("is_current"));
        Map<String, Object> newPlan = jdbcTemplate.queryForMap(
            "select plan_no, child_id, plan_type, version_no, parent_plan_id, is_current, status, revise_reason "
                + "from focus_iep_plan where id = ?", newPlanId);
        assertEquals(CHILD, ((Number) newPlan.get("child_id")).longValue());
        assertEquals("1", newPlan.get("plan_type"));
        assertEquals(2, ((Number) newPlan.get("version_no")).intValue());
        assertEquals(PLAN_REVISE, ((Number) newPlan.get("parent_plan_id")).longValue());
        assertEquals("1", newPlan.get("is_current"));
        assertEquals("0", newPlan.get("status"));
        assertTrue(String.valueOf(newPlan.get("revise_reason")).contains(reviewNo));

        List<Map<String, Object>> newGoals = jdbcTemplate.queryForList(
            "select goal_no, remark from focus_iep_goal where tenant_id = ? and plan_id = ? order by goal_no",
            T, newPlanId);
        assertEquals(2, newGoals.size());
        assertEquals("原备注；评量建议：增加视觉提示日程表", newGoals.get(0).get("remark"));
        assertEquals("原备注", newGoals.get(1).get("remark"));
        assertEquals(1, auditCount("review", "revise", String.valueOf(reviewId)));
        Integer newPlanReviseAudit = jdbcTemplate.queryForObject("select count(*) from focus_audit_log "
            + "where tenant_id = ? and module = 'plan' and action = 'revise' and obj_id = ?",
            Integer.class, T, String.valueOf(newPlanId));
        assertEquals(1, newPlanReviseAudit);
        assertEquals("2", jdbcTemplate.queryForObject("select status from focus_stage_review where id = ?",
            String.class, reviewId));

        // 旧版本已非当前，重复带入修订 40904
        ServiceException repeat = assertThrows(ServiceException.class,
            () -> asAdmin(() -> reviewService.revisePlan(reviewId, revise)));
        assertEquals(FocusErrorCode.STATE_NOT_ALLOWED.getCode(), repeat.getCode());
    }

    @Test
    @DisplayName("F4.10/R16/UC-26：到期计划置待复评并自动生成评量（幂等）、14 天计划提醒、7 天目标提醒与评量超期")
    void expiryScan() {
        LocalDate today = LocalDate.now();
        seedUser(EXP_USER, EXP, "t15_exp_admin", "到期测试管理员");
        seedChild(EXP_CHILD, EXP, "C-T15-E1", "到期测试儿童");
        seedPlan(EXP_PAST_PLAN, EXP, "IRP-26-9601", EXP_CHILD, "2", "4", 2,
            today.minusMonths(6), today.minusDays(1), today.minusDays(5), 9900852001L);
        seedGoal(EXP_PAST_LONG, EXP, EXP_PAST_PLAN, "G-001", "1", "到期计划长期目标", today.minusMonths(6),
            today.plusDays(2), "1", 1, null);
        seedGoal(EXP_PAST_G1, EXP, EXP_PAST_PLAN, "G-002", "2", "到期计划短期目标一", today.minusMonths(6),
            today.plusDays(2), "1", 2, null);
        seedGoal(EXP_PAST_G2, EXP, EXP_PAST_PLAN, "G-003", "2", "到期计划短期目标二", today.minusMonths(6),
            today.plusDays(20), "2", 3, null);
        seedPlan(EXP_SOON_PLAN, EXP, "IEP-26-9602", EXP_CHILD, "1", "3", 1,
            today.minusMonths(5), today.plusDays(7), today.plusDays(7), 9900852002L);
        seedGoal(EXP_SOON_G1, EXP, EXP_SOON_PLAN, "G-001", "2", "14 天内到期计划目标", today.minusMonths(1),
            today.plusDays(10), "1", 1, null);
        seedPlan(EXP_FAR_PLAN, EXP, "SJ-26-9603", EXP_CHILD, "3", "3", 1,
            today.minusMonths(5), today.plusDays(15), today.plusDays(15), 9900852003L);

        FocusExpiryScanVo first = asExpAdmin(() -> expiryService.scanTenant(EXP));
        assertEquals(1, first.getTenants());
        assertEquals(1, first.getPlanOpened());
        assertEquals(1, first.getReviewsCreated());
        assertEquals(1, first.getPlanDueReminders());
        assertEquals(1, first.getGoalDueReminders());
        assertEquals(1, first.getReviewOverdueReminders());
        assertEquals(1, events.stream(PlanDueSoonEvent.class).count());

        assertEquals("5", jdbcTemplate.queryForObject("select status from focus_iep_plan where id = ?",
            String.class, EXP_PAST_PLAN));
        assertEquals("3", jdbcTemplate.queryForObject("select status from focus_iep_plan where id = ?",
            String.class, EXP_SOON_PLAN));
        assertEquals("3", jdbcTemplate.queryForObject("select status from focus_iep_plan where id = ?",
            String.class, EXP_FAR_PLAN));
        List<Map<String, Object>> reviews = jdbcTemplate.queryForList(
            "select id, review_no, plan_id, plan_version, child_id, review_date, reviewer_id, status, overall_rate "
                + "from focus_stage_review where tenant_id = ? and plan_id = ?", EXP, EXP_PAST_PLAN);
        assertEquals(1, reviews.size());
        Map<String, Object> review = reviews.get(0);
        long reviewId = ((Number) review.get("id")).longValue();
        assertTrue(String.valueOf(review.get("review_no")).startsWith("SM-"));
        assertEquals(2, ((Number) review.get("plan_version")).intValue());
        assertEquals(EXP_CHILD, ((Number) review.get("child_id")).longValue());
        assertEquals(today.toString(), String.valueOf(review.get("review_date")));
        assertNull(review.get("reviewer_id"));
        assertEquals("0", review.get("status"));
        assertNull(review.get("overall_rate"));
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
            "select goal_id, goal_desc, achieve_level from focus_stage_review_item where tenant_id = ? "
                + "and review_id = ? order by sort_order", EXP, reviewId);
        assertEquals(2, items.size());
        assertEquals(EXP_PAST_G1, ((Number) items.get(0).get("goal_id")).longValue());
        assertEquals("到期计划短期目标一", items.get(0).get("goal_desc"));
        assertNull(items.get(0).get("achieve_level"));
        assertEquals(EXP_PAST_G2, ((Number) items.get(1).get("goal_id")).longValue());
        Integer autoReviewAudit = jdbcTemplate.queryForObject("select count(*) from focus_audit_log "
            + "where tenant_id = ? and module = 'review' and action = 'add' and obj_id = ? "
            + "and after_json like '%expiry_job%'", Integer.class, EXP, String.valueOf(reviewId));
        assertEquals(1, autoReviewAudit);
        Integer autoPlanAudit = jdbcTemplate.queryForObject("select count(*) from focus_audit_log "
            + "where tenant_id = ? and module = 'plan' and action = 'edit' and obj_id = ? "
            + "and after_json like '%auto_open_review%'", Integer.class, EXP, String.valueOf(EXP_PAST_PLAN));
        assertEquals(1, autoPlanAudit);

        // 幂等：重复扫描不重复创建同版本有效评量、不重复推进状态
        FocusExpiryScanVo second = asExpAdmin(() -> expiryService.scanTenant(EXP));
        assertEquals(1, second.getTenants());
        assertEquals(0, second.getPlanOpened());
        assertEquals(0, second.getReviewsCreated());
        assertEquals(1, second.getPlanDueReminders());
        assertEquals(1, second.getGoalDueReminders());
        assertEquals(1, second.getReviewOverdueReminders());
        assertEquals(1, jdbcTemplate.queryForObject("select count(*) from focus_stage_review where tenant_id = ? "
            + "and plan_id = ?", Integer.class, EXP, EXP_PAST_PLAN));
        assertEquals(2, events.stream(PlanDueSoonEvent.class).count());

        // 已有有效评量后手动再次创建仍按 40905 拒绝
        ServiceException dup = assertThrows(ServiceException.class,
            () -> asExpAdmin(() -> reviewService.create(createBo(EXP_PAST_PLAN))));
        assertEquals(FocusErrorCode.REVIEW_EXISTS_FOR_VERSION.getCode(), dup.getCode());
    }
}
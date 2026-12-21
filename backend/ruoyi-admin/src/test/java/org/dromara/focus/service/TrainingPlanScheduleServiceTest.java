package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusLevelBo;
import org.dromara.focus.domain.bo.FocusLevelStatusBo;
import org.dromara.focus.domain.bo.FocusScheduleAttendanceBo;
import org.dromara.focus.domain.bo.FocusScheduleBo;
import org.dromara.focus.domain.bo.FocusTrainingPlanBo;
import org.dromara.focus.domain.bo.FocusTrainingPlanResolveBo;
import org.dromara.focus.domain.event.PlanEffectiveEvent;
import org.dromara.focus.domain.vo.FocusLevelVo;
import org.dromara.focus.domain.vo.FocusScheduleWeekVo;
import org.dromara.focus.domain.vo.FocusTrainingPlanVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * 关卡库 / 训练计划项聚合 / 排课考勤服务验证（T17 / F5.1 / F5.2 / F12.3 / R08 / R09）。
 *
 * <p>独立测试租户 990088（对照 990089）；覆盖关卡新增修改上下架、训练计划项新增 / 筛选 / 修改 /
 * 停用 / 目标变更确认（keep / replace / void）与 PlanEffective 事件标记、排课周视图 / 去重 / 跨天改期 /
 * 考勤与训练场次关联、儿童数据范围与跨租户隔离、审计。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("TrainingPlanScheduleService 关卡库 / 训练计划项 / 排课考勤")
class TrainingPlanScheduleServiceTest {

    private static final String T = "990088";
    private static final String OTHER = "990089";
    private static final long ADMIN = 9900880001L;
    private static final long TEACHER_A = 9900880002L;
    private static final long TEACHER_B = 9900880003L;
    private static final long CHILD = 9900881001L;
    private static final long CHILD2 = 9900881002L;
    private static final long DEPT1 = 9900883001L;
    private static final long DEPT2 = 9900883002L;
    private static final long PLAN1 = 9900884001L;
    private static final long PLAN2 = 9900884002L;
    private static final long GOAL_LONG = 9900885001L;
    private static final long GOAL_A = 9900885002L;
    private static final long GOAL_B = 9900885003L;
    private static final long PLAN2_NEW = 9900884011L;
    private static final long NEW_GOAL_LONG = 9900885101L;
    private static final long NEW_GOAL_A = 9900885102L;
    private static final long NEW_GOAL_C = 9900885103L;
    private static final long LEVEL_ID = 9900886001L;

    @Autowired
    private IFocusLevelService levelService;

    @Autowired
    private IFocusTrainingPlanService trainingPlanService;

    @Autowired
    private IFocusScheduleService scheduleService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private LocalDate today;

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_schedule where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_session where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_goal where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child_member where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_level where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_dimension where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_user where tenant_id in (?, ?)", T, OTHER);
    }

    @BeforeEach
    void setUp() {
        cleanup();
        today = LocalDate.now();
        seedBase();
    }

    private void seedBase() {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't17_admin', '机构管理员', '0', '0', now())", ADMIN, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't17_teacher_a', '教师甲', '0', '0', now())", TEACHER_A, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't17_teacher_b', '教师乙', '0', '0', now())", TEACHER_B, T);
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, status, "
            + "del_flag, create_time) values (9900887001, ?, 'D-T17', 'T17 测试维度', 1, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T17-1', '排课测试儿童甲', '1', '2018-06-01', ?, '1', '1', '0', '1', '0', now())",
            CHILD, T, DEPT1);
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T17-2', '排课测试儿童乙', '1', '2018-06-01', ?, '1', '1', '0', '1', '0', now())",
            CHILD2, T, DEPT2);
        jdbcTemplate.update("insert into focus_child_member (id, tenant_id, child_id, user_id, member_role, is_primary, "
            + "del_flag, create_time) values (9900888001, ?, ?, ?, '1', '1', '0', now())", T, CHILD, TEACHER_A);
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, "
                + "signer_name, sign_time, expire_date, status, del_flag, create_time) "
                + "values (9900888101, ?, 'CT-T17-1', ?, '1', 1, '测试监护人', now(), ?, '1', '0', now())",
            T, CHILD, today.plusYears(1));
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, "
                + "signer_name, sign_time, expire_date, status, del_flag, create_time) "
                + "values (9900888102, ?, 'CT-T17-2', ?, '1', 1, '测试监护人', now(), ?, '1', '0', now())",
            T, CHILD2, today.plusYears(1));

        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
                + "is_current, cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, create_time) "
                + "values (?, ?, 'IEP-T17-001', ?, '1', 1, '1', ?, ?, '4', 0, 'T17 生效计划', '0', now())",
            PLAN1, T, CHILD, today.minusDays(5), today.plusDays(90));
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
                + "is_current, cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, create_time) "
                + "values (?, ?, 'IEP-T17-002', ?, '1', 1, '1', ?, ?, '3', 0, 'T17 第二儿童计划', '0', now())",
            PLAN2, T, CHILD2, today.minusDays(5), today.plusDays(90));
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
                + "goal_desc, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, 'G-01', '1', 'D-T17', '长期目标：提升注意力持续性', '1', 0, '0', now())",
            GOAL_LONG, T, PLAN1);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
                + "goal_desc, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, 'G-02', '2', 'D-T17', '短期目标 A：独立完成 3 轮舒尔特方格', '2', 1, '0', now())",
            GOAL_A, T, PLAN1);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
                + "goal_desc, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, 'G-03', '2', 'D-T17', '短期目标 B：连续 5 分钟目光跟随', '1', 2, '0', now())",
            GOAL_B, T, PLAN1);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
                + "goal_desc, status, sort_order, del_flag, create_time) "
                + "values (9900885004, ?, ?, 'G-X', '2', 'D-T17', '第二儿童短期目标', '1', 1, '0', now())",
            T, PLAN2);
        jdbcTemplate.update("insert into focus_level (id, tenant_id, level_code, level_name, dimensions, difficulty, "
                + "play_desc, duration_sec, age_range, asset_version, game_type, status, sort_order, del_flag, create_time) "
                + "values (?, ?, 'LV-T17-1', 'T17 测试关卡', 'D-T17', '1', '点击目标图形', 180, '4-9', 'v1', '2d_touch', "
                + "'1', 1, '0', now())", LEVEL_ID, T);
    }

    private <R> R asAdmin(Supplier<R> body) {
        return asUser(ADMIN, true, body);
    }

    private <R> R asTeacherA(Supplier<R> body) {
        return asUser(TEACHER_A, false, body);
    }

    private <R> R asTeacherB(Supplier<R> body) {
        return asUser(TEACHER_B, false, body);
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

    private <R> R asOtherAdmin(Supplier<R> body) {
        try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
            mocked.when(LoginHelper::getUserId).thenReturn(9900890001L);
            mocked.when(LoginHelper::isSuperAdmin).thenReturn(true);
            mocked.when(LoginHelper::isTenantAdmin).thenReturn(true);
            mocked.when(LoginHelper::isLogin).thenReturn(false);
            mocked.when(LoginHelper::getLoginUser).thenReturn(null);
            return TenantHelper.dynamic(OTHER, body);
        }
    }

    private FocusLevelBo levelBo(String code, String name) {
        FocusLevelBo bo = new FocusLevelBo();
        bo.setLevelCode(code);
        bo.setLevelName(name);
        bo.setDimensions("D-T17");
        bo.setDifficulty("2");
        bo.setPlayDesc("听指令点击 10 个目标");
        bo.setDurationSec(240);
        bo.setAgeRange("5-8");
        bo.setAssetVersion("v1.2");
        bo.setGameType("2d_touch");
        bo.setStatus("1");
        bo.setSortOrder(5);
        bo.setRemark("T17 关卡");
        return bo;
    }

    private FocusLevelStatusBo statusBo(String status) {
        FocusLevelStatusBo bo = new FocusLevelStatusBo();
        bo.setStatus(status);
        return bo;
    }

    private FocusTrainingPlanBo itemBo(long planId, long goalId) {
        FocusTrainingPlanBo bo = new FocusTrainingPlanBo();
        bo.setPlanId(planId);
        bo.setGoalId(goalId);
        bo.setLevelId(LEVEL_ID);
        bo.setWeeklyTimes(3);
        bo.setMinutes(20);
        bo.setImplementerId(TEACHER_A);
        bo.setPlace("资源教室");
        bo.setStartDate(today);
        bo.setEndDate(today.plusDays(60));
        bo.setRemark("T17 训练项");
        return bo;
    }

    private FocusScheduleBo scheduleBo(long childId, Long planItemId, LocalDate date, String start, String end) {
        FocusScheduleBo bo = new FocusScheduleBo();
        bo.setChildId(childId);
        bo.setPlanItemId(planItemId);
        bo.setPlanDate(date);
        bo.setStartTime(start);
        bo.setEndTime(end);
        bo.setImplementerId(TEACHER_A);
        bo.setPlace("感统教室");
        bo.setRemark("T17 排课");
        return bo;
    }

    private FocusScheduleAttendanceBo attendanceBo(String attendance, String sessionId) {
        FocusScheduleAttendanceBo bo = new FocusScheduleAttendanceBo();
        bo.setAttendance(attendance);
        bo.setSessionId(sessionId);
        return bo;
    }

    private FocusTrainingPlanResolveBo resolveBo(String action, Long newGoalId) {
        FocusTrainingPlanResolveBo bo = new FocusTrainingPlanResolveBo();
        bo.setAction(action);
        bo.setNewGoalId(newGoalId);
        return bo;
    }

    // ==================== 关卡库 ====================

    @Test
    @DisplayName("关卡库：新增 / 编码唯一 / 维度校验 / 修改 / 上下架 / 跨租户")
    void levelCrudAndStatus() {
        FocusLevelBo bo = levelBo("LV-T17-NEW", "新增关卡");
        Long id = asAdmin(() -> levelService.addLevel(bo));
        assertNotNull(id);

        List<FocusLevelVo> list = asAdmin(() -> levelService.queryLevelList(null, null, null, null));
        assertTrue(list.size() >= 2);
        FocusLevelVo created = list.stream().filter(v -> id.equals(v.getId())).findFirst().orElseThrow();
        assertEquals("D-T17", created.getDimensions());
        assertEquals("T17 测试维度", created.getDimensionName());
        assertEquals("2", created.getDifficulty());
        assertEquals("v1.2", created.getAssetVersion());

        ServiceException dup = assertThrows(ServiceException.class,
            () -> asAdmin(() -> levelService.addLevel(levelBo("LV-T17-NEW", "重复编码"))));
        assertEquals(400, dup.getCode());
        assertTrue(dup.getMessage().contains("已存在"));

        FocusLevelBo badDim = levelBo("LV-T17-BAD", "非法维度");
        badDim.setDimensions("D-T17,D-NONE");
        ServiceException dimEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> levelService.addLevel(badDim)));
        assertEquals(400, dimEx.getCode());
        assertTrue(dimEx.getMessage().contains("目标维度不存在"));

        FocusLevelBo badGame = levelBo("LV-T17-GAME", "非法形态");
        badGame.setGameType("vr");
        assertThrows(ServiceException.class, () -> asAdmin(() -> levelService.addLevel(badGame)));

        // 修改：名称 / 时长 / 维度去重规范化
        FocusLevelBo edit = levelBo("LV-T17-NEW", "修改关卡");
        edit.setId(id);
        edit.setDimensions("D-T17, D-T17");
        edit.setDurationSec(300);
        edit.setSortOrder(9);
        asAdmin(() -> {
            levelService.editLevel(edit);
            return null;
        });
        FocusLevelVo edited = asAdmin(() -> levelService.queryLevelList("修改关卡", null, null, null)).get(0);
        assertEquals("修改关卡", edited.getLevelName());
        assertEquals("D-T17", edited.getDimensions());
        assertEquals(300, edited.getDurationSec());
        assertEquals(9, edited.getSortOrder());

        // 上下架
        asAdmin(() -> {
            levelService.changeStatus(id, statusBo("0"));
            return null;
        });
        assertEquals(0, asAdmin(() -> levelService.queryLevelList(null, null, "1", null))
            .stream().filter(v -> id.equals(v.getId())).count());
        List<FocusLevelVo> off = asAdmin(() -> levelService.queryLevelList("修改关卡", null, "0", null));
        assertEquals(1, off.size());
        asAdmin(() -> {
            levelService.changeStatus(id, statusBo("1"));
            return null;
        });
        assertEquals(1, asAdmin(() -> levelService.queryLevelList("修改关卡", null, "1", null)).size());
        assertThrows(ServiceException.class, () -> asAdmin(() -> {
            levelService.changeStatus(id, statusBo("2"));
            return null;
        }));

        // 跨租户不可见 / 不可改
        assertTrue(asOtherAdmin(() -> levelService.queryLevelList(null, null, null, null)).isEmpty());
        FocusLevelBo cross = levelBo("LV-T17-NEW", "跨租户修改");
        cross.setId(id);
        ServiceException crossEx = assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> {
                levelService.editLevel(cross);
                return null;
            }));
        assertEquals(404, crossEx.getCode());

        Integer audits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'config' and obj_type = 'level'",
            Integer.class, T);
        assertEquals(4, audits);
    }

    // ==================== 训练计划项 + 事件标记 + 目标变更确认 ====================

    @Test
    @DisplayName("训练计划项：新增校验 / 修改 / 停用 / 事件标记 / keep-replace-void")
    void trainingPlanFlowAndResolve() {
        // 校验：长期目标不可绑定
        FocusTrainingPlanBo longGoal = itemBo(PLAN1, GOAL_LONG);
        ServiceException longEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> trainingPlanService.addTrainingPlan(longGoal)));
        assertEquals(400, longEx.getCode());
        assertTrue(longEx.getMessage().contains("短期目标"));

        // 校验：非目标活动仅管理员，且须活动说明
        FocusTrainingPlanBo activity = itemBo(PLAN1, 0L);
        activity.setActivityDesc("自由游戏与放松");
        ServiceException teacherActivity = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> trainingPlanService.addTrainingPlan(activity)));
        assertEquals(403, teacherActivity.getCode());
        FocusTrainingPlanBo missingDesc = itemBo(PLAN1, 0L);
        ServiceException descEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> trainingPlanService.addTrainingPlan(missingDesc)));
        assertEquals(400, descEx.getCode());
        Long activityId = asAdmin(() -> trainingPlanService.addTrainingPlan(activity));
        assertNotNull(activityId);

        // 校验：下架关卡 / 非法次数 / 非法时长 / 周期越界 / 跨租户计划
        jdbcTemplate.update("update focus_level set status = '0' where id = ?", LEVEL_ID);
        ServiceException offLevel = assertThrows(ServiceException.class,
            () -> asAdmin(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_A))));
        assertEquals(400, offLevel.getCode());
        jdbcTemplate.update("update focus_level set status = '1' where id = ?", LEVEL_ID);

        FocusTrainingPlanBo badTimes = itemBo(PLAN1, GOAL_A);
        badTimes.setWeeklyTimes(15);
        assertThrows(ServiceException.class, () -> asAdmin(() -> trainingPlanService.addTrainingPlan(badTimes)));
        FocusTrainingPlanBo badMinutes = itemBo(PLAN1, GOAL_A);
        badMinutes.setMinutes(31);
        assertThrows(ServiceException.class, () -> asAdmin(() -> trainingPlanService.addTrainingPlan(badMinutes)));
        FocusTrainingPlanBo outOfCycle = itemBo(PLAN1, GOAL_A);
        outOfCycle.setStartDate(today.minusDays(10));
        ServiceException cycleEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> trainingPlanService.addTrainingPlan(outOfCycle)));
        assertEquals(400, cycleEx.getCode());
        assertTrue(cycleEx.getMessage().contains("计划周期"));

        // 正常新增：管理员 / 教师 A（成员）
        Long itemA = asAdmin(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_A)));
        Long itemB = asTeacherA(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_B)));
        Long itemC = asAdmin(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_A)));
        Long itemDone = asAdmin(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_A)));
        Long itemDisabled = asAdmin(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_A)));
        assertNotNull(itemA);
        assertNotNull(itemB);
        assertNotNull(itemC);
        assertNotNull(itemDone);
        assertNotNull(itemDisabled);

        // 教师 B 非该儿童成员：40303
        ServiceException denied = assertThrows(ServiceException.class,
            () -> asTeacherB(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_A))));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), denied.getCode());

        // 列表筛选与字段翻译
        var page = asTeacherA(() -> trainingPlanService.queryPageList(CHILD, PLAN1, "1", null, "0", null, null,
            new PageQuery(20, 1)));
        assertTrue(page.getTotal() >= 5);
        FocusTrainingPlanVo voA = page.getRows().stream().filter(v -> itemA.equals(v.getId())).findFirst().orElseThrow();
        assertEquals("排课测试儿童甲", voA.getChildName());
        assertEquals("IEP-T17-001", voA.getPlanNo());
        assertEquals("T17 测试关卡", voA.getLevelName());
        assertEquals("短期目标 A：独立完成 3 轮舒尔特方格", voA.getGoalDesc());
        assertEquals("教师甲", voA.getImplementerName());
        assertTrue(voA.getPlanItemNo().startsWith("TP-"));

        // 修改：改目标 / 次数 / 时长 / 去掉实施人
        FocusTrainingPlanBo edit = itemBo(PLAN1, GOAL_B);
        edit.setId(itemA);
        edit.setWeeklyTimes(2);
        edit.setMinutes(15);
        edit.setImplementerId(null);
        edit.setPlace("个别训练室");
        asTeacherA(() -> {
            trainingPlanService.editTrainingPlan(edit);
            return null;
        });
        FocusTrainingPlanVo afterEdit = asAdmin(() -> trainingPlanService.queryPageList(null, null, null, null, null,
            null, null, new PageQuery(50, 1))).getRows().stream().filter(v -> itemA.equals(v.getId()))
            .findFirst().orElseThrow();
        assertEquals(GOAL_B, afterEdit.getGoalId());
        assertEquals(2, afterEdit.getWeeklyTimes());
        assertEquals(15, afterEdit.getMinutes());
        assertEquals(TEACHER_A, afterEdit.getImplementerId());
        assertEquals("个别训练室", afterEdit.getPlace());

        // 停用：仅生效可停用，停用后不可修改 / 再次停用
        asAdmin(() -> {
            trainingPlanService.disableTrainingPlan(itemDisabled);
            return null;
        });
        ServiceException editDisabled = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                FocusTrainingPlanBo e = itemBo(PLAN1, GOAL_A);
                e.setId(itemDisabled);
                trainingPlanService.editTrainingPlan(e);
                return null;
            }));
        assertEquals(40904, editDisabled.getCode());

        // 准备：itemDone 标记已完成，itemC 标记进行中
        jdbcTemplate.update("update focus_training_plan set exec_status = '2' where id = ?", itemDone);
        jdbcTemplate.update("update focus_training_plan set exec_status = '1' where id = ?", itemC);

        // 新增修订版 v2 计划与目标（复制 G-01/G-02，新增 G-04）
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
                + "parent_plan_id, is_current, cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, "
                + "create_time) values (?, ?, 'IEP-T17-003', ?, '1', 2, ?, '1', ?, ?, '3', 0, 'T17 修订版', '0', now())",
            PLAN2_NEW, T, CHILD, PLAN1, today.minusDays(5), today.plusDays(90));
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
                + "goal_desc, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, 'G-01', '1', 'D-T17', '长期目标：提升注意力持续性', '1', 0, '0', now())",
            NEW_GOAL_LONG, T, PLAN2_NEW);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
                + "goal_desc, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, 'G-02', '2', 'D-T17', '短期目标 A：独立完成 3 轮舒尔特方格', '2', 1, '0', now())",
            NEW_GOAL_A, T, PLAN2_NEW);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
                + "goal_desc, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, 'G-04', '2', 'D-T17', '短期目标 C：在提示下完成 2 轮视觉搜索', '1', 2, '0', now())",
            NEW_GOAL_C, T, PLAN2_NEW);

        // 发布 PlanEffective 事件：旧计划置 7 已修订；旧计划生效项（关联目标、未完成）标记 change_flag=1
        asAdmin(() -> {
            eventPublisher.publishEvent(new PlanEffectiveEvent(T, PLAN2_NEW, PLAN1, CHILD, "1", 2));
            return null;
        });
        assertEquals("7", jdbcTemplate.queryForObject("select status from focus_iep_plan where id = ?",
            String.class, PLAN1));
        assertEquals("1", changeFlag(itemA));
        assertEquals("1", changeFlag(itemB));
        assertEquals("1", changeFlag(itemC));
        assertEquals("0", changeFlag(itemDone));
        assertEquals("0", changeFlag(activityId));
        assertEquals("0", changeFlag(itemDisabled));

        // 待确认项不可编辑 / 停用
        ServiceException editPending = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                FocusTrainingPlanBo e = itemBo(PLAN1, GOAL_A);
                e.setId(itemA);
                trainingPlanService.editTrainingPlan(e);
                return null;
            }));
        assertEquals(40904, editPending.getCode());
        ServiceException disablePending = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                trainingPlanService.disableTrainingPlan(itemA);
                return null;
            }));
        assertEquals(40904, disablePending.getCode());

        // keep：旧目标 G-03 在新版本无对应目标 → 400，须指定新目标
        ServiceException keepUnmatched = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                trainingPlanService.resolveChange(itemA, resolveBo("keep", null));
                return null;
            }));
        assertEquals(400, keepUnmatched.getCode());
        assertEquals("1", changeFlag(itemA));

        // keep：itemC（G-02）自动匹配新版本同 goalNo 的短期目标并改绑
        asTeacherA(() -> {
            trainingPlanService.resolveChange(itemC, resolveBo("keep", null));
            return null;
        });
        FocusTrainingPlanVo kept = itemVo(itemC);
        assertEquals(PLAN2_NEW, kept.getPlanId());
        assertEquals(2, kept.getPlanVersion());
        assertEquals(NEW_GOAL_A, kept.getGoalId());
        assertEquals("0", kept.getChangeFlag());
        assertEquals(3, kept.getWeeklyTimes());
        assertEquals(20, kept.getMinutes());
        assertEquals("资源教室", kept.getPlace());

        // replace：未指定新目标 → 400；新目标不存在 / 长期目标 → 400；合法 → 改绑目标 C 并调整安排
        ServiceException replaceNoGoal = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                trainingPlanService.resolveChange(itemB, resolveBo("replace", null));
                return null;
            }));
        assertEquals(400, replaceNoGoal.getCode());
        ServiceException replaceLong = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                trainingPlanService.resolveChange(itemB, resolveBo("replace", NEW_GOAL_LONG));
                return null;
            }));
        assertEquals(400, replaceLong.getCode());
        FocusTrainingPlanResolveBo replace = resolveBo("replace", NEW_GOAL_C);
        replace.setLevelId(LEVEL_ID);
        replace.setWeeklyTimes(4);
        replace.setMinutes(25);
        replace.setPlace("感统训练室");
        asAdmin(() -> {
            trainingPlanService.resolveChange(itemB, replace);
            return null;
        });
        FocusTrainingPlanVo replaced = itemVo(itemB);
        assertEquals(NEW_GOAL_C, replaced.getGoalId());
        assertEquals(4, replaced.getWeeklyTimes());
        assertEquals(25, replaced.getMinutes());
        assertEquals("感统训练室", replaced.getPlace());
        assertEquals(2, replaced.getPlanVersion());

        // 非法 action → 400（保持待确认状态，随后作废）
        ServiceException badAction = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                trainingPlanService.resolveChange(itemA, resolveBo("unknown", null));
                return null;
            }));
        assertEquals(400, badAction.getCode());

        // void：作废
        asAdmin(() -> {
            trainingPlanService.resolveChange(itemA, resolveBo("void", null));
            return null;
        });
        FocusTrainingPlanVo voided = itemVo(itemA);
        assertEquals("3", voided.getStatus());
        assertEquals("0", voided.getChangeFlag());
        ServiceException again = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                trainingPlanService.resolveChange(itemA, resolveBo("void", null));
                return null;
            }));
        assertEquals(40904, again.getCode());
        ServiceException cross = assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_A))));
        assertEquals(404, cross.getCode());

        Integer audits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'training' "
                + "and obj_type = 'training_plan'", Integer.class, T);
        assertEquals(11, audits);
    }

    private String changeFlag(long itemId) {
        return jdbcTemplate.queryForObject("select change_flag from focus_training_plan where id = ?",
            String.class, itemId);
    }

    private FocusTrainingPlanVo itemVo(long itemId) {
        return asAdmin(() -> trainingPlanService.queryPageList(null, null, null, null, null, null, null,
                new PageQuery(100, 1))).getRows().stream().filter(v -> itemId == v.getId()).findFirst().orElseThrow();
    }

    // ==================== 排课与考勤 ====================

    @Test
    @DisplayName("排课考勤：关联计划项 / 去重 / 周视图筛选 / 考勤与场次 / 数据范围 / 跨租户")
    void scheduleFlowAndAttendance() {
        Long itemId = asAdmin(() -> trainingPlanService.addTrainingPlan(itemBo(PLAN1, GOAL_A)));
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate wednesday = monday.plusDays(2);

        // 关联计划项新增：自动带出儿童 / 实施人 / 场所，时间规范化
        FocusScheduleBo add = new FocusScheduleBo();
        add.setPlanItemId(itemId);
        add.setPlanDate(wednesday);
        add.setStartTime("9:05");
        add.setEndTime("9:45");
        add.setRemark("T17 排课");
        Long scheduleId = asAdmin(() -> scheduleService.addSchedule(add));
        assertNotNull(scheduleId);
        FocusScheduleWeekVo week = asAdmin(() -> scheduleService.queryWeek(monday.plusDays(1).toString(), null, null));
        assertEquals(monday, week.getWeekStart());
        assertEquals(monday.plusDays(6), week.getWeekEnd());
        assertEquals(1, week.getTotal());
        assertEquals(0, week.getCheckedCount());
        var row = week.getItems().get(0);
        assertEquals("09:05", row.getStartTime());
        assertEquals("09:45", row.getEndTime());
        assertEquals(CHILD, row.getChildId());
        assertEquals("排课测试儿童甲", row.getChildName());
        assertEquals("T17 测试关卡", row.getLevelName());
        assertEquals("短期目标 A：独立完成 3 轮舒尔特方格", row.getGoalDesc());
        assertEquals("教师甲", row.getImplementerName());
        assertEquals("资源教室", row.getPlace());
        assertEquals(DEPT1, row.getDeptId());
        assertEquals("0", row.getAttendance());

        // 重复排课 / 时间非法 / 不在计划项周期 / 儿童不一致 / 非成员教师 40303
        ServiceException dup = assertThrows(ServiceException.class,
            () -> asAdmin(() -> scheduleService.addSchedule(add)));
        assertEquals(400, dup.getCode());
        assertTrue(dup.getMessage().contains("已有排课"));
        FocusScheduleBo badTime = scheduleBo(CHILD, itemId, wednesday, "10:00", "09:00");
        assertThrows(ServiceException.class, () -> asAdmin(() -> scheduleService.addSchedule(badTime)));
        FocusScheduleBo badFmt = scheduleBo(CHILD, itemId, wednesday, "25:00", "26:00");
        assertThrows(ServiceException.class, () -> asAdmin(() -> scheduleService.addSchedule(badFmt)));
        FocusScheduleBo outRange = scheduleBo(CHILD, itemId, today.plusDays(70), "10:00", "10:30");
        ServiceException rangeEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> scheduleService.addSchedule(outRange)));
        assertEquals(400, rangeEx.getCode());
        FocusScheduleBo mismatch = scheduleBo(CHILD2, itemId, wednesday, "10:00", "10:30");
        ServiceException mismatchEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> scheduleService.addSchedule(mismatch)));
        assertEquals(400, mismatchEx.getCode());
        FocusScheduleBo teacherBAdd = scheduleBo(CHILD, null, wednesday, "10:00", "10:30");
        ServiceException denied = assertThrows(ServiceException.class,
            () -> asTeacherB(() -> scheduleService.addSchedule(teacherBAdd)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), denied.getCode());

        // 儿童 2（无关联计划项）+ 部门筛选 / 实施人筛选
        FocusScheduleBo child2Bo = scheduleBo(CHILD2, null, monday, "14:00", "14:30");
        child2Bo.setImplementerId(TEACHER_B);
        Long schedule2 = asAdmin(() -> scheduleService.addSchedule(child2Bo));
        assertNotNull(schedule2);
        FocusScheduleWeekVo deptWeek = asAdmin(() -> scheduleService.queryWeek(monday.toString(), DEPT1, null));
        assertEquals(1, deptWeek.getTotal());
        assertEquals(CHILD, deptWeek.getItems().get(0).getChildId());
        FocusScheduleWeekVo userWeek = asAdmin(() -> scheduleService.queryWeek(monday.toString(), null, TEACHER_B));
        assertEquals(1, userWeek.getTotal());
        assertEquals(CHILD2, userWeek.getItems().get(0).getChildId());
        // 教师 A 仅能看到自己负责的儿童
        FocusScheduleWeekVo teacherWeek = asTeacherA(() -> scheduleService.queryWeek(monday.toString(), null, null));
        assertEquals(1, teacherWeek.getTotal());
        assertEquals(CHILD, teacherWeek.getItems().get(0).getChildId());

        // 修改排课：改到周四 10:00–10:40；教师 A 可改
        FocusScheduleBo edit = scheduleBo(CHILD, itemId, monday.plusDays(3), "10:00", "10:40");
        edit.setId(scheduleId);
        edit.setPlace("个别训练室");
        asTeacherA(() -> {
            scheduleService.editSchedule(edit);
            return null;
        });
        FocusScheduleWeekVo editedWeek = asAdmin(() -> scheduleService.queryWeek(monday.toString(), DEPT1, null));
        var editedRow = editedWeek.getItems().stream().filter(v -> scheduleId.equals(v.getId())).findFirst().orElseThrow();
        assertEquals(monday.plusDays(3), editedRow.getPlanDate());
        assertEquals("10:00", editedRow.getStartTime());
        assertEquals("10:40", editedRow.getEndTime());
        assertEquals("个别训练室", editedRow.getPlace());

        // 考勤：非法状态 / 不存在场次 / 合法更新 + 关联场次
        FocusScheduleAttendanceBo badAttendance = attendanceBo("5", null);
        assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                scheduleService.recordAttendance(scheduleId, badAttendance);
                return null;
            }));

        // 先到场（不关联场次）→ 迟到并关联有效场次
        asTeacherA(() -> {
            scheduleService.recordAttendance(scheduleId, attendanceBo("1", null));
            return null;
        });
        FocusScheduleWeekVo presentWeek = asAdmin(() -> scheduleService.queryWeek(monday.toString(), DEPT1, null));
        assertEquals(1, presentWeek.getCheckedCount());
        assertEquals(1, presentWeek.getPresentCount());
        assertNotNull(presentWeek.getItems().get(0).getCheckTime());

        jdbcTemplate.update("insert into focus_training_session (id, tenant_id, session_id, child_id, start_time, status) "
            + "values (9900889001, ?, 'S-T17-1', ?, now(), '1')", T, CHILD);
        FocusScheduleAttendanceBo badSession = attendanceBo("2", "S-NOT-EXIST");
        ServiceException sessionEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                scheduleService.recordAttendance(scheduleId, badSession);
                return null;
            }));
        assertEquals(400, sessionEx.getCode());
        asAdmin(() -> {
            scheduleService.recordAttendance(scheduleId, attendanceBo("2", "S-T17-1"));
            return null;
        });
        FocusScheduleWeekVo lateWeek = asAdmin(() -> scheduleService.queryWeek(monday.toString(), DEPT1, null));
        assertEquals(1, lateWeek.getTotal());
        assertEquals(1, lateWeek.getCheckedCount());
        assertEquals(1, lateWeek.getPresentCount());
        var lateRow = lateWeek.getItems().get(0);
        assertEquals("2", lateRow.getAttendance());
        assertEquals("S-T17-1", lateRow.getSessionId());

        // 已关联训练场次的排课不可更换儿童 / 计划项
        FocusScheduleBo linkedEdit = scheduleBo(CHILD2, null, monday.plusDays(3), "10:00", "10:40");
        linkedEdit.setId(scheduleId);
        ServiceException linkedEx = assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                scheduleService.editSchedule(linkedEdit);
                return null;
            }));
        assertEquals(400, linkedEx.getCode());
        assertTrue(linkedEx.getMessage().contains("已关联训练场次"));

        // 跨租户隔离
        assertTrue(asOtherAdmin(() -> scheduleService.queryWeek(monday.toString(), null, null)).getItems().isEmpty());
        assertEquals(0, asOtherAdmin(() -> scheduleService.queryWeek(monday.toString(), null, null)).getTotal());
        ServiceException crossAdd = assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> scheduleService.addSchedule(scheduleBo(CHILD, null, monday, "11:00", "11:30"))));
        assertEquals(404, crossAdd.getCode());
        ServiceException crossAtt = assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> {
                scheduleService.recordAttendance(scheduleId, attendanceBo("1", null));
                return null;
            }));
        assertEquals(404, crossAtt.getCode());

        Integer audits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'training' "
                + "and obj_type = 'schedule'", Integer.class, T);
        assertEquals(5, audits);
    }
}
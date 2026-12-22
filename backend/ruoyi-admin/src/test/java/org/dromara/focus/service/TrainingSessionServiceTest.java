package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusChildOfflineSessionBo;
import org.dromara.focus.domain.bo.FocusChildSessionSyncBo;
import org.dromara.focus.domain.bo.FocusSessionAbortBo;
import org.dromara.focus.domain.bo.FocusSessionCorrectBo;
import org.dromara.focus.domain.bo.FocusSessionFinishBo;
import org.dromara.focus.domain.bo.FocusSessionStartBo;
import org.dromara.focus.domain.vo.FocusChildTaskVo;
import org.dromara.focus.domain.vo.FocusChildTasksVo;
import org.dromara.focus.domain.vo.FocusChildTrainDetailVo;
import org.dromara.focus.domain.vo.FocusSessionCorrectionVo;
import org.dromara.focus.domain.vo.FocusSessionSummaryVo;
import org.dromara.focus.domain.vo.FocusSessionSyncResultVo;
import org.dromara.focus.domain.vo.FocusSessionVo;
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

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * 训练场次服务验证（T18 / TrainingSession / AC-14 / AC-20 / R13 / R14 / R18）。
 *
 * <p>独立测试租户 990090（对照 990091）；覆盖开始幂等、完成 / 中止状态机、时长上限截断、
 * 离线补传幂等与最早记录保留、更正申请留痕不覆盖原值、首次完成触发计划 3→4、
 * 儿童端任务合并与严格负责关系、数据范围 / 跨租户隔离、汇总维度占比与出勤率、审计。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("TrainingSessionService 训练场次 / 离线幂等 / 更正 / 计划联动")
class TrainingSessionServiceTest {

    private static final String T = "990090";
    private static final String OTHER = "990091";
    private static final long ADMIN = 9900900001L;
    private static final long TEACHER_A = 9900900002L;
    private static final long TEACHER_B = 9900900003L;
    private static final long OTHER_ADMIN = 9900910001L;
    private static final long DEPT = 9900903001L;
    private static final long CHILD_A = 9900901001L;
    private static final long CHILD_B = 9900901002L;
    private static final long CHILD_C = 9900901003L;
    private static final long CHILD_D = 9900901004L;
    private static final long CHILD_E = 9900901005L;
    private static final long CHILD_F = 9900911001L;
    private static final long PLAN_A = 9900904001L;
    private static final long PLAN_B = 9900904002L;
    private static final long PLAN_C = 9900904003L;
    private static final long PLAN_D = 9900904004L;
    private static final long PLAN_E = 9900904005L;
    private static final long PLAN_F = 9900914001L;
    private static final long GOAL_LONG_A = 9900905001L;
    private static final long GOAL_A = 9900905002L;
    private static final long GOAL_B = 9900905003L;
    private static final long LEVEL_A = 9900906001L;
    private static final long LEVEL_OFF = 9900906002L;
    private static final long LEVEL_B = 9900906003L;
    private static final long ITEM_A1 = 9900907001L;
    private static final long ITEM_A2_CHANGE = 9900907002L;
    private static final long ITEM_A3_DISABLED = 9900907003L;
    private static final long ITEM_A4_NONGOAL = 9900907004L;
    private static final long ITEM_OFF = 9900907005L;
    private static final long ITEM_B1 = 9900907006L;
    private static final long ITEM_C1 = 9900907007L;
    private static final long ITEM_D1 = 9900907008L;
    private static final long ITEM_E1 = 9900907009L;
    private static final long ITEM_F1 = 9900917001L;

    @Autowired
    private IFocusTrainingSessionService sessionService;

    @Autowired
    private IFocusChildApiService childApiService;

    @Autowired
    private ISysConfigService sysConfigService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_schedule where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_session where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_goal where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child_member where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_level where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_dimension where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_config where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_user where tenant_id in (?, ?)", T, OTHER);
        TenantHelper.dynamic(T, () -> {
            sysConfigService.resetConfigCache();
            return null;
        });
        TenantHelper.dynamic(OTHER, () -> {
            sysConfigService.resetConfigCache();
            return null;
        });
    }

    @BeforeEach
    void setUp() {
        cleanup();
        seedBase();
    }

    private void seedBase() {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't18_admin', '机构管理员', '0', '0', now())", ADMIN, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't18_teacher_a', '教师甲', '0', '0', now())", TEACHER_A, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't18_teacher_b', '教师乙', '0', '0', now())", TEACHER_B, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't18_other_admin', '对照机构管理员', '0', '0', now())", OTHER_ADMIN, OTHER);
        jdbcTemplate.update("insert into sys_config (config_id, tenant_id, config_name, config_key, config_value, "
            + "config_type, create_time) values (9900920001, ?, '单次训练上限分钟', 'focus.training.max.minutes', '15', 'N', now())", T);
        jdbcTemplate.update("insert into sys_config (config_id, tenant_id, config_name, config_key, config_value, "
            + "config_type, create_time) values (9900920002, ?, '单次训练硬上限分钟', 'focus.training.max.limit', '30', 'N', now())", T);

        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, status, "
            + "del_flag, create_time) values (9900908001, ?, 'D-T18-A', '注意力', 1, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, status, "
            + "del_flag, create_time) values (9900908002, ?, 'D-T18-B', '视觉追踪', 2, '0', '0', now())", T);

        insertChild(CHILD_A, "C-T18-A", "场次测试儿童甲", "1", "1");
        insertChild(CHILD_B, "C-T18-B", "场次测试儿童乙", "1", "1");
        insertChild(CHILD_C, "C-T18-C", "同意过期儿童", "1", "2");
        insertChild(CHILD_D, "C-T18-D", "已结案儿童", "2", "1");
        insertChild(CHILD_E, "C-T18-E", "范围位不足儿童", "1", "1");
        insertOtherChild();

        insertMember(9900909001L, T, CHILD_A, TEACHER_A);
        insertMember(9900909002L, T, CHILD_B, TEACHER_B);
        insertMember(9900909003L, T, CHILD_C, TEACHER_A);
        insertMember(9900909004L, T, CHILD_D, TEACHER_A);
        insertMember(9900909005L, T, CHILD_E, TEACHER_A);

        LocalDate today = LocalDate.now();
        insertConsent(9900910001L, T, "CT-T18-A", CHILD_A, 1, "1", today.plusDays(30));
        insertConsent(9900910002L, T, "CT-T18-B", CHILD_B, 1, "1", today.plusDays(30));
        insertConsent(9900910003L, T, "CT-T18-C", CHILD_C, 1, "1", today.minusDays(1));
        insertConsent(9900910004L, T, "CT-T18-D", CHILD_D, 1, "1", today.plusDays(30));
        insertConsent(9900910005L, T, "CT-T18-E", CHILD_E, 2, "1", today.plusDays(30));

        insertLevel(LEVEL_A, T, "LV-T18-1", "视觉追踪 L1", "D-T18-A", "1", 300);
        insertLevel(LEVEL_OFF, T, "LV-T18-OFF", "已下架关卡", "D-T18-A", "0", 300);
        insertLevel(LEVEL_B, T, "LV-T18-2", "注意力持续 L2", "D-T18-B", "1", 300);

        insertPlan(PLAN_A, T, "IEP-T18-001", CHILD_A, "3");
        insertPlan(PLAN_B, T, "IEP-T18-002", CHILD_B, "4");
        insertPlan(PLAN_C, T, "IEP-T18-003", CHILD_C, "3");
        insertPlan(PLAN_D, T, "IEP-T18-004", CHILD_D, "3");
        insertPlan(PLAN_E, T, "IEP-T18-005", CHILD_E, "3");
        insertPlan(PLAN_F, OTHER, "IEP-T18-F01", CHILD_F, "3");

        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, del_flag, create_time) values (?, ?, ?, 'G-01', '1', 'D-T18-A', "
            + "'长期目标：提升注意力持续性', '1', 0, '0', now())", GOAL_LONG_A, T, PLAN_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, del_flag, create_time) values (?, ?, ?, 'G-02', '2', 'D-T18-A', "
            + "'短期目标：独立完成 3 轮视觉追踪', '2', 1, '0', now())", GOAL_A, T, PLAN_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, del_flag, create_time) values (?, ?, ?, 'G-B1', '2', 'D-T18-B', "
            + "'儿童乙短期目标', '2', 1, '0', now())", GOAL_B, T, PLAN_B);

        insertItem(ITEM_A1, T, "TP-T18-001", PLAN_A, GOAL_A, null, CHILD_A, LEVEL_A, 15, "1", "0", "0");
        insertItem(ITEM_A2_CHANGE, T, "TP-T18-002", PLAN_A, GOAL_A, null, CHILD_A, LEVEL_A, 15, "1", "0", "1");
        insertItem(ITEM_A3_DISABLED, T, "TP-T18-003", PLAN_A, GOAL_A, null, CHILD_A, LEVEL_A, 15, "2", "0", "0");
        insertItem(ITEM_A4_NONGOAL, T, "TP-T18-004", PLAN_A, 0L, "非目标活动：视觉追踪放松", CHILD_A, LEVEL_B,
            10, "1", "0", "0");
        insertItem(ITEM_OFF, T, "TP-T18-005", PLAN_A, GOAL_A, null, CHILD_A, LEVEL_OFF, 15, "1", "0", "0");
        insertItem(ITEM_B1, T, "TP-T18-006", PLAN_B, 0L, "儿童乙非目标活动", CHILD_B, LEVEL_A, 15, "1", "0", "0");
        insertItem(ITEM_C1, T, "TP-T18-007", PLAN_C, 0L, "同意过期儿童训练", CHILD_C, LEVEL_A, 15, "1", "0", "0");
        insertItem(ITEM_D1, T, "TP-T18-008", PLAN_D, 0L, "已结案儿童训练", CHILD_D, LEVEL_A, 15, "1", "0", "0");
        insertItem(ITEM_E1, T, "TP-T18-009", PLAN_E, 0L, "范围位不足儿童训练", CHILD_E, LEVEL_A, 15, "1", "0", "0");
        insertItem(ITEM_F1, OTHER, "TP-T18-F01", PLAN_F, 0L, "对照机构训练", CHILD_F, LEVEL_A, 15, "1", "0", "0");

        // 汇总出勤率测试排课：儿童甲 3 条已点名（到场 1 / 迟到 2 / 请假 3）
        insertSchedule(9900911001L, T, CHILD_A, ITEM_A1, today.minusDays(2), "1");
        insertSchedule(9900911002L, T, CHILD_A, ITEM_A1, today.minusDays(1), "2");
        insertSchedule(9900911003L, T, CHILD_A, ITEM_A1, today, "3");
        insertSchedule(9900911004L, T, CHILD_A, ITEM_A1, today, "0");
    }

    private void insertChild(long id, String no, String name, String status, String consentStatus) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', '2018-01-01', ?, ?, ?, '0', '1', '0', now())",
            id, T, no, name, DEPT, status, consentStatus);
    }

    private void insertOtherChild() {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T18-F', '对照机构儿童', '1', '2018-01-01', 9900913001, '1', '1', '0', '1', '0', now())",
            CHILD_F, OTHER);
    }

    private void insertMember(long id, String tenant, long childId, long userId) {
        jdbcTemplate.update("insert into focus_child_member (id, tenant_id, child_id, user_id, member_role, is_primary, "
            + "del_flag, create_time) values (?, ?, ?, ?, '1', '1', '0', now())", id, tenant, childId, userId);
    }

    private void insertConsent(long id, String tenant, String no, long childId, int scope, String status,
                               LocalDate expire) {
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, "
                + "signer_name, sign_time, expire_date, status, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', ?, '测试监护人', now(), ?, ?, '0', now())",
            id, tenant, no, childId, scope, java.sql.Date.valueOf(expire), status);
    }

    private void insertLevel(long id, String tenant, String code, String name, String dimensions, String status,
                             int durationSec) {
        jdbcTemplate.update("insert into focus_level (id, tenant_id, level_code, level_name, dimensions, difficulty, "
                + "play_desc, duration_sec, age_range, asset_version, game_type, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, '2', '按提示点击目标图形并保持专注', ?, '4-9', 'v1', '2d_touch', ?, 1, '0', now())",
            id, tenant, code, name, dimensions, durationSec, status);
    }

    private void insertPlan(long id, String tenant, String no, long childId, String status) {
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
                + "is_current, cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', 1, '1', ?, ?, ?, 0, 'T18 测试计划', '0', now())",
            id, tenant, no, childId, LocalDate.now().minusDays(5), LocalDate.now().plusDays(90), status);
    }

    private void insertItem(long id, String tenant, String no, long planId, long goalId, String activityDesc,
                            long childId, long levelId, int minutes, String status, String execStatus,
                            String changeFlag) {
        jdbcTemplate.update("insert into focus_training_plan (id, tenant_id, plan_item_no, plan_id, plan_version, "
                + "goal_id, activity_desc, child_id, level_id, weekly_times, minutes, implementer_id, place, start_date, "
                + "end_date, status, exec_status, change_flag, remark, del_flag, create_time) "
                + "values (?, ?, ?, ?, 1, ?, ?, ?, ?, 3, ?, ?, '训练室', ?, ?, ?, ?, ?, null, '0', now())",
            id, tenant, no, planId, goalId, activityDesc, childId, levelId, minutes,
            childId == CHILD_A ? TEACHER_A : TEACHER_B,
            LocalDate.now().minusDays(1), LocalDate.now().plusDays(60), status, execStatus, changeFlag);
    }

    private void insertSchedule(long id, String tenant, long childId, long planItemId, LocalDate date, String att) {
        jdbcTemplate.update("insert into focus_schedule (id, tenant_id, child_id, plan_item_id, plan_date, start_time, "
                + "end_time, implementer_id, attendance, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, '09:00', '10:00', ?, ?, '0', now())",
            id, tenant, childId, planItemId, java.sql.Date.valueOf(date), TEACHER_A, att);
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

    private FocusSessionStartBo startBo(String sessionId, long planItemId, Long childId, String source) {
        FocusSessionStartBo bo = new FocusSessionStartBo();
        bo.setSessionId(sessionId);
        bo.setPlanItemId(planItemId);
        bo.setChildId(childId);
        bo.setSource(source);
        bo.setDeviceId("PAD-03");
        return bo;
    }

    private FocusSessionFinishBo finishBo(Date start, long offsetSec, Map<String, Object> metrics) {
        FocusSessionFinishBo bo = new FocusSessionFinishBo();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        bo.setEndTime(fmt.format(new Date(start.getTime() + offsetSec * 1000L)));
        bo.setMetrics(metrics);
        return bo;
    }

    private Map<String, Object> metrics(double completion, double accuracy, int rounds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("completion", completion);
        m.put("accuracy", accuracy);
        m.put("rounds", rounds);
        m.put("avgReactionMs", 1850);
        m.put("prompts", 2);
        return m;
    }

    private FocusChildOfflineSessionBo offlineBo(String sessionId, long childId, long planItemId, String start,
                                                 String end, String status) {
        FocusChildOfflineSessionBo bo = new FocusChildOfflineSessionBo();
        bo.setSessionId(sessionId);
        bo.setChildId(childId);
        bo.setPlanItemId(planItemId);
        bo.setGoalId(GOAL_A);
        bo.setLevelId(LEVEL_A);
        bo.setStartTime(start);
        bo.setEndTime(end);
        bo.setStatus(status);
        bo.setSource("1");
        bo.setDeviceId("PAD-03");
        bo.setOfflineFlag("1");
        bo.setMetrics(metrics(0.9, 0.83, 12));
        return bo;
    }

    private String planStatus(long planId) {
        return jdbcTemplate.queryForObject("select status from focus_iep_plan where tenant_id = ? and id = ?",
            String.class, T, planId);
    }

    private int count(String sql, Object... args) {
        Integer n = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    @Test
    @DisplayName("开始幂等 + 完成：状态 0→1、时长指标、计划 3→4、训练项执行中、审计与重复完成拦截")
    void startFinishLifecycleAndPlanExecuting() {
        FocusSessionVo started = asTeacherA(() -> sessionService.startSession(
            startBo("T18-S-001", ITEM_A1, CHILD_A, null)));
        assertNotNull(started.getId());
        assertEquals("T18-S-001", started.getSessionId());
        assertEquals("0", started.getStatus());
        assertEquals("2", started.getSource(), "管理端开始缺省为治疗师旁记");
        assertEquals(CHILD_A, started.getChildId());
        assertEquals("场次测试儿童甲", started.getChildName());
        assertEquals(PLAN_A, started.getPlanId());
        assertEquals(GOAL_A, started.getGoalId());
        assertEquals("短期目标：独立完成 3 轮视觉追踪", started.getGoalDesc());
        assertEquals("视觉追踪 L1", started.getLevelName());
        assertEquals("0", started.getOfflineFlag());
        assertEquals("教师甲", started.getOperatorName());
        assertEquals(TEACHER_A, started.getOperatorId());
        assertEquals("1", jdbcTemplate.queryForObject(
            "select exec_status from focus_training_plan where tenant_id = ? and id = ?", String.class, T, ITEM_A1));
        FocusSessionVo again = asTeacherA(() -> sessionService.startSession(
            startBo("T18-S-001", ITEM_A1, CHILD_A, null)));
        assertEquals(started.getId(), again.getId(), "同 sessionId 开始应幂等返回已有场次");
        assertEquals(1, count("select count(*) from focus_training_session where tenant_id = ? and session_id = ?",
            T, "T18-S-001"));

        FocusSessionVo finished = asTeacherA(() -> sessionService.finishSession(started.getId(),
            finishBo(started.getStartTime(), 750, metrics(0.9, 0.83, 12))));
        assertEquals("1", finished.getStatus());
        assertEquals(750, finished.getDurationSec());
        assertEquals("0", finished.getDurationExceeded());
        assertEquals(0.9, ((Number) finished.getMetrics().get("completion")).doubleValue(), 0.0001);
        assertEquals(12, ((Number) finished.getMetrics().get("rounds")).intValue());
        assertEquals("4", planStatus(PLAN_A), "首个场次完成应触发计划 已生效→执行中");
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and action = 'finish' "
            + "and obj_type = 'session' and obj_id = ?", T, String.valueOf(started.getId())));
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and module = 'plan' "
            + "and action = 'edit' and obj_id = ? and after_json like '%mark_executing%'", T, String.valueOf(PLAN_A)));

        ServiceException repeat = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.finishSession(started.getId(),
                finishBo(started.getStartTime(), 760, metrics(0.9, 0.83, 12)))));
        assertEquals(40904, repeat.getCode());
    }

    @Test
    @DisplayName("时长守护与中止：默认 15 分钟截断置 duration_exceeded=1；中止记录原因与已发生时长且不计入完成")
    void durationCapAndAbort() {
        FocusSessionVo longSession = asTeacherA(() -> sessionService.startSession(
            startBo("T18-S-002", ITEM_A1, CHILD_A, null)));
        FocusSessionVo capped = asTeacherA(() -> sessionService.finishSession(longSession.getId(),
            finishBo(longSession.getStartTime(), 20 * 60, metrics(0.95, 0.8, 10))));
        assertEquals(900, capped.getDurationSec(), "超出默认 15 分钟按上限记录");
        assertEquals("1", capped.getDurationExceeded());

        FocusSessionVo abortSession = asTeacherA(() -> sessionService.startSession(
            startBo("T18-S-003", ITEM_A1, CHILD_A, null)));
        FocusSessionAbortBo abort = new FocusSessionAbortBo();
        abort.setReason("儿童注意力分散，教师一键中止");
        abort.setEndTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
            .format(new Date(abortSession.getStartTime().getTime() + 180_000L)));
        FocusSessionVo aborted = asTeacherA(() -> sessionService.abortSession(abortSession.getId(), abort));
        assertEquals("2", aborted.getStatus());
        assertEquals("儿童注意力分散，教师一键中止", aborted.getAbortReason());
        assertEquals(180, aborted.getDurationSec());
        assertEquals("0", aborted.getDurationExceeded());
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and action = 'abort' "
            + "and obj_id = ?", T, String.valueOf(abortSession.getId())));

        ServiceException repeatAbort = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.abortSession(abortSession.getId(), abort)));
        assertEquals(40904, repeatAbort.getCode());
        ServiceException repeatFinish = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.finishSession(abortSession.getId(),
                finishBo(abortSession.getStartTime(), 200, metrics(0.5, 0.5, 5)))));
        assertEquals(40904, repeatFinish.getCode());

        // 结束时间早于开始时间
        FocusSessionVo s3 = asTeacherA(() -> sessionService.startSession(
            startBo("T18-S-003B", ITEM_A1, CHILD_A, null)));
        FocusSessionAbortBo blank = new FocusSessionAbortBo();
        blank.setReason("  ");
        ServiceException blankReason = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.abortSession(s3.getId(), blank)));
        assertEquals(400, blankReason.getCode());

        FocusChildSessionSyncBo sync = new FocusChildSessionSyncBo();
        sync.setSessions(List.of());
        ServiceException empty = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.syncOfflineSessions(sync)));
        assertEquals(400, empty.getCode());
    }

    @Test
    @DisplayName("时长参数可配：focus.training.max.minutes=5 时 12 分钟场次按 300 秒记录并标记超限")
    void configurableDurationLimit() {
        jdbcTemplate.update("update sys_config set config_value = '5' where tenant_id = ? "
            + "and config_key = 'focus.training.max.minutes'", T);
        TenantHelper.dynamic(T, () -> {
            sysConfigService.resetConfigCache();
            return null;
        });

        FocusSessionVo started = asTeacherA(() -> sessionService.startSession(
            startBo("T18-S-004", ITEM_A1, CHILD_A, null)));
        FocusSessionVo finished = asTeacherA(() -> sessionService.finishSession(started.getId(),
            finishBo(started.getStartTime(), 12 * 60, metrics(0.8, 0.75, 8))));
        assertEquals(300, finished.getDurationSec());
        assertEquals("1", finished.getDurationExceeded());
        assertTrue(asTeacherA(() -> sessionService.childTrainDetail(ITEM_A1)).getMaxMinutes() == 5);
    }

    @Test
    @DisplayName("离线补传：created/duplicated 幂等、保留最早时间戳与原指标、离线完成触发计划联动、拒绝模拟数据")
    void offlineSyncIdempotentAndPreservesEarliest() {
        FocusChildSessionSyncBo bo = new FocusChildSessionSyncBo();
        FocusChildOfflineSessionBo s1 = offlineBo("T18-OFF-1", CHILD_A, ITEM_A1,
            "2026-12-20 09:00:00", "2026-12-20 09:12:30", "1");
        FocusChildOfflineSessionBo s2 = offlineBo("T18-OFF-2", CHILD_A, ITEM_A1,
            "2026-12-20 09:20:00", "2026-12-20 09:25:00", "2");
        s2.setAbortReason("离线训练中途儿童不适");
        FocusChildOfflineSessionBo s3 = offlineBo("T18-OFF-3", CHILD_A, ITEM_A4_NONGOAL,
            "2026-12-20 10:00:00", "2026-12-20 10:20:00", "1");
        s3.setGoalId(0L);
        s3.setLevelId(LEVEL_B);
        bo.setSessions(List.of(s1, s2, s3));

        List<FocusSessionSyncResultVo> first = asTeacherA(() -> childApiService.syncSessions(bo));
        assertEquals(3, first.size());
        assertEquals("created", first.get(0).getResult());
        assertEquals("created", first.get(1).getResult());
        assertEquals("created", first.get(2).getResult());
        assertEquals("1", jdbcTemplate.queryForObject("select offline_flag from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-1'", String.class, T));
        assertEquals("4", planStatus(PLAN_A), "离线完成场次也应触发计划 3→4");
        assertEquals(750, jdbcTemplate.queryForObject("select duration_sec from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-1'", Integer.class, T));
        assertEquals(300, jdbcTemplate.queryForObject("select duration_sec from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-2'", Integer.class, T));
        assertEquals(900, jdbcTemplate.queryForObject("select duration_sec from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-3'", Integer.class, T));
        assertEquals("1", jdbcTemplate.queryForObject("select duration_exceeded from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-3'", String.class, T));
        assertEquals("离线训练中途儿童不适", jdbcTemplate.queryForObject("select abort_reason from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-2'", String.class, T));
        assertNull(jdbcTemplate.queryForObject("select goal_id from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-3'", Long.class, T));

        // 重复补传：篡改 payload 时间和指标，必须保留最早记录和原指标
        FocusChildOfflineSessionBo dup1 = offlineBo("T18-OFF-1", CHILD_A, ITEM_A1,
            "2026-12-20 10:00:00", "2026-12-20 10:30:00", "1");
        dup1.setMetrics(metrics(0.1, 0.1, 1));
        FocusChildOfflineSessionBo dup2 = offlineBo("T18-OFF-2", CHILD_A, ITEM_A1,
            "2026-12-20 11:00:00", "2026-12-20 11:10:00", "1");
        FocusChildSessionSyncBo again = new FocusChildSessionSyncBo();
        again.setSessions(List.of(dup1, dup2));
        List<FocusSessionSyncResultVo> second = asTeacherA(() -> childApiService.syncSessions(again));
        assertEquals(List.of("duplicated", "duplicated"), second.stream().map(FocusSessionSyncResultVo::getResult).toList());
        assertEquals(3, count("select count(*) from focus_training_session where tenant_id = ?", T));
        assertEquals(750, jdbcTemplate.queryForObject("select duration_sec from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-1'", Integer.class, T));
        assertEquals("2026-12-20 09:00:00", jdbcTemplate.queryForObject("select date_format(start_time, '%Y-%m-%d %H:%i:%s') "
            + "from focus_training_session where tenant_id = ? and session_id = 'T18-OFF-1'", String.class, T));
        assertTrue(jdbcTemplate.queryForObject("select metrics_json from focus_training_session "
            + "where tenant_id = ? and session_id = 'T18-OFF-1'", String.class, T).contains("0.9"));
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and action = 'sync' "
            + "and obj_id = ?", T, String.valueOf(first.get(0).getId())), "重复补传不应重复写审计");

        // 模拟数据：生产默认拒绝 40030
        FocusChildOfflineSessionBo demo = offlineBo("T18-OFF-DEMO", CHILD_A, ITEM_A1,
            "2026-12-20 12:00:00", "2026-12-20 12:05:00", "1");
        demo.setDataSource("3");
        FocusChildSessionSyncBo demoBo = new FocusChildSessionSyncBo();
        demoBo.setSessions(List.of(demo));
        ServiceException demoEx = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.syncSessions(demoBo)));
        assertEquals(FocusErrorCode.DEMO_DATA_FORBIDDEN.getCode(), demoEx.getCode());

        // 离线状态只允许 1/2
        FocusChildOfflineSessionBo running = offlineBo("T18-OFF-RUN", CHILD_A, ITEM_A1,
            "2026-12-20 12:00:00", "2026-12-20 12:05:00", "0");
        FocusChildSessionSyncBo runBo = new FocusChildSessionSyncBo();
        runBo.setSessions(List.of(running));
        ServiceException stateEx = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.syncSessions(runBo)));
        assertEquals(FocusErrorCode.SESSION_DATA_INVALID.getCode(), stateEx.getCode());

        // 非负责教师补传 → 40303；管理员未登记负责关系也拒绝（R18）
        ServiceException teacherB = assertThrows(ServiceException.class,
            () -> asTeacherB(() -> childApiService.syncSessions(demoBo)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), teacherB.getCode());
        ServiceException admin = assertThrows(ServiceException.class,
            () -> asAdmin(() -> childApiService.syncSessions(bo)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), admin.getCode());
    }

    @Test
    @DisplayName("更正申请：只写审计留痕、不覆盖原 metrics_json，详情 corrections 回显原值与更正指标")
    void correctionKeepsOriginalAndListsAudit() {
        FocusSessionVo started = asTeacherA(() -> sessionService.startSession(
            startBo("T18-COR-1", ITEM_A1, CHILD_A, null)));
        FocusSessionVo finished = asTeacherA(() -> sessionService.finishSession(started.getId(),
            finishBo(started.getStartTime(), 600, metrics(0.9, 0.83, 12))));
        String originalJson = jdbcTemplate.queryForObject("select metrics_json from focus_training_session "
            + "where tenant_id = ? and id = ?", String.class, T, finished.getId());

        FocusSessionCorrectBo correct = new FocusSessionCorrectBo();
        correct.setReason("设备误记，按现场观察记录更正");
        Map<String, Object> corrected = new LinkedHashMap<>();
        corrected.put("completion", 0.8);
        corrected.put("accuracy", 0.75);
        corrected.put("rounds", 10);
        corrected.put("avgReactionMs", 1900);
        corrected.put("prompts", 1);
        correct.setCorrectedMetrics(corrected);

        FocusSessionVo detail = asTeacherA(() -> sessionService.correctSession(finished.getId(), correct));
        assertEquals(1, detail.getCorrections().size());
        FocusSessionCorrectionVo item = detail.getCorrections().get(0);
        assertEquals("设备误记，按现场观察记录更正", item.getReason());
        assertEquals(0.8, ((Number) item.getCorrectedMetrics().get("completion")).doubleValue(), 0.0001);
        assertEquals(0.9, ((Number) item.getOriginalMetrics().get("completion")).doubleValue(), 0.0001);
        assertEquals("教师甲", item.getOperatorName());
        assertNotNull(item.getOpTime());

        // 原场次字段与指标完全不变
        assertEquals(originalJson, jdbcTemplate.queryForObject("select metrics_json from focus_training_session "
            + "where tenant_id = ? and id = ?", String.class, T, finished.getId()));
        assertEquals(600, jdbcTemplate.queryForObject("select duration_sec from focus_training_session "
            + "where tenant_id = ? and id = ?", Integer.class, T, finished.getId()));
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and module = 'training' "
            + "and action = 'correct' and obj_id = ?", T, String.valueOf(finished.getId())));

        // 进行中不可更正
        FocusSessionVo running = asTeacherA(() -> sessionService.startSession(
            startBo("T18-COR-2", ITEM_A1, CHILD_A, null)));
        ServiceException runningEx = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.correctSession(running.getId(), correct)));
        assertEquals(40904, runningEx.getCode());
        // 无权限教师不可更正（儿童范围）
        ServiceException denied = assertThrows(ServiceException.class,
            () -> asTeacherB(() -> sessionService.correctSession(finished.getId(), correct)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), denied.getCode());
        // 指标非法
        FocusSessionCorrectBo bad = new FocusSessionCorrectBo();
        bad.setReason("指标异常");
        bad.setCorrectedMetrics(Map.of("completion", 1.5));
        ServiceException badEx = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.correctSession(finished.getId(), bad)));
        assertEquals(FocusErrorCode.SESSION_DATA_INVALID.getCode(), badEx.getCode());
    }

    @Test
    @DisplayName("儿童端 tasks 合并训练任务、train 详情返回关卡与时长提示，R18 严格负责关系与同意/状态拦截")
    void childTasksAndTrainDetailR18() {
        FocusChildTasksVo teacherA = asTeacherA(() -> childApiService.tasks());
        List<Long> ids = teacherA.getTasks().stream().map(FocusChildTaskVo::getId).toList();
        assertEquals(List.of(ITEM_A1, ITEM_A4_NONGOAL), ids);
        FocusChildTaskVo train = teacherA.getTasks().get(0);
        assertEquals("train", train.getTaskType());
        assertEquals(ITEM_A1, train.getPlanItemId());
        assertEquals("视觉追踪 L1", train.getTitle());
        assertEquals("LV-T18-1", train.getLevelCode());
        assertEquals(15, train.getMinutes());
        assertEquals("场次测试儿童甲", train.getChildName());
        assertEquals("短期目标：独立完成 3 轮视觉追踪", train.getGoalDesc());
        FocusChildTaskVo nonGoal = teacherA.getTasks().get(1);
        assertEquals("非目标活动：视觉追踪放松", nonGoal.getActivityDesc());
        assertNull(nonGoal.getGoalDesc());

        // 其他老师只看到自己的儿童；管理员未登记负责关系、跨租户、同意过期/非在训/范围位不足均不出现
        assertEquals(List.of(ITEM_B1), asTeacherB(() -> childApiService.tasks()).getTasks().stream()
            .map(FocusChildTaskVo::getId).toList());
        assertTrue(asAdmin(() -> childApiService.tasks()).getTasks().isEmpty());
        assertTrue(asOtherAdmin(() -> childApiService.tasks()).getTasks().isEmpty());

        FocusChildTrainDetailVo detail = asTeacherA(() -> childApiService.trainDetail(ITEM_A1));
        assertEquals(ITEM_A1, detail.getPlanItemId());
        assertEquals(PLAN_A, detail.getPlanId());
        assertEquals("IEP-T18-001", detail.getPlanNo());
        assertEquals(CHILD_A, detail.getChildId());
        assertEquals("场次测试儿童甲", detail.getChildName());
        assertEquals("短期目标：独立完成 3 轮视觉追踪", detail.getGoalDesc());
        assertEquals("LV-T18-1", detail.getLevelCode());
        assertEquals("视觉追踪 L1", detail.getLevelName());
        assertEquals("按提示点击目标图形并保持专注", detail.getPlayDesc());
        assertEquals(15, detail.getMinutes());
        assertEquals(15, detail.getMaxMinutes());
        assertTrue(detail.getAdultCompanionRequired());
        assertTrue(detail.getAdultCompanionNotice().contains("成人陪同"));

        // R18：非负责教师 / 管理员未登记 / 跨租户
        ServiceException deniedB = assertThrows(ServiceException.class,
            () -> asTeacherB(() -> childApiService.trainDetail(ITEM_A1)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), deniedB.getCode());
        ServiceException deniedAdmin = assertThrows(ServiceException.class,
            () -> asAdmin(() -> childApiService.trainDetail(ITEM_A1)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), deniedAdmin.getCode());
        ServiceException cross = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.trainDetail(ITEM_F1)));
        assertEquals(404, cross.getCode());
        Integer deniedCount = jdbcTemplate.queryForObject("select count(*) from focus_audit_log "
            + "where tenant_id = ? and action = 'scope_denied' and result = '0'", Integer.class, T);
        assertTrue(deniedCount != null && deniedCount >= 2);

        // 目标变更待确认 / 停用 / 关卡下架 → 40904
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.trainDetail(ITEM_A2_CHANGE))).getCode());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.trainDetail(ITEM_A3_DISABLED))).getCode());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.trainDetail(ITEM_OFF))).getCode());
        // 同意过期 40301 / 范围位不足 40302 / 已结案 40904
        assertEquals(FocusErrorCode.CONSENT_REQUIRED.getCode(), assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.trainDetail(ITEM_C1))).getCode());
        assertEquals(FocusErrorCode.CONSENT_SCOPE_MISSING.getCode(), assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.trainDetail(ITEM_E1))).getCode());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.trainDetail(ITEM_D1))).getCode());
    }

    @Test
    @DisplayName("儿童端开始/完成/中止：source=1、sessionId 必填且幂等、非负责 40303、重复完成 40904")
    void childSessionLifecycle() {
        FocusSessionStartBo bo = startBo("T18-CH-001", ITEM_A1, CHILD_A, "1");
        FocusSessionStartBo missing = startBo("", ITEM_A1, CHILD_A, "1");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.startSession(missing))).getCode());
        ServiceException wrongSource = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.startSession(startBo("T18-CH-X", ITEM_A1, CHILD_A, "2"))));
        assertEquals(400, wrongSource.getCode());
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asAdmin(() -> childApiService.startSession(bo))).getCode());

        FocusSessionVo start = asTeacherA(() -> childApiService.startSession(bo));
        assertEquals("1", start.getSource());
        assertEquals("0", start.getStatus());
        assertEquals("PAD-03", start.getDeviceId());
        FocusSessionVo duplicate = asTeacherA(() -> childApiService.startSession(bo));
        assertEquals(start.getId(), duplicate.getId(), "学生端 sessionId 开始幂等");
        assertEquals(1, count("select count(*) from focus_training_session where tenant_id = ? and session_id = ?",
            T, "T18-CH-001"));

        ServiceException mismatch = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.startSession(startBo("T18-CH-002", ITEM_A1, CHILD_B, "1"))));
        assertEquals(FocusErrorCode.SESSION_DATA_INVALID.getCode(), mismatch.getCode());

        // 非负责老师完成/中止 40303
        FocusSessionFinishBo finish = finishBo(start.getStartTime(), 300, metrics(0.85, 0.8, 9));
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> childApiService.finishSession("T18-CH-001", finish))).getCode());
        FocusSessionVo done = asTeacherA(() -> childApiService.finishSession("T18-CH-001", finish));
        assertEquals("1", done.getStatus());
        assertEquals(300, done.getDurationSec());
        assertEquals("1", jdbcTemplate.queryForObject("select source from focus_training_session "
            + "where tenant_id = ? and id = ?", String.class, T, done.getId()));
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> childApiService.finishSession("T18-CH-001", finish))).getCode());

        FocusSessionStartBo abortStart = startBo("T18-CH-003", ITEM_A1, CHILD_A, "1");
        asTeacherA(() -> childApiService.startSession(abortStart));
        FocusSessionAbortBo abort = new FocusSessionAbortBo();
        abort.setReason("儿童不适，提前结束");
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> childApiService.abortSession("T18-CH-003", abort))).getCode());
        FocusSessionVo aborted = asTeacherA(() -> childApiService.abortSession("T18-CH-003", abort));
        assertEquals("2", aborted.getStatus());
        assertEquals("儿童不适，提前结束", aborted.getAbortReason());
    }

    @Test
    @DisplayName("管理端列表/详情/汇总：数据范围、筛选、完成时长、出勤率 2/3、维度占比、更正回显")
    void listDetailSummaryScopeAndShares() {
        FocusSessionVo s1 = asTeacherA(() -> sessionService.startSession(
            startBo("T18-L-001", ITEM_A1, CHILD_A, null)));
        asTeacherA(() -> sessionService.finishSession(s1.getId(),
            finishBo(s1.getStartTime(), 750, metrics(0.9, 0.83, 12))));
        // 用另一计划项（非目标、视觉追踪维度）完成 300 秒
        FocusSessionVo s2 = asTeacherA(() -> sessionService.startSession(
            startBo("T18-L-002", ITEM_A4_NONGOAL, CHILD_A, null)));
        asTeacherA(() -> sessionService.finishSession(s2.getId(),
            finishBo(s2.getStartTime(), 300, metrics(0.8, 0.7, 6))));
        FocusSessionVo s3 = asTeacherA(() -> sessionService.startSession(
            startBo("T18-L-003", ITEM_A1, CHILD_A, null)));
        FocusSessionAbortBo abort = new FocusSessionAbortBo();
        abort.setReason("临时中止");
        abort.setEndTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
            .format(new Date(s3.getStartTime().getTime() + 120_000L)));
        asTeacherA(() -> sessionService.abortSession(s3.getId(), abort));

        // 列表范围：教师甲只看儿童甲，教师乙看不到，管理员全部
        var pageA = asTeacherA(() -> sessionService.queryPageList(null, null, null, null, null, null,
            null, null, null, new PageQuery(20, 1)));
        assertEquals(3, pageA.getTotal());
        assertTrue(pageA.getRows().stream().allMatch(v -> v.getChildId() != null && v.getChildId() == CHILD_A));
        var pageB = asTeacherB(() -> sessionService.queryPageList(null, null, null, null, null, null,
            null, null, null, new PageQuery(20, 1)));
        assertEquals(0, pageB.getTotal());
        var pageAdmin = asAdmin(() -> sessionService.queryPageList(null, null, null, null, null, null,
            null, null, null, new PageQuery(20, 1)));
        assertEquals(3, pageAdmin.getTotal());
        var finishedPage = asAdmin(() -> sessionService.queryPageList(CHILD_A, null, null, "1", null, null,
            null, null, null, new PageQuery(20, 1)));
        assertEquals(2, finishedPage.getTotal());
        var keywordPage = asAdmin(() -> sessionService.queryPageList(null, null, null, null, null, null,
            null, null, "T18-L-002", new PageQuery(20, 1)));
        assertEquals(1, keywordPage.getTotal());
        assertEquals("T18-L-002", keywordPage.getRows().get(0).getSessionId());
        var offlinePage = asAdmin(() -> sessionService.queryPageList(null, null, null, null, null, "1",
            null, null, null, new PageQuery(20, 1)));
        assertEquals(0, offlinePage.getTotal());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> sessionService.queryPageList(null, null, null, "9", null, null,
                null, null, null, new PageQuery(20, 1)))).getCode());

        // 详情与更正回显
        FocusSessionCorrectBo correct = new FocusSessionCorrectBo();
        correct.setReason("现场核对更正");
        correct.setCorrectedMetrics(Map.of("completion", 0.85, "accuracy", 0.8));
        FocusSessionVo corrected = asTeacherA(() -> sessionService.correctSession(s1.getId(), correct));
        FocusSessionVo detail = asTeacherA(() -> sessionService.queryDetail(s1.getId()));
        assertEquals(1, detail.getCorrections().size());
        assertEquals("现场核对更正", detail.getCorrections().get(0).getReason());
        assertEquals(corrected.getCorrections().size(), detail.getCorrections().size());
        assertEquals("1", detail.getStatus());
        assertEquals("4", planStatus(PLAN_A));

        // 汇总：完成 2 次，总 1050 秒 / 17 分钟；维度占比 750/1050 与 300/1050；出勤率 2/3
        LocalDate today = LocalDate.now();
        FocusSessionSummaryVo summary = asTeacherA(() -> sessionService.summary(CHILD_A,
            today.minusDays(3).toString(), today.plusDays(1).toString()));
        assertEquals(CHILD_A, summary.getChildId());
        assertEquals("场次测试儿童甲", summary.getChildName());
        assertEquals(2, summary.getSessionCount(), "中止场次不计入完成次数");
        assertEquals(1050L, summary.getTotalDurationSec());
        assertEquals(17L, summary.getTotalMinutes());
        assertEquals(4, summary.getScheduleCount());
        assertEquals(3, summary.getCheckedCount());
        assertEquals(2, summary.getAttendedCount());
        assertEquals(0.6667, summary.getAttendanceRate().doubleValue(), 0.0001);
        assertEquals(2, summary.getDimensionShares().size());
        assertEquals("D-T18-A", summary.getDimensionShares().get(0).getDimensionCode());
        assertEquals("注意力", summary.getDimensionShares().get(0).getDimensionName());
        assertEquals(750L, summary.getDimensionShares().get(0).getDurationSec());
        assertEquals(0.7143, summary.getDimensionShares().get(0).getRatio().doubleValue(), 0.0001);
        assertEquals("D-T18-B", summary.getDimensionShares().get(1).getDimensionCode());
        assertEquals("视觉追踪", summary.getDimensionShares().get(1).getDimensionName());
        assertEquals(300L, summary.getDimensionShares().get(1).getDurationSec());
        assertEquals(0.2857, summary.getDimensionShares().get(1).getRatio().doubleValue(), 0.0001);

        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> sessionService.summary(CHILD_A, null, null))).getCode());
        assertEquals(40908, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.summary(CHILD_A, today.toString(), today.minusDays(1).toString()))).getCode());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> sessionService.summary(null, null, null))).getCode());
    }

    @Test
    @DisplayName("边界与隔离：管理端自动生成场次号、冲突 40909、跨租户 404、时间倒挂 40908、非法指标")
    void boundariesAndCrossTenant() {
        FocusSessionVo generated = asAdmin(() -> sessionService.startSession(
            startBo(null, ITEM_A1, CHILD_A, null)));
        assertNotNull(generated.getSessionId());
        assertTrue(generated.getSessionId().length() >= 32);
        assertEquals("2", generated.getSource());
        assertEquals(ADMIN, generated.getOperatorId());

        // 儿童与计划项不匹配
        assertEquals(FocusErrorCode.SESSION_DATA_INVALID.getCode(), assertThrows(ServiceException.class,
            () -> asAdmin(() -> sessionService.startSession(startBo("T18-B-001", ITEM_A1, CHILD_B, null)))).getCode());
        // 同 sessionId 不同计划项 → 40909
        asAdmin(() -> sessionService.startSession(startBo("T18-B-002", ITEM_A1, CHILD_A, null)));
        assertEquals(FocusErrorCode.SESSION_DATA_INVALID.getCode(), assertThrows(ServiceException.class,
            () -> asAdmin(() -> sessionService.startSession(startBo("T18-B-002", ITEM_A4_NONGOAL, CHILD_A, null)))).getCode());
        // 非负责教师管理端开始 → 40303
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), assertThrows(ServiceException.class,
            () -> asTeacherB(() -> sessionService.startSession(startBo("T18-B-003", ITEM_A1, CHILD_A, null)))).getCode());
        // 缺少计划项 → 400；计划项不存在 → 404
        FocusSessionStartBo missing = startBo("T18-B-004", ITEM_A1, CHILD_A, null);
        missing.setPlanItemId(null);
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> sessionService.startSession(missing))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asAdmin(() -> sessionService.startSession(startBo("T18-B-004", 0L, null, null)))).getCode());

        // 跨租户：场次不存在 404；对照租户详情看不到；跨租户计划项 404
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> sessionService.queryDetail(generated.getId()))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asAdmin(() -> sessionService.startSession(startBo("T18-B-005", ITEM_F1, null, null)))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asAdmin(() -> sessionService.finishSession(9999999999L, new FocusSessionFinishBo()))).getCode());

        // 结束时间早于开始时间 → 40908
        FocusSessionVo s = asAdmin(() -> sessionService.startSession(startBo("T18-B-006", ITEM_A1, CHILD_A, null)));
        FocusSessionFinishBo early = new FocusSessionFinishBo();
        early.setEndTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
            .format(new Date(s.getStartTime().getTime() - 60_000L)));
        assertEquals(FocusErrorCode.TIME_RANGE_INVALID.getCode(), assertThrows(ServiceException.class,
            () -> asAdmin(() -> sessionService.finishSession(s.getId(), early))).getCode());

        // 指标校验：accuracy 超 1、rounds 为小数、非数字 → 40909
        for (Map<String, Object> bad : List.of(
            Map.<String, Object>of("accuracy", 1.2),
            Map.<String, Object>of("rounds", 1.5),
            Map.<String, Object>of("prompts", "很多"))) {
            FocusSessionFinishBo bo = new FocusSessionFinishBo();
            bo.setEndTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                .format(new Date(s.getStartTime().getTime() + 60_000L)));
            bo.setMetrics(bad);
            assertEquals(FocusErrorCode.SESSION_DATA_INVALID.getCode(), assertThrows(ServiceException.class,
                () -> asAdmin(() -> sessionService.finishSession(s.getId(), bo))).getCode());
        }
    }
}
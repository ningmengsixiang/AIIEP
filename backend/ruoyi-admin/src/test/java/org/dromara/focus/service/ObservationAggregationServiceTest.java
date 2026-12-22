package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.bo.FocusObservationBo;
import org.dromara.focus.domain.service.TrainingDataAggregator;
import org.dromara.focus.domain.vo.FocusObservationVo;
import org.dromara.focus.domain.vo.FocusTrainingGoalProgressVo;
import org.dromara.focus.domain.vo.FocusTrainingPeriodSummaryVo;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * 观察记录与周月聚合验证（T20 / F7.2 / F7.3 / R01 / DS08）。
 *
 * <p>覆盖观察记录 CRUD、标签数组与字典校验、关联场次校验、无有效同意 40301 / 范围位 40302、
 * 数据范围 40303 / 跨租户 404、仅本人 24 小时编辑窗口 40904、软删留痕、周 / 月周期边界与目标进度。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("ObservationRecord 观察记录 / TrainingDataAggregator 周月聚合")
class ObservationAggregationServiceTest {

    private static final String T = "990100";
    private static final String OTHER = "990101";
    private static final long ADMIN = 9901000001L;
    private static final long TEACHER_A = 9901000002L;
    private static final long TEACHER_B = 9901000003L;
    private static final long OTHER_ADMIN = 9901010001L;
    private static final long DEPT = 9901003001L;
    private static final long CHILD_A = 9901001001L;
    private static final long CHILD_B = 9901001002L;
    private static final long CHILD_EXPIRED = 9901001003L;
    private static final long CHILD_SCOPE = 9901001004L;
    private static final long CHILD_PAUSED = 9901001005L;
    private static final long CHILD_OTHER = 9901011001L;
    private static final long PLAN_A = 9901004001L;
    private static final long GOAL_LONG = 9901005001L;
    private static final long GOAL_A = 9901005002L;
    private static final long GOAL_B = 9901005003L;
    private static final long GOAL_CANCELLED = 9901005004L;
    private static final long LEVEL_A = 9901007001L;
    private static final long ITEM_A1 = 9901008001L;
    private static final long REVIEW_1 = 9901009001L;
    private static final long REVIEW_2 = 9901009002L;
    private static final long REVIEW_PENDING = 9901009003L;
    private static final long REVIEW_ITEM_1 = 9901009101L;
    private static final long REVIEW_ITEM_2 = 9901009102L;
    private static final long REVIEW_ITEM_PENDING = 9901009103L;

    @Autowired
    private IFocusObservationService observationService;

    @Autowired
    private TrainingDataAggregator aggregator;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_stage_review_item where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_stage_review where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_schedule where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_session where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_training_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_goal where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_iep_plan where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_observation where tenant_id in (?, ?)", T, OTHER);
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
        insertUser(ADMIN, T, "t20_admin", "机构管理员");
        insertUser(TEACHER_A, T, "t20_teacher_a", "教师甲");
        insertUser(TEACHER_B, T, "t20_teacher_b", "教师乙");
        insertUser(OTHER_ADMIN, OTHER, "t20_other_admin", "对照机构管理员");

        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, status, "
            + "del_flag, create_time) values (9901007501, ?, 'D-T20-A', '注意力', 1, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, status, "
            + "del_flag, create_time) values (9901007502, ?, 'D-T20-B', '视觉追踪', 2, '0', '0', now())", T);

        insertChild(CHILD_A, T, "C-T20-A", "观察测试儿童甲", "1", "1");
        insertChild(CHILD_B, T, "C-T20-B", "观察测试儿童乙", "1", "1");
        insertChild(CHILD_EXPIRED, T, "C-T20-C", "同意过期儿童", "1", "2");
        insertChild(CHILD_SCOPE, T, "C-T20-D", "范围位不足儿童", "1", "1");
        insertChild(CHILD_PAUSED, T, "C-T20-E", "暂停在训儿童", "2", "1");
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T20-F', '对照机构儿童', '1', '2018-01-01', 9901013001, '1', '1', '0', '1', '0', now())",
            CHILD_OTHER, OTHER);

        insertMember(9901002001L, T, CHILD_A, TEACHER_A);
        insertMember(9901002002L, T, CHILD_B, TEACHER_B);
        insertMember(9901002003L, T, CHILD_EXPIRED, TEACHER_A);
        insertMember(9901002004L, T, CHILD_SCOPE, TEACHER_A);
        insertMember(9901002005L, T, CHILD_PAUSED, TEACHER_A);

        LocalDate today = LocalDate.now();
        insertConsent(9901003001L, T, "CT-T20-A", CHILD_A, 1, "1", today.plusDays(30));
        insertConsent(9901003002L, T, "CT-T20-B", CHILD_B, 1, "1", today.plusDays(30));
        insertConsent(9901003003L, T, "CT-T20-C", CHILD_EXPIRED, 1, "1", today.minusDays(1));
        insertConsent(9901003004L, T, "CT-T20-D", CHILD_SCOPE, 2, "1", today.plusDays(30));
        insertConsent(9901003005L, T, "CT-T20-E", CHILD_PAUSED, 1, "1", today.plusDays(30));

        insertLevel(LEVEL_A, T, "LV-T20-1", "视觉追踪 L1");
        jdbcTemplate.update("insert into focus_iep_plan (id, tenant_id, plan_no, child_id, plan_type, version_no, "
                + "is_current, cycle_start, cycle_end, status, source_assessment_id, summary, del_flag, create_time) "
                + "values (?, ?, 'IEP-T20-001', ?, '1', 1, '1', '2026-01-01', '2026-12-31', '4', 0, 'T20 测试计划', '0', now())",
            PLAN_A, T, CHILD_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, del_flag, create_time) values (?, ?, ?, 'G-01', '1', 'D-T20-A', "
            + "'长期目标：提升注意力', '1', 0, '0', now())", GOAL_LONG, T, PLAN_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, baseline_value, target_value, measure_method, measure_freq, start_date, "
            + "end_date, del_flag, create_time) values (?, ?, ?, 'G-02', '2', 'D-T20-A', '短期目标：独立完成视觉追踪', "
            + "'2', 1, '2轮', '5轮', '2', '每周', '2026-01-01', '2026-12-31', '0', now())", GOAL_A, T, PLAN_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, baseline_value, target_value, measure_method, measure_freq, start_date, "
            + "end_date, del_flag, create_time) values (?, ?, ?, 'G-03', '2', 'D-T20-B', '短期目标：延长专注时长', "
            + "'2', 2, '3分钟', '10分钟', '3', '每月', '2026-01-01', '2026-12-31', '0', now())", GOAL_B, T, PLAN_A);
        jdbcTemplate.update("insert into focus_iep_goal (id, tenant_id, plan_id, goal_no, goal_type, dimension_code, "
            + "goal_desc, status, sort_order, del_flag, create_time) values (?, ?, ?, 'G-04', '2', 'D-T20-A', "
            + "'已取消目标不应出现', '6', 3, '0', now())", GOAL_CANCELLED, T, PLAN_A);
        jdbcTemplate.update("insert into focus_training_plan (id, tenant_id, plan_item_no, plan_id, plan_version, goal_id, "
                + "child_id, level_id, weekly_times, minutes, implementer_id, place, start_date, end_date, status, "
                + "exec_status, change_flag, remark, del_flag, create_time) "
                + "values (?, ?, 'TP-T20-001', ?, 1, ?, ?, ?, 3, 15, ?, '训练室', '2026-01-01', '2026-12-31', "
                + "'1', '1', '0', null, '0', now())",
            ITEM_A1, T, PLAN_A, GOAL_A, CHILD_A, LEVEL_A, TEACHER_A);

        // 观察关联场次（今天）
        insertSession(9901006001L, T, "T20-OBS-S1", CHILD_A, PLAN_A, ITEM_A1, GOAL_A, LEVEL_A,
            LocalDateTime.now().minusMinutes(10), 300, "1");
        // 周 / 月聚合固定 2026-05 数据
        insertSession(9901006002L, T, "T20-AGG-1", CHILD_A, PLAN_A, ITEM_A1, GOAL_A, LEVEL_A,
            LocalDateTime.of(2026, 5, 12, 10, 0), 600, "1");
        insertSession(9901006003L, T, "T20-AGG-2", CHILD_A, PLAN_A, ITEM_A1, GOAL_B, LEVEL_A,
            LocalDateTime.of(2026, 5, 14, 9, 0), 300, "1");
        insertSession(9901006004L, T, "T20-AGG-3", CHILD_A, PLAN_A, ITEM_A1, GOAL_A, LEVEL_A,
            LocalDateTime.of(2026, 5, 20, 9, 0), 400, "1");
        insertSession(9901006005L, T, "T20-AGG-4", CHILD_A, PLAN_A, ITEM_A1, GOAL_A, LEVEL_A,
            LocalDateTime.of(2026, 4, 30, 9, 0), 200, "1");
        insertSession(9901006006L, T, "T20-AGG-5", CHILD_A, PLAN_A, ITEM_A1, GOAL_A, LEVEL_A,
            LocalDateTime.of(2026, 5, 13, 9, 0), 500, "2");

        insertSchedule(9901006501L, T, CHILD_A, ITEM_A1, LocalDate.of(2026, 5, 12), "1");
        insertSchedule(9901006502L, T, CHILD_A, ITEM_A1, LocalDate.of(2026, 5, 13), "3");
        insertSchedule(9901006503L, T, CHILD_A, ITEM_A1, LocalDate.of(2026, 5, 14), "2");
        insertSchedule(9901006504L, T, CHILD_A, ITEM_A1, LocalDate.of(2026, 4, 30), "4");

        insertReview(REVIEW_1, "SM-T20-001", LocalDate.of(2026, 5, 10), "2");
        insertReview(REVIEW_2, "SM-T20-002", LocalDate.of(2026, 5, 1), "2");
        insertReview(REVIEW_PENDING, "SM-T20-003", LocalDate.of(2026, 5, 12), "1");
        insertReviewItem(REVIEW_ITEM_1, REVIEW_1, GOAL_A, "2");
        insertReviewItem(REVIEW_ITEM_2, REVIEW_2, GOAL_A, "3");
        insertReviewItem(REVIEW_ITEM_PENDING, REVIEW_PENDING, GOAL_A, "1");
    }

    private void insertUser(long id, String tenant, String username, String nick) {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, ?, ?, '0', '0', now())", id, tenant, username, nick);
    }

    private void insertChild(long id, String tenant, String no, String name, String status, String consentStatus) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, dept_id, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', '2018-01-01', ?, ?, ?, '0', '1', '0', now())",
            id, tenant, no, name, DEPT, status, consentStatus);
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

    private void insertLevel(long id, String tenant, String code, String name) {
        jdbcTemplate.update("insert into focus_level (id, tenant_id, level_code, level_name, dimensions, difficulty, "
                + "play_desc, duration_sec, age_range, asset_version, game_type, status, sort_order, del_flag, create_time) "
                + "values (?, ?, ?, ?, 'D-T20-A', '2', '追踪目标', 300, '4-9', 'v1', '2d_touch', '1', 1, '0', now())",
            id, tenant, code, name);
    }

    private void insertSession(long id, String tenant, String sessionNo, long childId, long planId, long itemId,
                               Long goalId, long levelId, LocalDateTime start, int durationSec, String status) {
        jdbcTemplate.update("insert into focus_training_session (id, tenant_id, session_id, child_id, plan_id, "
                + "plan_item_id, goal_id, level_id, start_time, end_time, duration_sec, status, source, operator_id, "
                + "offline_flag, duration_exceeded, data_source, create_time) values "
                + "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '2', ?, '0', '0', '2', now())",
            id, tenant, sessionNo, childId, planId, itemId, goalId, levelId,
            Timestamp.valueOf(start), Timestamp.valueOf(start.plusSeconds(durationSec)),
            durationSec, status, TEACHER_A);
    }

    private void insertSchedule(long id, String tenant, long childId, long itemId, LocalDate date, String att) {
        jdbcTemplate.update("insert into focus_schedule (id, tenant_id, child_id, plan_item_id, plan_date, start_time, "
                + "end_time, implementer_id, attendance, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, '09:00', '10:00', ?, ?, '0', now())",
            id, tenant, childId, itemId, java.sql.Date.valueOf(date), TEACHER_A, att);
    }

    private void insertReview(long id, String no, LocalDate date, String status) {
        jdbcTemplate.update("insert into focus_stage_review (id, tenant_id, review_no, plan_id, plan_version, child_id, "
                + "review_date, reviewer_id, status, del_flag, create_time) "
                + "values (?, ?, ?, ?, 1, ?, ?, ?, ?, '0', now())",
            id, T, no, PLAN_A, CHILD_A, java.sql.Date.valueOf(date), TEACHER_A, status);
    }

    private void insertReviewItem(long id, long reviewId, long goalId, String achieveLevel) {
        jdbcTemplate.update("insert into focus_stage_review_item (id, tenant_id, review_id, goal_id, goal_desc, "
                + "achieve_level, sort_order, create_time) values (?, ?, ?, ?, '目标快照', ?, 1, now())",
            id, T, reviewId, goalId, achieveLevel);
    }

    private FocusObservationBo obsBo(long childId, String sessionId) {
        FocusObservationBo bo = new FocusObservationBo();
        bo.setChildId(childId);
        bo.setScene("2");
        bo.setTags(List.of("1", "3", "1"));
        bo.setContent("训练中注意力较集中，能按提示完成三轮任务。");
        bo.setObsTime("2026-12-20 10:30:00");
        bo.setSessionId(sessionId);
        bo.setRemark("现场记录");
        return bo;
    }

    @Test
    @DisplayName("观察记录：新增 / 列表筛选 / 详情 / 本人 24h 编辑 / 软删留痕 / 审计")
    void observationCrudAndEditWindow() {
        FocusObservationVo created = asTeacherA(() -> observationService.add(obsBo(CHILD_A, "T20-OBS-S1")));
        assertNotNull(created.getId());
        assertEquals(CHILD_A, created.getChildId());
        assertEquals("观察测试儿童甲", created.getChildName());
        assertEquals("2", created.getScene());
        assertEquals(List.of("1", "3"), created.getTags(), "标签去重并保持顺序");
        assertEquals("2", created.getDataSource());
        assertEquals(TEACHER_A, created.getRecorderId());
        assertEquals("教师甲", created.getRecorderName());
        assertEquals("T20-OBS-S1", created.getSessionId());
        assertEquals("1", created.getSessionStatus());
        assertTrue(created.getEditable());
        assertEquals(1, count("select count(*) from focus_observation where tenant_id = ? and id = ? and del_flag = '0'",
            T, created.getId()));
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and module = 'observation' "
            + "and action = 'add' and obj_id = ?", T, String.valueOf(created.getId())));

        // 列表与筛选
        asTeacherA(() -> observationService.add(obsBo(CHILD_A, null)));
        var page = asTeacherA(() -> observationService.queryPageList(null, "2", "1", "2026-12-01", "2026-12-31",
            "三轮", new PageQuery(20, 1)));
        assertEquals(2, page.getTotal());
        var byTag = asTeacherA(() -> observationService.queryPageList(CHILD_A, "2", "3", null, null, null,
            new PageQuery(20, 1)));
        assertEquals(2, byTag.getTotal());
        var noMatch = asTeacherA(() -> observationService.queryPageList(CHILD_A, "1", "6", null, null, null,
            new PageQuery(20, 1)));
        assertEquals(0, noMatch.getTotal());
        var byKeywordChild = asTeacherA(() -> observationService.queryPageList(null, null, null, null, null,
            "儿童甲", new PageQuery(20, 1)));
        assertEquals(2, byKeywordChild.getTotal());
        var teacherBPage = asTeacherB(() -> observationService.queryPageList(null, null, null, null, null, null,
            new PageQuery(20, 1)));
        assertEquals(0, teacherBPage.getTotal(), "教师乙不可见教师甲负责儿童的观察记录");
        var adminPage = asAdmin(() -> observationService.queryPageList(null, null, null, null, null, null,
            new PageQuery(20, 1)));
        assertEquals(2, adminPage.getTotal());
        var otherPage = asOtherAdmin(() -> observationService.queryPageList(null, null, null, null, null, null,
            new PageQuery(20, 1)));
        assertEquals(0, otherPage.getTotal(), "跨租户不可见");

        FocusObservationVo detail = asTeacherA(() -> observationService.queryDetail(created.getId()));
        assertEquals("训练中注意力较集中，能按提示完成三轮任务。", detail.getContent());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> observationService.queryDetail(created.getId()))).getCode());

        // 修改：换标签 / 内容 / 关联场次
        FocusObservationBo update = obsBo(CHILD_A, "T20-OBS-S1");
        update.setScene("3");
        update.setTags(List.of("6"));
        update.setContent("家庭场景补充观察，配合度良好。");
        update.setObsTime("2026-12-20 11:00");
        FocusObservationVo updated = asTeacherA(() -> observationService.update(created.getId(), update));
        assertEquals("3", updated.getScene());
        assertEquals(List.of("6"), updated.getTags());
        assertEquals("家庭场景补充观察，配合度良好。", updated.getContent());
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and module = 'observation' "
            + "and action = 'edit' and obj_id = ?", T, String.valueOf(created.getId())));

        // 仅本人可改：管理员非记录人 403
        assertEquals(403, assertThrows(ServiceException.class,
            () -> asAdmin(() -> observationService.update(created.getId(), update))).getCode());

        // 超过 24 小时：本人也拒绝 40904
        jdbcTemplate.update("update focus_observation set create_time = ? where tenant_id = ? and id = ?",
            Timestamp.valueOf(LocalDateTime.now().minusHours(25)), T, created.getId());
        ServiceException expiredEdit = assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.update(created.getId(), update)));
        assertEquals(40904, expiredEdit.getCode());
        assertTrue(expiredEdit.getMessage().contains("24 小时"));

        // 删除：非记录人非管理员被拒；原因必填；管理员软删留痕
        FocusObservationVo second = asTeacherA(() -> observationService.add(obsBo(CHILD_A, null)));
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asAdmin(() -> {
                observationService.remove(second.getId(), " ");
                return null;
            })).getCode());
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> {
                observationService.remove(second.getId(), "误录");
                return null;
            })).getCode());
        // admin 需要可访问儿童（是）且为管理员可删他人记录
        asAdmin(() -> {
            observationService.remove(second.getId(), "重复记录");
            return null;
        });
        FocusObservationVo deleted = jdbcTemplate.queryForObject(
            "select del_flag, remark from focus_observation where tenant_id = ? and id = ?",
            (rs, rowNum) -> {
                FocusObservationVo vo = new FocusObservationVo();
                vo.setRemark(rs.getString("remark"));
                vo.setContent(rs.getString("del_flag"));
                return vo;
            }, T, second.getId());
        assertEquals("1", deleted.getContent(), "软删 del_flag=1");
        assertEquals("重复记录", deleted.getRemark(), "删除原因写入 remark 保留痕迹");
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asAdmin(() -> observationService.queryDetail(second.getId()))).getCode());
        assertEquals(1, count("select count(*) from focus_audit_log where tenant_id = ? and module = 'observation' "
            + "and action = 'remove' and obj_id = ?", T, String.valueOf(second.getId())));
    }

    @Test
    @DisplayName("观察记录：同意 / 范围 / 数据范围 / 字段校验与跨租户隔离")
    void observationValidationScopeAndConsent() {
        // 无有效同意（已过期）→ 40301；范围位不足 → 40302；非在训 → 40904；非负责教师 → 40303；跨租户 → 404
        assertEquals(40301, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(obsBo(CHILD_EXPIRED, null)))).getCode());
        assertEquals(40302, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(obsBo(CHILD_SCOPE, null)))).getCode());
        assertEquals(40904, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(obsBo(CHILD_PAUSED, null)))).getCode());
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> observationService.add(obsBo(CHILD_A, null)))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asAdmin(() -> observationService.add(obsBo(CHILD_OTHER, null)))).getCode());

        // 字段校验
        FocusObservationBo noChild = obsBo(CHILD_A, null);
        noChild.setChildId(null);
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(noChild))).getCode());
        FocusObservationBo badScene = obsBo(CHILD_A, null);
        badScene.setScene("9");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(badScene))).getCode());
        FocusObservationBo noTags = obsBo(CHILD_A, null);
        noTags.setTags(List.of());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(noTags))).getCode());
        FocusObservationBo badTag = obsBo(CHILD_A, null);
        badTag.setTags(List.of("9"));
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(badTag))).getCode());
        FocusObservationBo blankContent = obsBo(CHILD_A, null);
        blankContent.setContent("   ");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(blankContent))).getCode());
        FocusObservationBo longContent = obsBo(CHILD_A, null);
        longContent.setContent("观".repeat(2001));
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(longContent))).getCode());
        FocusObservationBo noTime = obsBo(CHILD_A, null);
        noTime.setObsTime(null);
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(noTime))).getCode());
        FocusObservationBo badTime = obsBo(CHILD_A, null);
        badTime.setObsTime("2026/12/20");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(badTime))).getCode());
        FocusObservationBo wrongSession = obsBo(CHILD_A, "NOT-EXISTS");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(wrongSession))).getCode());
        FocusObservationBo otherChildSession = obsBo(CHILD_A, "T20-AGG-1");
        otherChildSession.setChildId(CHILD_A);
        // T20-AGG-1 属于儿童甲，但换到儿童乙（非负责教师先 40303；用管理员校验场次归属）
        otherChildSession.setChildId(CHILD_B);
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(otherChildSession))).getCode());
        FocusObservationBo demo = obsBo(CHILD_A, null);
        demo.setDataSource("3");
        assertEquals(40030, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(demo))).getCode());
        FocusObservationBo badSource = obsBo(CHILD_A, null);
        badSource.setDataSource("9");
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(badSource))).getCode());
        // 无有效同意仅可查看：先有效时新增，再撤回同意，列表仍可查看、新增 / 编辑拒绝 40301
        FocusObservationVo created = asTeacherA(() -> observationService.add(obsBo(CHILD_A, null)));
        jdbcTemplate.update("update focus_consent_record set status = '2' where tenant_id = ? and child_id = ?",
            T, CHILD_A);
        var afterWithdraw = asTeacherA(() -> observationService.queryPageList(CHILD_A, null, null, null, null, null,
            new PageQuery(20, 1)));
        assertEquals(1, afterWithdraw.getTotal(), "撤回同意后已有观察记录仍可查看");
        assertEquals(40301, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.add(obsBo(CHILD_A, null)))).getCode());
        FocusObservationBo edit = obsBo(CHILD_A, null);
        edit.setContent("撤回后尝试编辑");
        assertEquals(40301, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.update(created.getId(), edit))).getCode());
        assertEquals(40301, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> {
                observationService.remove(created.getId(), "清理");
                return null;
            })).getCode());

        // 非法筛选参数
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.queryPageList(null, "9", null, null, null, null,
                new PageQuery(20, 1)))).getCode());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.queryPageList(null, null, "9", null, null, null,
                new PageQuery(20, 1)))).getCode());
        assertEquals(40908, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> observationService.queryPageList(null, null, null, "2026-12-31", "2026-12-01",
                null, new PageQuery(20, 1)))).getCode());
    }

    @Test
    @DisplayName("周月聚合：周期边界、训练次数时长、出勤率、维度占比、目标进度与阶段评量达成")
    void periodSummaryWeekAndMonth() {
        FocusTrainingPeriodSummaryVo week = asTeacherA(() -> aggregator.periodSummary(CHILD_A, "week", "2026-05-13"));
        assertEquals("week", week.getPeriodType());
        assertEquals(LocalDate.of(2026, 5, 11), week.getFrom());
        assertEquals(LocalDate.of(2026, 5, 17), week.getTo());
        assertEquals(CHILD_A, week.getChildId());
        assertEquals("观察测试儿童甲", week.getChildName());
        assertEquals(2, week.getSessionCount(), "仅统计周期内已完成场次，中止与周期外不计");
        assertEquals(900L, week.getTotalDurationSec());
        assertEquals(15L, week.getTotalMinutes());
        assertEquals(3, week.getScheduleCount());
        assertEquals(3, week.getCheckedCount());
        assertEquals(2, week.getAttendedCount());
        assertEquals(0.6667, week.getAttendanceRate().doubleValue(), 0.0001);
        assertEquals(2, week.getDimensionShares().size());
        assertEquals("D-T20-A", week.getDimensionShares().get(0).getDimensionCode());
        assertEquals("注意力", week.getDimensionShares().get(0).getDimensionName());
        assertEquals(600L, week.getDimensionShares().get(0).getDurationSec());
        assertEquals(0.6667, week.getDimensionShares().get(0).getRatio().doubleValue(), 0.0001);
        assertEquals("D-T20-B", week.getDimensionShares().get(1).getDimensionCode());
        assertEquals(300L, week.getDimensionShares().get(1).getDurationSec());
        assertEquals(0.3333, week.getDimensionShares().get(1).getRatio().doubleValue(), 0.0001);

        assertEquals(2, week.getGoalProgress().size(), "长期目标与已取消目标不计入");
        FocusTrainingGoalProgressVo goalA = week.getGoalProgress().get(0);
        assertEquals(GOAL_A, goalA.getGoalId());
        assertEquals("G-02", goalA.getGoalNo());
        assertEquals("注意力", goalA.getDimensionName());
        assertEquals("2", goalA.getGoalStatus());
        assertEquals("5轮", goalA.getTargetValue());
        assertEquals(1, goalA.getSessionCount());
        assertEquals(600L, goalA.getTotalDurationSec());
        assertEquals(10L, goalA.getTotalMinutes());
        assertNotNull(goalA.getLastSessionTime());
        assertEquals("2", goalA.getLatestAchieveLevel(), "取最近一次已确认阶段评量（05-10），忽略待复核");
        assertEquals(LocalDate.of(2026, 5, 10), goalA.getLatestReviewDate());
        FocusTrainingGoalProgressVo goalB = week.getGoalProgress().get(1);
        assertEquals(GOAL_B, goalB.getGoalId());
        assertEquals("视觉追踪", goalB.getDimensionName());
        assertEquals(1, goalB.getSessionCount());
        assertEquals(300L, goalB.getTotalDurationSec());
        assertNull(goalB.getLatestAchieveLevel());

        // 月周期：05-01 ~ 05-31，包含 05-20 的 400 秒，排除 04-30
        FocusTrainingPeriodSummaryVo month = asTeacherA(() -> aggregator.periodSummary(CHILD_A, "month", "2026-05-13"));
        assertEquals("month", month.getPeriodType());
        assertEquals(LocalDate.of(2026, 5, 1), month.getFrom());
        assertEquals(LocalDate.of(2026, 5, 31), month.getTo());
        assertEquals(3, month.getSessionCount());
        assertEquals(1300L, month.getTotalDurationSec());
        assertEquals(21L, month.getTotalMinutes());
        assertEquals(0.6667, month.getAttendanceRate().doubleValue(), 0.0001);
        assertEquals(2, month.getDimensionShares().size());
        assertEquals(1000L, month.getDimensionShares().get(0).getDurationSec());
        assertEquals(0.7692, month.getDimensionShares().get(0).getRatio().doubleValue(), 0.0001);
        assertEquals(300L, month.getDimensionShares().get(1).getDurationSec());
        assertEquals(0.2308, month.getDimensionShares().get(1).getRatio().doubleValue(), 0.0001);
        assertEquals(2, month.getGoalProgress().size());
        assertEquals(2, month.getGoalProgress().get(0).getSessionCount());
        assertEquals(1000L, month.getGoalProgress().get(0).getTotalDurationSec());

        // 直接按日期区间聚合
        FocusTrainingPeriodSummaryVo ranged = asTeacherA(() -> aggregator.aggregate(CHILD_A,
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 13)));
        assertNull(ranged.getPeriodType());
        assertEquals(1, ranged.getSessionCount());
        assertEquals(600L, ranged.getTotalDurationSec());

        // 校验与数据范围
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> aggregator.periodSummary(CHILD_A, "quarter", "2026-05-13"))).getCode());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> aggregator.periodSummary(CHILD_A, "week", "2026/05/13"))).getCode());
        assertEquals(400, assertThrows(ServiceException.class,
            () -> asTeacherA(() -> aggregator.aggregate(CHILD_A, LocalDate.of(2026, 5, 2),
                LocalDate.of(2026, 5, 1)))).getCode());
        assertEquals(40303, assertThrows(ServiceException.class,
            () -> asTeacherB(() -> aggregator.periodSummary(CHILD_A, "week", "2026-05-13"))).getCode());
        assertEquals(404, assertThrows(ServiceException.class,
            () -> asOtherAdmin(() -> aggregator.periodSummary(CHILD_A, "week", "2026-05-13"))).getCode());

        // 默认 anchor=今天 也可用
        FocusTrainingPeriodSummaryVo todayWeek = asTeacherA(() -> aggregator.periodSummary(CHILD_A, "week", null));
        assertEquals("week", todayWeek.getPeriodType());
        assertNotNull(todayWeek.getFrom());
        assertFalse(todayWeek.getFrom().isAfter(todayWeek.getTo()));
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
}
package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusChildAssessmentItemBo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusChildAssessDetailVo;
import org.dromara.focus.domain.vo.FocusChildMeVo;
import org.dromara.focus.domain.vo.FocusChildTasksVo;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * 儿童端接口服务验证（T13 / F3.11 / F6.9 / R18 / AC-05）。
 *
 * <p>使用独立测试租户 990071（对照 990072），验证：/me 操作人与开关、
 * /tasks 仅返回当前操作人负责且同意有效的在训儿童 0/1 评估、/assess 只返回生效任务与已有记录、
 * /item 复用 recordItem 且固定 child:{taskId} 覆盖写入、管理员未登记负责关系同样拒绝、
 * 已完成 / 无同意 / 跨租户拦截、越权写 scope_denied 审计。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("ChildApiService 儿童端评估任务")
class FocusChildApiServiceTest {

    private static final String T = "990071";
    private static final String OTHER = "990072";
    private static final String MASTER = "000000";
    private static final long OPERATOR = 9900710001L;
    private static final long OTHER_USER = 9900710002L;
    private static final long ADMIN = 9900710003L;
    private static final long CHILD_A = 9900711001L;
    private static final long CHILD_B = 9900711002L;
    private static final long CHILD_C = 9900711003L;
    private static final long CHILD_D = 9900711004L;
    private static final long ASSESS_RUNNING = 9900712001L;
    private static final long ASSESS_PENDING = 9900712002L;
    private static final long ASSESS_REVIEW = 9900712003L;
    private static final long ASSESS_B = 9900712004L;
    private static final long ASSESS_C = 9900712005L;
    private static final long ASSESS_D = 9900712006L;
    private static final long ASSESS_CROSS = 9900722001L;
    private static final long TASK1 = 9900713001L;
    private static final long TASK2 = 9900713002L;
    private static final long TASK3_DISABLED = 9900713003L;
    private static final long ITEM_MANUAL = 9900714001L;
    private static final long ITEM_CHILD = 9900714002L;

    @Autowired
    private IFocusChildApiService childApiService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_assessment_item where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assessment where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child_member where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_child where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_assess_task where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_dimension where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_org_profile where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", T, OTHER);
        jdbcTemplate.update("delete from sys_user where tenant_id in (?, ?)", T, OTHER);
    }

    @BeforeEach
    void seedData() {
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't13_teacher', '儿童端老师', '0', '0', now())", OPERATOR, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't13_other', '其他老师', '0', '0', now())", OTHER_USER, T);
        jdbcTemplate.update("insert into sys_user (user_id, tenant_id, user_name, nick_name, status, del_flag, create_time) "
            + "values (?, ?, 't13_admin', '机构管理员', '0', '0', now())", ADMIN, T);
        jdbcTemplate.update("insert into focus_org_profile (id, tenant_id, org_name, org_type, init_status, del_flag, "
            + "create_time) values (9900716001, ?, '儿童端测试机构', '1', '1', '0', now())", T);

        insertChild(CHILD_A, "C-T13-A", "儿童端测试儿童A", "1", "1");
        insertChild(CHILD_B, "C-T13-B", "儿童端测试儿童B", "1", "1");
        insertChild(CHILD_C, "C-T13-C", "儿童端测试儿童C", "1", "1");
        insertChild(CHILD_D, "C-T13-D", "儿童端测试儿童D", "2", "1");
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (9900721001, ?, 'C-T13-X', '跨租户儿童', '1', '2018-01-01', '1', '1', '0', '1', '0', now())",
            OTHER);

        // 负责关系：A / C / D 归操作人；B 归其他老师；管理员不登记（R18 严格按负责关系）
        insertMember(9900717001L, CHILD_A, OPERATOR, "1");
        insertMember(9900717002L, CHILD_C, OPERATOR, "1");
        insertMember(9900717003L, CHILD_D, OPERATOR, "1");
        insertMember(9900717004L, CHILD_B, OTHER_USER, "1");

        // 同意：A/B/D 有效覆盖 bit1；C 已过期；D 儿童已结案
        insertConsent(9900718001L, "CT-T13-A", CHILD_A, 1, "1", 30);
        insertConsent(9900718002L, "CT-T13-B", CHILD_B, 1, "1", 30);
        insertConsent(9900718003L, "CT-T13-C", CHILD_C, 1, "1", -1);
        insertConsent(9900718004L, "CT-T13-D", CHILD_D, 1, "1", 30);

        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, "
            + "status, del_flag, create_time) values (9900715001, ?, 'T13-D1', '维度一', 1, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, "
            + "status, del_flag, create_time) values (9900715002, ?, 'T13-D2', '维度二', 2, '0', '0', now())", T);
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, "
            + "status, del_flag, create_time) values (9900715003, ?, 'T13-D3', '已停用维度', 3, '1', '0', now())", T);
        insertTask(TASK1, "T13-D1", "T13-D1-01", "维度一观察任务", "看一看图片里的小动物", 1, "0");
        insertTask(TASK2, "T13-D2", "T13-D2-01", "维度二观察任务", "听老师说完再选一选", 2, "0");
        insertTask(TASK3_DISABLED, "T13-D3", "T13-D3-01", "已停用任务", "不应出现在儿童端", 3, "1");

        LocalDate today = LocalDate.now();
        insertAssessment(ASSESS_RUNNING, T, "AS-T13-0001", CHILD_A, "1", "1", OPERATOR, today);
        insertAssessment(ASSESS_PENDING, T, "AS-T13-0002", CHILD_A, "2", "0", OPERATOR, today.plusDays(1));
        insertAssessment(ASSESS_REVIEW, T, "AS-T13-0003", CHILD_A, "3", "2", OPERATOR, today);
        insertAssessment(ASSESS_B, T, "AS-T13-0004", CHILD_B, "1", "1", OTHER_USER, today);
        insertAssessment(ASSESS_C, T, "AS-T13-0005", CHILD_C, "1", "1", OPERATOR, today);
        insertAssessment(ASSESS_D, T, "AS-T13-0006", CHILD_D, "1", "1", OPERATOR, today);
        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, "
                + "assessor_id, status, framework_version, data_source, del_flag, create_time) "
                + "values (?, ?, 'AS-T13-X', 9900721001, '1', ?, 1, '1', 'v1', '2', '0', now())",
            ASSESS_CROSS, OTHER, today);

        jdbcTemplate.update("insert into focus_assessment_item (id, tenant_id, assessment_id, dimension_code, task_id, "
                + "task_version, item_key, item_name, result_level, prompt_level, rounds, score, data_source, recorder_id, "
                + "record_time, create_time) values (?, ?, ?, 'T13-D1', ?, '1.0', 'T13-D1-01:001', "
                + "'教师观察项', '1', '0', 1, 100.00, '2', ?, now(), now())",
            ITEM_MANUAL, T, ASSESS_RUNNING, TASK1, OPERATOR);
        jdbcTemplate.update("insert into focus_assessment_item (id, tenant_id, assessment_id, dimension_code, task_id, "
                + "task_version, item_key, item_name, result_level, prompt_level, rounds, score, data_source, recorder_id, "
                + "record_time, create_time) values (?, ?, ?, 'T13-D2', ?, '1.0', ?, '维度二观察任务', "
                + "'2', '0', 1, 60.00, '2', ?, now(), now())",
            ITEM_CHILD, T, ASSESS_RUNNING, TASK2, "child:" + TASK2, OPERATOR);
    }

    private void insertChild(long id, String no, String name, String status, String consentStatus) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', '2018-01-01', ?, ?, '0', '1', '0', now())",
            id, T, no, name, status, consentStatus);
    }

    private void insertMember(long id, long childId, long userId, String isPrimary) {
        jdbcTemplate.update("insert into focus_child_member (id, tenant_id, child_id, user_id, member_role, is_primary, "
            + "del_flag, create_time) values (?, ?, ?, ?, '1', ?, '0', now())", id, T, childId, userId, isPrimary);
    }

    private void insertConsent(long id, String no, long childId, int scope, String status, int expireOffsetDays) {
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, "
                + "signer_name, sign_type, sign_time, expire_date, status, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', ?, '监护人', '1', now(), ?, ?, '0', now())",
            id, T, no, childId, scope, java.sql.Date.valueOf(LocalDate.now().plusDays(expireOffsetDays)), status);
    }

    private void insertTask(long id, String dimCode, String code, String name, String guide, int sort, String status) {
        jdbcTemplate.update("insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, "
                + "guide_text, result_options, score_rule, weight, level_code, sort_order, status, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, '1.0', ?, '1,2,3,4', 'LEVEL', 10.00, 'L1', ?, ?, '0', now())",
            id, T, dimCode, code, name, guide, sort, status);
    }

    private void insertAssessment(long id, String tenant, String no, long childId, String type, String status,
                                  long assessorId, LocalDate date) {
        jdbcTemplate.update("insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, "
                + "assessor_id, status, framework_version, data_source, del_flag, create_time) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, 'v1', '2', '0', now())",
            id, tenant, no, childId, type, java.sql.Date.valueOf(date), assessorId, status);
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

    private FocusChildAssessmentItemBo itemBo(long taskId, String level) {
        FocusChildAssessmentItemBo bo = new FocusChildAssessmentItemBo();
        bo.setTaskId(taskId);
        bo.setResultLevel(level);
        bo.setReactionMs(1500);
        bo.setRemark("儿童端验收");
        return bo;
    }

    private int childItemCount(long assessmentId, long taskId) {
        Integer n = jdbcTemplate.queryForObject("select count(*) from focus_assessment_item "
                + "where tenant_id = ? and assessment_id = ? and task_id = ? and item_key = ?",
            Integer.class, T, assessmentId, taskId, "child:" + taskId);
        return n == null ? 0 : n;
    }

    @Test
    @DisplayName("me：返回操作人、机构名、儿童端开关与 10 分钟空闲登出；母版租户关闭")
    void meReturnsOperatorAndSwitch() {
        FocusChildMeVo me = asUser(T, OPERATOR, false, () -> childApiService.me());
        assertNotNull(me);
        assertEquals(OPERATOR, me.getOperator().getUserId());
        assertEquals("儿童端老师", me.getOperator().getName());
        assertEquals(T, me.getOperator().getTenantId());
        assertEquals(T, me.getTenantId());
        assertEquals("儿童端测试机构", me.getTenantName());
        assertTrue(me.getChildEnabled());
        assertEquals(10, me.getIdleLogoutMinutes());

        FocusChildMeVo master = asUser(MASTER, OPERATOR, true, () -> childApiService.me());
        assertFalse(master.getChildEnabled());
        ServiceException ex = assertThrows(ServiceException.class,
            () -> asUser(MASTER, OPERATOR, true, () -> childApiService.tasks()));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("tasks：仅返回负责儿童且在训、同意有效、状态 0/1 的评估任务")
    void tasksOnlyResponsibleRunningAndConsented() {
        FocusChildTasksVo vo = asUser(T, OPERATOR, false, () -> childApiService.tasks());
        assertEquals(OPERATOR, vo.getOperator().getUserId());
        assertEquals("儿童端老师", vo.getOperator().getName());
        List<Long> ids = vo.getTasks().stream().map(t -> t.getId()).toList();
        assertEquals(List.of(ASSESS_RUNNING, ASSESS_PENDING), ids);
        assertEquals(2, vo.getTasks().size());
        assertEquals("assess", vo.getTasks().get(0).getTaskType());
        assertEquals("儿童端测试儿童A", vo.getTasks().get(0).getChildName());
        assertEquals("基线评估", vo.getTasks().get(0).getTitle());
        assertEquals("1", vo.getTasks().get(0).getStatus());
        assertEquals(15, vo.getTasks().get(0).getMinutes());
        assertEquals("阶段评估", vo.getTasks().get(1).getTitle());
        assertEquals("0", vo.getTasks().get(1).getStatus());

        // 其他老师只看到 B 的评估；管理员未登记负责关系时也看不到任何任务（R18）
        FocusChildTasksVo other = asUser(T, OTHER_USER, false, () -> childApiService.tasks());
        assertEquals(List.of(ASSESS_B), other.getTasks().stream().map(t -> t.getId()).toList());
        FocusChildTasksVo admin = asUser(T, ADMIN, true, () -> childApiService.tasks());
        assertTrue(admin.getTasks().isEmpty());
        // 跨租户不串数据
        FocusChildTasksVo cross = asUser(OTHER, OPERATOR, false, () -> childApiService.tasks());
        assertTrue(cross.getTasks().isEmpty());
    }

    @Test
    @DisplayName("assess：只输出生效任务与已有记录，不输出停用任务、得分与分级")
    void detailOnlyActiveTasksAndRecords() {
        FocusChildAssessDetailVo vo = asUser(T, OPERATOR, false, () -> childApiService.assessDetail(ASSESS_RUNNING));
        assertEquals(ASSESS_RUNNING, vo.getId());
        assertEquals("AS-T13-0001", vo.getAssessmentNo());
        assertEquals(CHILD_A, vo.getChildId());
        assertEquals("儿童端测试儿童A", vo.getChildName());
        assertEquals("基线评估", vo.getTitle());
        assertEquals("1", vo.getStatus());
        assertEquals(15, vo.getMinutes());
        assertEquals(2, vo.getTotalTasks());
        assertEquals(2, vo.getRecordedTasks());
        assertEquals(List.of(TASK1, TASK2), vo.getTasks().stream().map(t -> t.getTaskId()).toList());
        assertEquals("维度一", vo.getTasks().get(0).getDimensionName());
        assertEquals("看一看图片里的小动物", vo.getTasks().get(0).getGuideText());
        assertEquals("1,2,3,4", vo.getTasks().get(0).getResultOptions());
        assertEquals(2, vo.getRecords().size());
        assertEquals("T13-D1-01:001", vo.getRecords().get(0).getItemKey());
        assertEquals("child:" + TASK2, vo.getRecords().get(1).getItemKey());

        // 待开始（status=0）可查看，但不可写
        FocusChildAssessDetailVo pending = asUser(T, OPERATOR, false, () -> childApiService.assessDetail(ASSESS_PENDING));
        assertEquals("0", pending.getStatus());
        assertEquals(2, pending.getTotalTasks());
        assertEquals(0, pending.getRecordedTasks());
    }

    @Test
    @DisplayName("R18 越权：非负责儿童 40303、管理员未登记负责关系 40303、完成 40904、无同意 40301、跨租户 404")
    void detailAccessRules() {
        ServiceException notMember = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.assessDetail(ASSESS_B)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), notMember.getCode());

        ServiceException adminNotMember = assertThrows(ServiceException.class,
            () -> asUser(T, ADMIN, true, () -> childApiService.assessDetail(ASSESS_RUNNING)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), adminNotMember.getCode());

        ServiceException otherUser = assertThrows(ServiceException.class,
            () -> asUser(T, OTHER_USER, false, () -> childApiService.assessDetail(ASSESS_RUNNING)));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), otherUser.getCode());

        ServiceException completed = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.assessDetail(ASSESS_REVIEW)));
        assertEquals(40904, completed.getCode());

        ServiceException noConsent = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.assessDetail(ASSESS_C)));
        assertEquals(FocusErrorCode.CONSENT_REQUIRED.getCode(), noConsent.getCode());

        ServiceException closedChild = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.assessDetail(ASSESS_D)));
        assertEquals(40904, closedChild.getCode());

        ServiceException cross = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.assessDetail(ASSESS_CROSS)));
        assertEquals(404, cross.getCode());

        ServiceException missing = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.assessDetail(9999999999L)));
        assertEquals(404, missing.getCode());

        Integer denied = jdbcTemplate.queryForObject("select count(*) from focus_audit_log "
            + "where tenant_id = ? and action = 'scope_denied' and result = '0'", Integer.class, T);
        assertTrue(denied != null && denied >= 2, "越权访问应写 scope_denied 审计");
    }

    @Test
    @DisplayName("recordItem：固定 child:{taskId} 覆盖写入，来源=2，回填记录与进度")
    void recordItemCreatesAndOverwrites() {
        FocusAssessmentItemVo first = asUser(T, OPERATOR, false,
            () -> childApiService.recordItem(ASSESS_RUNNING, itemBo(TASK1, "3")));
        assertEquals("child:" + TASK1, first.getItemKey());
        assertEquals(TASK1, first.getTaskId());
        assertEquals("3", first.getResultLevel());
        assertEquals("0", first.getPromptLevel());
        assertEquals(1, first.getRounds());
        assertEquals("2", first.getDataSource());
        assertEquals(OPERATOR, first.getRecorderId());
        assertEquals("维度一观察任务", first.getItemName());
        assertEquals("儿童端验收", first.getRemark());
        assertEquals(1, childItemCount(ASSESS_RUNNING, TASK1));

        FocusChildAssessDetailVo afterFirst = asUser(T, OPERATOR, false,
            () -> childApiService.assessDetail(ASSESS_RUNNING));
        assertEquals(2, afterFirst.getRecordedTasks());
        assertEquals(3, afterFirst.getRecords().size());

        FocusAssessmentItemVo second = asUser(T, OPERATOR, false,
            () -> childApiService.recordItem(ASSESS_RUNNING, itemBo(TASK1, "1")));
        assertEquals(first.getId(), second.getId(), "同任务再次记录应覆盖同一条 itemKey");
        assertEquals("1", second.getResultLevel());
        assertEquals(1, childItemCount(ASSESS_RUNNING, TASK1));

        // 记录新任务：task2 覆盖已有 child 项
        FocusAssessmentItemVo third = asUser(T, OPERATOR, false,
            () -> childApiService.recordItem(ASSESS_RUNNING, itemBo(TASK2, "2")));
        assertEquals(ITEM_CHILD, third.getId());
        assertEquals("2", third.getResultLevel());
        assertEquals(1, childItemCount(ASSESS_RUNNING, TASK2));
    }

    @Test
    @DisplayName("recordItem 拦截：待开始/已完成 40904、停用任务 400、非负责 40303、无同意 40301、任务不存在 404")
    void recordItemRejectsInvalid() {
        ServiceException pending = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.recordItem(ASSESS_PENDING, itemBo(TASK1, "1"))));
        assertEquals(40904, pending.getCode());

        ServiceException review = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.recordItem(ASSESS_REVIEW, itemBo(TASK1, "1"))));
        assertEquals(40904, review.getCode());

        ServiceException disabled = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.recordItem(ASSESS_RUNNING, itemBo(TASK3_DISABLED, "1"))));
        assertEquals(400, disabled.getCode());

        ServiceException notMember = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.recordItem(ASSESS_B, itemBo(TASK1, "1"))));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), notMember.getCode());

        ServiceException adminNotMember = assertThrows(ServiceException.class,
            () -> asUser(T, ADMIN, true, () -> childApiService.recordItem(ASSESS_RUNNING, itemBo(TASK1, "1"))));
        assertEquals(FocusErrorCode.CHILD_SCOPE_DENIED.getCode(), adminNotMember.getCode());

        ServiceException noConsent = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.recordItem(ASSESS_C, itemBo(TASK1, "1"))));
        assertEquals(FocusErrorCode.CONSENT_REQUIRED.getCode(), noConsent.getCode());

        ServiceException closedChild = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.recordItem(ASSESS_D, itemBo(TASK1, "1"))));
        assertEquals(40904, closedChild.getCode());

        ServiceException missingTask = assertThrows(ServiceException.class,
            () -> asUser(T, OPERATOR, false, () -> childApiService.recordItem(ASSESS_RUNNING, itemBo(9999999999L, "1"))));
        assertEquals(404, missingTask.getCode());

        assertNull(jdbcTemplate.query("select id from focus_assessment_item where item_key = ? and task_id = ?",
                rs -> rs.next() ? rs.getLong(1) : null, "child:" + TASK3_DISABLED, TASK3_DISABLED));
    }
}

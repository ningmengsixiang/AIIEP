package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.focus.domain.bo.FocusHomeTaskCheckinBo;
import org.dromara.focus.domain.bo.FocusHomeTaskMessageBo;
import org.dromara.focus.domain.bo.FocusSupervisionApplyBo;
import org.dromara.focus.domain.bo.FocusSupervisionCancelBo;
import org.dromara.focus.domain.service.GlobalIndexMatchService;
import org.dromara.focus.domain.vo.FocusHomeTaskCommentVo;
import org.dromara.focus.domain.vo.FocusHomeTaskVo;
import org.dromara.focus.domain.vo.FocusSupervisionAppointmentVo;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T32 家庭任务：家长端任务/打卡/点评留言、超期补卡、定时过期关闭与督导预约。
 */
@Tag("dev")
@SpringBootTest(properties = {
    "snail-job.enabled=false",
    "captcha.enable=false",
    "focus.parent.sms.expose-code=true"
})
@DisplayName("家庭任务打卡与督导预约")
class HomeTaskServiceTest {

    private static final String T = "990050";
    private static final long CHILD_A = 9900500001L;
    private static final long CHILD_B = 9900500002L;
    private static final long CHILD_C = 9900500003L;
    private static final long CONSENT_A = 9900500101L;
    private static final long CONSENT_B = 9900500102L;
    private static final long TASK_BASE = 9900501000L;
    private static final long APPT_BASE = 9900502000L;
    private static final long ISSUER = 2134512509225283586L;
    private static final String PHONE = "13900005001";
    private static final String SMS_PREFIX = "focus:parent:sms:";

    @Autowired
    private IFocusHomeTaskService homeTaskService;
    @Autowired
    private IFocusParentAppService parentAppService;
    @Autowired
    private GlobalIndexMatchService matchService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long guardianId;
    private int seq;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, '000000') and (action like 'task_%' or action like 'supervision_%')", T);
        jdbcTemplate.update("delete from focus_home_task_checkin where task_id in (select id from focus_home_task where tenant_id = ?)", T);
        jdbcTemplate.update("delete from focus_home_task_comment where task_id in (select id from focus_home_task where tenant_id = ?)", T);
        jdbcTemplate.update("delete from focus_supervision_appointment where child_id in (?, ?, ?)", CHILD_A, CHILD_B, CHILD_C);
        jdbcTemplate.update("delete from focus_home_task where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_consent_record where id in (?, ?)", CONSENT_A, CONSENT_B);
        jdbcTemplate.update("delete from focus_family_binding where child_id in (?, ?, ?)", CHILD_A, CHILD_B, CHILD_C);
        jdbcTemplate.update("delete from focus_family_guardian where phone_hash = ?", matchService.phoneHash(PHONE));
        jdbcTemplate.update("delete from focus_child where id in (?, ?, ?)", CHILD_A, CHILD_B, CHILD_C);
        RedisUtils.deleteObject(SMS_PREFIX + "limit:" + PHONE);
        RedisUtils.deleteObject(SMS_PREFIX + "code:" + PHONE);
    }

    private void seedBaseData() {
        for (long[] c : new long[][]{{CHILD_A, 1}, {CHILD_B, 1}, {CHILD_C, 0}}) {
            long id = c[0];
            jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', '2018-06-01', '1', '1', '0', '1', '0', now())",
                id, T, "C-9905-" + (id - CHILD_A + 1), "家庭任务测试儿童" + (id - CHILD_A + 1));
            if (c[1] == 1) {
                jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, scope, version_no, signer_name, signer_relation, sign_type, sign_time, expire_date, status, del_flag, create_time) "
                        + "values (?, ?, ?, ?, '1', 577, 'v2.0-2026-12', '测试家长', '父亲', '1', now(), '2027-06-30', '1', '0', now())",
                    id == CHILD_A ? CONSENT_A : CONSENT_B, T, "CS-9905-" + id, id);
            }
        }
        org.dromara.focus.domain.bo.FocusParentSendCodeBo send = new org.dromara.focus.domain.bo.FocusParentSendCodeBo();
        send.setPhone(PHONE);
        Map<String, Object> sent = parentAppService.sendCode(send);
        org.dromara.focus.domain.bo.FocusParentLoginBo login = new org.dromara.focus.domain.bo.FocusParentLoginBo();
        login.setPhone(PHONE);
        login.setCode((String) sent.get("devCode"));
        guardianId = parentAppService.login(login).getGuardianId();
        assertTrue(guardianId > 0);
        for (long childId : new long[]{CHILD_A, CHILD_B}) {
            jdbcTemplate.update("insert into focus_family_binding (id, tenant_id, guardian_id, child_id, bind_source, is_primary, status, bind_at, del_flag, create_time) "
                    + "values (?, ?, ?, ?, '1', '1', '1', now(), '0', now())",
                990050300000000L + childId % 1000, T, guardianId, childId);
        }
    }

    private long seedTask(long childId, LocalDate dueDate, String status, String title) {
        long id = TASK_BASE + (++seq) * 10L;
        jdbcTemplate.update("insert into focus_home_task (id, tenant_id, task_no, child_id, issuer_id, source_type, title, description, frequency, suggest_duration_min, due_date, checkin_require, status, data_source, del_flag, create_time, update_time) "
                + "values (?, ?, ?, ?, ?, '1', ?, '家庭任务测试说明', '每日 1 次', 10, ?, '完成后请打卡', ?, '6', '0', now(), now())",
            id, T, "HT-9905-" + seq, childId, ISSUER, title, dueDate, status);
        return id;
    }

    private FocusHomeTaskCheckinBo checkinBo(String completion, String text) {
        FocusHomeTaskCheckinBo bo = new FocusHomeTaskCheckinBo();
        bo.setCompletion(completion);
        bo.setContentText(text);
        return bo;
    }

    private static ServiceException expectServiceException(Runnable action) {
        return assertThrows(ServiceException.class, action::run);
    }

    @Test
    @DisplayName("家长任务列表/统计/儿童筛选与脱敏")
    void parentTasksTabsCountsAndScope() {
        seedBaseData();
        LocalDate today = LocalDate.now();
        long p1 = seedTask(CHILD_A, today, "0", "今日待打卡");
        long p2 = seedTask(CHILD_A, today.minusDays(1), "0", "昨日超期待补卡");
        long p3 = seedTask(CHILD_A, today, "2", "今日已点评");
        long p4 = seedTask(CHILD_A, today, "1", "今日待点评");
        seedTask(CHILD_B, today, "0", "B儿童今日待打卡");

        Map<String, Object> todayTab = homeTaskService.parentTasks(guardianId, "today", null, null);
        assertEquals("today", todayTab.get("tab"));
        assertEquals(5, ((Number) todayTab.get("total")).intValue());
        @SuppressWarnings("unchecked")
        Map<String, Integer> counts = (Map<String, Integer>) todayTab.get("counts");
        assertEquals(5, counts.get("today"));
        assertEquals(3, counts.get("pending"));
        assertEquals(2, counts.get("done"));
        assertEquals(5, counts.get("all"));

        Map<String, Object> pendingTab = homeTaskService.parentTasks(guardianId, "pending", null, null);
        assertEquals(3, ((Number) pendingTab.get("total")).intValue());
        @SuppressWarnings("unchecked")
        List<FocusHomeTaskVo> pendingList = (List<FocusHomeTaskVo>) pendingTab.get("list");
        assertTrue(pendingList.stream().allMatch(v -> "0".equals(v.getStatus()) || "3".equals(v.getStatus())));

        Map<String, Object> doneTab = homeTaskService.parentTasks(guardianId, "done", null, null);
        assertEquals(2, ((Number) doneTab.get("total")).intValue());

        Map<String, Object> childATab = homeTaskService.parentTasks(guardianId, "all", null, CHILD_A);
        assertEquals(4, ((Number) childATab.get("total")).intValue());
        @SuppressWarnings("unchecked")
        List<FocusHomeTaskVo> childAList = (List<FocusHomeTaskVo>) childATab.get("list");
        assertTrue(childAList.stream().allMatch(v -> CHILD_A == v.getChildId()));

        ServiceException denied = expectServiceException(() -> homeTaskService.parentTasks(guardianId, "all", null, CHILD_C));
        assertEquals(40303, denied.getCode());

        FocusHomeTaskVo detail = homeTaskService.parentTaskDetail(guardianId, p2);
        assertEquals("3", detail.getStatus());
        assertEquals("已过期", detail.getStatusLabel());
        assertTrue(Boolean.TRUE.equals(detail.getCanCheckin()));
        assertTrue(Boolean.TRUE.equals(detail.getLateWindow()));
        assertNotNull(detail.getChildNameMask());
        assertTrue(detail.getChildNameMask().contains("*"));

        FocusHomeTaskVo detail1 = homeTaskService.parentTaskDetail(guardianId, p1);
        assertEquals("待打卡", detail1.getStatusLabel());
        assertNotNull(detail1.getChildNameMask());
        assertNotNull(homeTaskService.parentTaskDetail(guardianId, p3));
        assertNotNull(homeTaskService.parentTaskDetail(guardianId, p4));
    }

    @Test
    @DisplayName("打卡→待点评→点评→家长追加留言全流程与状态约束")
    void checkinCommentAndMessageFlow() {
        seedBaseData();
        long taskId = seedTask(CHILD_A, LocalDate.now(), "0", "打卡流程任务");

        FocusHomeTaskVo before = homeTaskService.parentTaskDetail(guardianId, taskId);
        assertTrue(Boolean.TRUE.equals(before.getCanCheckin()));
        assertFalse(Boolean.TRUE.equals(before.getHasCheckin()));

        ServiceException badCompletion = expectServiceException(() ->
            homeTaskService.parentCheckin(guardianId, taskId, checkinBo("9", "非法完成度")));
        assertNotNull(badCompletion.getMessage());
        ServiceException emptyContent = expectServiceException(() ->
            homeTaskService.parentCheckin(guardianId, taskId, checkinBo("1", "  ")));
        assertTrue(emptyContent.getMessage().contains("请填写打卡文字"));

        FocusHomeTaskVo checked = homeTaskService.parentCheckin(guardianId, taskId,
            checkinBo("2", "完成约 4 分钟，注意力较集中"));
        assertEquals("1", checked.getStatus());
        assertEquals("待点评", checked.getStatusLabel());
        assertTrue(Boolean.TRUE.equals(checked.getHasCheckin()));
        assertEquals("2", checked.getCompletion());
        assertEquals("部分完成", checked.getCompletionLabel());
        assertEquals(1, checked.getCheckins().size());
        assertFalse(checked.getCheckins().get(0).getLateFlag().equals("1"));
        Integer auditCount = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'parent' and action = 'task_checkin' and obj_id = ?",
            Integer.class, T, String.valueOf(taskId));
        assertEquals(1, auditCount);

        ServiceException dup = expectServiceException(() ->
            homeTaskService.parentCheckin(guardianId, taskId, checkinBo("1", "重复打卡")));
        assertEquals(40904, dup.getCode());
        assertTrue(dup.getMessage().contains("不能重复提交"));

        FocusHomeTaskMessageBo msg = new FocusHomeTaskMessageBo();
        msg.setContent("点评前留言");
        ServiceException msgTooEarly = expectServiceException(() ->
            homeTaskService.parentMessage(guardianId, taskId, msg));
        assertEquals(40904, msgTooEarly.getCode());

        // 模拟治疗师点评完成（管理端写 comment 并将任务置为已点评）
        Long checkinId = jdbcTemplate.queryForObject(
            "select id from focus_home_task_checkin where task_id = ? order by id desc limit 1", Long.class, taskId);
        jdbcTemplate.update("insert into focus_home_task_comment (id, tenant_id, task_id, checkin_id, author_id, content, del_flag, create_time) "
            + "values (?, ?, ?, ?, ?, '治疗师点评：观察细致，继续记录。', '0', now())",
            TASK_BASE + 9001, T, taskId, checkinId, ISSUER);
        jdbcTemplate.update("update focus_home_task set status = '2' where id = ?", taskId);

        FocusHomeTaskVo afterComment = homeTaskService.parentTaskDetail(guardianId, taskId);
        assertEquals("2", afterComment.getStatus());
        assertFalse(Boolean.TRUE.equals(afterComment.getCanCheckin()));
        assertTrue(afterComment.getComments().stream().anyMatch(c -> "therapist".equals(c.getAuthorType())));

        FocusHomeTaskMessageBo msg2 = new FocusHomeTaskMessageBo();
        msg2.setContent("家长追加留言：谢谢老师，今晚继续练习。");
        FocusHomeTaskVo messaged = homeTaskService.parentMessage(guardianId, taskId, msg2);
        assertEquals(2, messaged.getComments().size());
        FocusHomeTaskCommentVo parentComment = messaged.getComments().stream()
            .filter(c -> "parent".equals(c.getAuthorType())).findFirst().orElse(null);
        assertNotNull(parentComment);
        assertEquals(-guardianId, parentComment.getAuthorId());
        assertTrue(parentComment.getContent().contains("谢谢老师"));
        Integer negRows = jdbcTemplate.queryForObject(
            "select count(*) from focus_home_task_comment where task_id = ? and author_id = ?",
            Integer.class, taskId, -guardianId);
        assertEquals(1, negRows);

        FocusHomeTaskMessageBo blank = new FocusHomeTaskMessageBo();
        blank.setContent("   ");
        ServiceException blankMsg = expectServiceException(() ->
            homeTaskService.parentMessage(guardianId, taskId, blank));
        assertNotNull(blankMsg.getMessage());

        ServiceException editAfterComment = expectServiceException(() ->
            homeTaskService.parentCheckin(guardianId, taskId, checkinBo("1", "已点评后改打卡")));
        assertEquals(40904, editAfterComment.getCode());
        assertTrue(editAfterComment.getMessage().contains("已点评"));
        assertTrue(editAfterComment.getMessage().contains("追加留言"));

        // 待点评任务可被关闭，关闭后不能在打卡 / 留言
        long closedTask = seedTask(CHILD_A, LocalDate.now(), "1", "待点评待关闭任务");
        jdbcTemplate.update("update focus_home_task set status = '4' where id = ?", closedTask);
        ServiceException closedCheckin = expectServiceException(() ->
            homeTaskService.parentCheckin(guardianId, closedTask, checkinBo("1", "关闭后打卡")));
        assertEquals(40904, closedCheckin.getCode());
        assertTrue(closedCheckin.getMessage().contains("已关闭"));
    }

    @Test
    @DisplayName("过期任务：48 小时内补卡标补卡，超过 48 小时自动关闭")
    void lateCheckinWindowAndAutoCloseOnCheckin() {
        seedBaseData();
        LocalDate today = LocalDate.now();
        long overdue = seedTask(CHILD_A, today.minusDays(1), "0", "昨日超期任务");
        long tooLate = seedTask(CHILD_A, today.minusDays(3), "0", "超 48 小时任务");

        FocusHomeTaskVo overdueVo = homeTaskService.parentTaskDetail(guardianId, overdue);
        assertEquals("3", overdueVo.getStatus());
        assertEquals("已过期", overdueVo.getStatusLabel());
        assertTrue(Boolean.TRUE.equals(overdueVo.getCanCheckin()));
        assertTrue(Boolean.TRUE.equals(overdueVo.getLateWindow()));

        FocusHomeTaskVo lateChecked = homeTaskService.parentCheckin(guardianId, overdue, checkinBo("1", "超期补卡完成"));
        assertEquals("1", lateChecked.getStatus());
        assertTrue(Boolean.TRUE.equals(lateChecked.getIsLate()));
        assertTrue(Boolean.TRUE.equals(lateChecked.getLateFlag()));
        assertEquals("1", lateChecked.getCheckins().get(0).getLateFlag());
        assertEquals("1", lateChecked.getCheckins().get(0).getIsLate());
        Map<String, Object> checkinRow = jdbcTemplate.queryForMap(
            "select is_late, late_flag, completion, audit_remark from focus_home_task_checkin where task_id = ?", overdue);
        assertEquals("1", checkinRow.get("is_late"));
        assertEquals("1", checkinRow.get("late_flag"));
        assertEquals("1", checkinRow.get("completion"));
        assertEquals(1, jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'parent' and action = 'task_checkin' and obj_id = ? and reason = '超期48小时内补卡'",
            Integer.class, T, String.valueOf(overdue)));

        FocusHomeTaskVo tooLateVo = homeTaskService.parentTaskDetail(guardianId, tooLate);
        assertEquals("4", tooLateVo.getStatus());
        assertFalse(Boolean.TRUE.equals(tooLateVo.getCanCheckin()));
        ServiceException err = expectServiceException(() ->
            homeTaskService.parentCheckin(guardianId, tooLate, checkinBo("1", "超过 48 小时")));
        assertEquals(40904, err.getCode());
        assertTrue(err.getMessage().contains("48"));
        assertEquals("4", jdbcTemplate.queryForObject(
            "select status from focus_home_task where id = ?", String.class, tooLate));
    }

    @Test
    @DisplayName("定时任务：到期无打卡 0→3，超 48h 0/3→4，幂等")
    void expireOverdueJobTransitions() {
        seedBaseData();
        LocalDate today = LocalDate.now();
        long within = seedTask(CHILD_A, today.minusDays(1), "0", "到期未打卡任务");
        long overA = seedTask(CHILD_A, today.minusDays(3), "0", "超48h待打卡任务");
        long overB = seedTask(CHILD_A, today.minusDays(3), "3", "超48h已过期任务");
        long todayTask = seedTask(CHILD_A, today, "0", "今日正常任务");

        int changed = homeTaskService.expireOverdue();
        assertTrue(changed >= 3, "changed=" + changed);
        assertEquals("3", jdbcTemplate.queryForObject("select status from focus_home_task where id = ?", String.class, within));
        assertEquals("4", jdbcTemplate.queryForObject("select status from focus_home_task where id = ?", String.class, overA));
        assertEquals("4", jdbcTemplate.queryForObject("select status from focus_home_task where id = ?", String.class, overB));
        assertEquals("0", jdbcTemplate.queryForObject("select status from focus_home_task where id = ?", String.class, todayTask));
        assertEquals(1, jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and action = 'task_expire' and obj_id = ?",
            Integer.class, T, String.valueOf(within)));
        assertTrue(jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and action = 'task_auto_close' and obj_id in (?, ?)",
            Integer.class, T, String.valueOf(overA), String.valueOf(overB)) >= 2);

        // 幂等：再次执行不重复变更
        homeTaskService.expireOverdue();
        assertEquals("3", jdbcTemplate.queryForObject("select status from focus_home_task where id = ?", String.class, within));
        assertEquals("4", jdbcTemplate.queryForObject("select status from focus_home_task where id = ?", String.class, overA));
        assertEquals("4", jdbcTemplate.queryForObject("select status from focus_home_task where id = ?", String.class, overB));
        assertEquals("0", jdbcTemplate.queryForObject("select status from focus_home_task where id = ?", String.class, todayTask));
        assertEquals(1, jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and action = 'task_expire' and obj_id = ?",
            Integer.class, T, String.valueOf(within)));
    }

    @Test
    @DisplayName("远程督导预约：发起、取消与同意 scope 校验")
    void supervisionApplyCancelAndConsentScope() {
        seedBaseData();
        long taskId = seedTask(CHILD_A, LocalDate.now(), "0", "督导关联任务");

        FocusSupervisionApplyBo apply = new FocusSupervisionApplyBo();
        apply.setPreferSlots(List.of("2026-12-24 上午", "2026-12-24 下午", "2026-12-25 晚间"));
        apply.setQuestionDesc("孩子在家练习容易分心，想请教如何拆分练习。");
        FocusSupervisionAppointmentVo appt = homeTaskService.parentSupervisionApply(guardianId, taskId, apply);
        assertNotNull(appt.getId());
        assertEquals("0", appt.getStatus());
        assertEquals("待确认", appt.getStatusLabel());
        assertEquals(3, appt.getPreferSlots().size());
        assertEquals("孩子在家练习容易分心，想请教如何拆分练习。", appt.getQuestionDesc());

        List<FocusSupervisionAppointmentVo> mine = homeTaskService.parentSupervisions(guardianId, CHILD_A);
        assertTrue(mine.stream().anyMatch(a -> a.getId().equals(appt.getId())));
        ServiceException scopeErr = expectServiceException(() -> homeTaskService.parentSupervisions(guardianId, CHILD_C));
        assertEquals(40303, scopeErr.getCode());

        FocusSupervisionCancelBo cancel = new FocusSupervisionCancelBo();
        cancel.setReason("家长临时有事");
        FocusSupervisionAppointmentVo canceled = homeTaskService.parentCancelSupervision(guardianId, appt.getId(), cancel);
        assertEquals("3", canceled.getStatus());
        assertEquals("已取消", canceled.getStatusLabel());
        assertEquals("家长临时有事", canceled.getCancelReason());
        ServiceException again = expectServiceException(() -> homeTaskService.parentCancelSupervision(guardianId, appt.getId(), cancel));
        assertEquals(40904, again.getCode());

        FocusSupervisionCancelBo blank = new FocusSupervisionCancelBo();
        blank.setReason("  ");
        ServiceException blankReason = expectServiceException(() -> homeTaskService.parentCancelSupervision(guardianId, appt.getId(), blank));
        assertTrue(blankReason.getMessage().contains("取消原因"));

        // 已确认的督导也允许家长取消
        FocusSupervisionAppointmentVo appt2 = homeTaskService.parentSupervisionApply(guardianId, taskId, apply);
        jdbcTemplate.update("update focus_supervision_appointment set status = '1', way = '2', confirm_time = now(), therapist_id = ? where id = ?",
            ISSUER, appt2.getId());
        FocusSupervisionAppointmentVo canceled2 = homeTaskService.parentCancelSupervision(guardianId, appt2.getId(), cancel);
        assertEquals("3", canceled2.getStatus());

        // 未勾选家庭任务 / 督导同意 scope：打卡与督导预约均被拒绝 40302
        jdbcTemplate.update("update focus_consent_record set scope = 1 where id = ?", CONSENT_A);
        ServiceException ckErr = expectServiceException(() ->
            homeTaskService.parentCheckin(guardianId, taskId, checkinBo("1", "无同意打卡")));
        assertEquals(40302, ckErr.getCode());
        ServiceException supErr = expectServiceException(() -> homeTaskService.parentSupervisionApply(guardianId, taskId, apply));
        assertEquals(40302, supErr.getCode());
        jdbcTemplate.update("update focus_consent_record set scope = 577 where id = ?", CONSENT_A);

        // 授权恢复后同一任务可以正常打卡
        FocusHomeTaskVo ok = homeTaskService.parentCheckin(guardianId, taskId, checkinBo("1", "恢复同意后打卡"));
        assertEquals("1", ok.getStatus());
        assertEquals(0, jdbcTemplate.queryForObject(
            "select count(*) from focus_supervision_appointment where child_id in (?, ?) and question_desc like '%无同意督导%'",
            Integer.class, CHILD_A, CHILD_B));
    }
}
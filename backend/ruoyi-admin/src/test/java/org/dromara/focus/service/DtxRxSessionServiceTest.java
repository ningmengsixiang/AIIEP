package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockStatic;

/** T39 数字疗法处方与场次：同意/短期目标校验、状态流转、配对码 token、幂等与时长截断。 */
@Tag("dev")
@SpringBootTest(properties = {"snail-job.enabled=false", "captcha.enable=false"})
@DisplayName("数字疗法处方与场次")
class DtxRxSessionServiceTest {
    private static final String T = "919652";
    private static final long USER = 9900390001L;
    private static final String CHILD = "2135920000000000101";
    private static final String CHILD_NO_CONSENT = "2135920000000000701";
    private static final String PLAN = "2135920000000000952";
    private static final String SHORT_GOAL = "2135920000000000954";
    private static final String LONG_GOAL = "2135920000000000953";
    private static final String SCENE1 = "2000000000000000601";
    private static final String SCENE2 = "2000000000000000602";

    @Autowired private IFocusDtxRxService rxService;
    @Autowired private IFocusDtxSessionService sessionService;
    @Autowired private JdbcTemplate jdbc;

    private final List<String> createdRxNos = new ArrayList<>();

    @BeforeEach void ensureConsent() {
        TenantHelper.dynamic(T, () -> {
            jdbc.update("insert ignore into focus_consent_record (id,tenant_id,consent_no,child_id,consent_type,scope,version_no,signer_name,signer_relation,sign_type,sign_time,expire_date,status,del_flag,create_time) "
                + "values (2135920000000000899,?,'CONS-T39-DTX',?,'1',32,'v2.0','T39测试监护人','母亲','1',now(),'2027-12-31','1','0',now())", T, CHILD);
            jdbc.update("update focus_consent_record set status='1', scope=32, del_flag='0', expire_date='2027-12-31' where id=2135920000000000899");
            return null;
        });
    }

    @AfterEach void cleanup() {
        TenantHelper.dynamic(T, () -> {
            for (String rxNo : createdRxNos) {
                List<Long> ids = jdbc.queryForList("select id from focus_dtx_prescription where tenant_id = ? and rx_no = ?", Long.class, T, rxNo);
                for (Long id : ids) {
                    jdbc.update("delete from focus_dtx_rx_scene where tenant_id = ? and rx_id = ?", T, id);
                    jdbc.update("delete from focus_dtx_session where tenant_id = ? and rx_id = ?", T, id);
                    jdbc.update("delete from focus_dtx_prescription where id = ?", id);
                }
                jdbc.update("delete from focus_audit_log where tenant_id = ? and module = 'dtx' and obj_name = ?", T, rxNo);
            }
            jdbc.update("delete from focus_audit_log where tenant_id = ? and module = 'dtx' and action = 'safety_event' and reason like '安全词触发：T39单测%'", T);
            return null;
        });
    }

    private <R> R as(long userId, Supplier<R> action) {
        return TenantHelper.dynamic(T, () -> {
            try (MockedStatic<LoginHelper> mocked = mockStatic(LoginHelper.class)) {
                mocked.when(LoginHelper::getUserId).thenReturn(userId);
                mocked.when(LoginHelper::getTenantId).thenReturn(T);
                mocked.when(LoginHelper::isSuperAdmin).thenReturn(false);
                mocked.when(LoginHelper::isTenantAdmin).thenReturn(true);
                mocked.when(LoginHelper::getLoginUser).thenReturn(null);
                return action.get();
            }
        });
    }

    private Map<String, Object> body(String childId, Object planId, List<String> goalIds, String scene1) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("childId", childId);
        b.put("iepPlanId", planId);
        b.put("goalIds", goalIds);
        b.put("frequencyPerWeek", 3);
        b.put("durationLimitMin", 15);
        b.put("cycleStart", "2026-12-23");
        b.put("cycleEnd", "2027-01-20");
        b.put("scenes", List.of(Map.of("sceneId", scene1, "targetGoalId", SHORT_GOAL, "sortOrder", 1, "paramsJson", Map.of("difficulty", "adaptive")),
            Map.of("sceneId", SCENE2, "targetGoalId", SHORT_GOAL, "sortOrder", 2)));
        return b;
    }

    private ServiceException expect(Runnable r) {
        return assertThrows(ServiceException.class, r::run);
    }

    @Test
    @DisplayName("未签 bit32 同意拒绝、仅短期目标、时长≤30、周期≤90天")
    void createValidation() {
        ServiceException consent = expect(() -> as(USER, () -> rxService.create(body(CHILD_NO_CONSENT, PLAN, List.of(SHORT_GOAL), SCENE1))));
        assertEquals(40303, consent.getCode());

        ServiceException longGoal = expect(() -> as(USER, () -> rxService.create(body(CHILD, PLAN, List.of(LONG_GOAL), SCENE1))));
        assertEquals(400, longGoal.getCode());
        assertTrue(longGoal.getMessage().contains("短期目标"));

        Map<String, Object> overDuration = body(CHILD, PLAN, List.of(SHORT_GOAL), SCENE1);
        overDuration.put("durationLimitMin", 31);
        ServiceException dur = expect(() -> as(USER, () -> rxService.create(overDuration)));
        assertEquals(400, dur.getCode());
        assertTrue(dur.getMessage().contains("30"));

        Map<String, Object> longCycle = body(CHILD, PLAN, List.of(SHORT_GOAL), SCENE1);
        longCycle.put("cycleStart", "2026-12-01");
        longCycle.put("cycleEnd", "2027-05-01");
        ServiceException cyc = expect(() -> as(USER, () -> rxService.create(longCycle)));
        assertEquals(400, cyc.getCode());
        assertTrue(cyc.getMessage().contains("90"));
    }

    @Test
    @DisplayName("草稿编辑→开始执行→重复开始拒绝→停用必须原因→执行中不可编辑")
    void lifecycle() {
        Map<String, Object> draft = as(USER, () -> rxService.create(body(CHILD, PLAN, List.of(SHORT_GOAL), SCENE1)));
        createdRxNos.add(String.valueOf(draft.get("rxNo")));
        assertEquals("0", draft.get("status"));
        Long id = Long.valueOf(String.valueOf(draft.get("id")));

        Map<String, Object> upd = body(CHILD, PLAN, List.of(SHORT_GOAL), SCENE1);
        upd.put("frequencyPerWeek", 4);
        upd.put("durationLimitMin", 20);
        Map<String, Object> updated = as(USER, () -> rxService.update(id, upd));
        assertEquals(4, ((Number) updated.get("frequencyPerWeek")).intValue());
        assertEquals(20, ((Number) updated.get("durationLimitMin")).intValue());

        ServiceException draftPair = expect(() -> as(USER, () -> rxService.createPairCode(id)));
        assertEquals(40904, draftPair.getCode());

        Map<String, Object> running = as(USER, () -> rxService.start(id));
        assertEquals("1", running.get("status"));
        ServiceException twice = expect(() -> as(USER, () -> rxService.start(id)));
        assertEquals(40904, twice.getCode());
        ServiceException edit = expect(() -> as(USER, () -> rxService.update(id, upd)));
        assertEquals(40904, edit.getCode());

        as(USER, () -> rxService.stop(id, Map.of("reason", "T39单测停用")));
        Map<String, Object> stopped = as(USER, () -> rxService.detail(id));
        assertEquals("3", stopped.get("status"));
        assertEquals("T39单测停用", stopped.get("stopReason"));
        ServiceException pairStopped = expect(() -> as(USER, () -> rxService.createPairCode(id)));
        assertEquals(40904, pairStopped.getCode());
    }

    @Test
    @DisplayName("配对码一次性换 2 小时 token、开始幂等、完成时长截断与安全词审计")
    void sessionPairIdempotencyAndTruncation() {
        Map<String, Object> draft = as(USER, () -> rxService.create(body(CHILD, PLAN, List.of(SHORT_GOAL), SCENE1)));
        createdRxNos.add(String.valueOf(draft.get("rxNo")));
        Long id = Long.valueOf(String.valueOf(draft.get("id")));
        Map<String, Object> upd = body(CHILD, PLAN, List.of(SHORT_GOAL), SCENE1);
        upd.put("durationLimitMin", 20);
        as(USER, () -> rxService.update(id, upd));
        as(USER, () -> rxService.start(id));

        Map<String, Object> pair = as(USER, () -> rxService.createPairCode(id));
        String pairCode = String.valueOf(pair.get("pairCode"));
        assertTrue(pairCode.matches("\\d{6}"));
        assertEquals(600, ((Number) pair.get("expireSeconds")).intValue());

        Map<String, Object> ctx = sessionService.pair(pairCode);
        String token = String.valueOf(ctx.get("token"));
        assertFalse(token.isBlank());
        long expiresIn = ((Number) ctx.get("expiresIn")).longValue();
        assertTrue(expiresIn > 7000 && expiresIn <= 7200);
        assertTrue(String.valueOf(ctx.get("childName")).contains("*"));
        ServiceException reuse = expect(() -> sessionService.pair(pairCode));
        assertEquals(400, reuse.getCode());
        ServiceException noToken = expect(() -> sessionService.context("not-a-token"));
        assertEquals(401, noToken.getCode());

        String sid = "T39-UT-" + System.nanoTime();
        ServiceException noSafety = expect(() -> sessionService.start(token, Map.of("sessionId", sid, "sceneId", SCENE1, "deviceMode", "1")));
        assertEquals(400, noSafety.getCode());

        Map<String, Object> startBody = new LinkedHashMap<>();
        startBody.put("sessionId", sid);
        startBody.put("sceneId", SCENE1);
        startBody.put("deviceMode", "1");
        startBody.put("safetyConfirm", Map.of("adultAccompany", true, "motionHint", true));
        Map<String, Object> started = sessionService.start(token, startBody);
        assertEquals(1200, ((Number) started.get("durationLimitSnapshot")).intValue());
        assertEquals("v1", started.get("sceneVersion"));
        Map<String, Object> again = sessionService.start(token, startBody);
        assertEquals(sid, again.get("sessionId"));

        Map<String, Object> finishBody = new LinkedHashMap<>();
        finishBody.put("durationSec", 1800);
        finishBody.put("completionRate", 110);
        finishBody.put("interactionRounds", 6);
        finishBody.put("avgReactionMs", 900);
        finishBody.put("initiativeCount", 2);
        finishBody.put("endReason", "1");
        Map<String, Object> done = sessionService.finish(token, sid, finishBody);
        assertEquals(1200, ((Number) done.get("durationSec")).intValue());
        assertEquals("2", done.get("endReason"));
        assertEquals(Boolean.TRUE, done.get("truncated"));
        assertEquals(100.0, ((Number) done.get("completionRate")).doubleValue());
        Map<String, Object> doneAgain = sessionService.finish(token, sid, Map.of("durationSec", 10));
        assertEquals(1200, ((Number) doneAgain.get("durationSec")).intValue());

        String sid2 = "T39-UT-ABORT-" + System.nanoTime();
        Map<String, Object> b2 = new LinkedHashMap<>(startBody);
        b2.put("sessionId", sid2);
        b2.put("sceneId", SCENE2);
        sessionService.start(token, b2);
        Map<String, Object> aborted = sessionService.abort(token, sid2, Map.of("durationSec", 42, "endReason", "1"));
        assertEquals("3", aborted.get("endReason"));
        assertEquals(42, ((Number) aborted.get("durationSec")).intValue());
        Map<String, Object> safety = sessionService.safety(token, Map.of("sessionId", sid2, "keyword", "T39单测安全词"));
        assertEquals("3", safety.get("safetyFlag"));
        assertEquals(Boolean.TRUE, safety.get("auditRecorded"));
        Integer auditCnt = TenantHelper.dynamic(T, () -> jdbc.queryForObject("select count(*) from focus_audit_log where tenant_id = ? and module = 'dtx' and action = 'safety_event' and obj_id = ?", Integer.class, T, sid2));
        assertNotNull(auditCnt);
        assertTrue(auditCnt >= 1);
    }
}

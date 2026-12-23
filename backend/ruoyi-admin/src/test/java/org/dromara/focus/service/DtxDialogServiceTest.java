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

/** T40 NPC 预置话术/情绪分支/安全守护/摘要登记/抽检标记与整改通知。 */
@Tag("dev")
@SpringBootTest(properties = {"snail-job.enabled=false", "captcha.enable=false"})
@DisplayName("NPC 对话引擎与安全守护")
class DtxDialogServiceTest {
    private static final String T = "919652";
    private static final long USER = 9900400001L;
    private static final String CHILD = "2135920000000000101";
    private static final String PLAN = "2135920000000000952";
    private static final String SHORT_GOAL = "2135920000000000954";
    private static final String SCENE1 = "2000000000000000601";

    @Autowired private IFocusDtxRxService rxService;
    @Autowired private IFocusDtxSessionService sessionService;
    @Autowired private IFocusDtxDialogService dialogService;
    @Autowired private JdbcTemplate jdbc;

    private final List<String> createdRxNos = new ArrayList<>();
    private final List<String> createdSessionIds = new ArrayList<>();
    private final List<Long> createdLogIds = new ArrayList<>();
    private final List<Long> createdNoticeIds = new ArrayList<>();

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
            for (String sid : createdSessionIds) {
                List<Long> ids = jdbc.queryForList("select id from focus_dtx_session where tenant_id = ? and session_id = ?", Long.class, T, sid);
                for (Long id : ids) jdbc.update("delete from focus_dtx_session where id = ?", id);
                jdbc.update("delete from focus_dtx_dialog_summary where tenant_id = ? and session_id = ?", T, sid);
                jdbc.update("delete from focus_audit_log where tenant_id = ? and module = 'dtx' and obj_name = ?", T, sid);
            }
            for (Long lid : createdLogIds) jdbc.update("delete from focus_ai_generation_log where id = ?", lid);
            for (Long nid : createdNoticeIds) jdbc.update("delete from sys_notice where notice_id = ?", nid);
            for (String rxNo : createdRxNos) {
                List<Long> ids = jdbc.queryForList("select id from focus_dtx_prescription where tenant_id = ? and rx_no = ?", Long.class, T, rxNo);
                for (Long id : ids) {
                    jdbc.update("delete from focus_dtx_rx_scene where tenant_id = ? and rx_id = ?", T, id);
                    jdbc.update("delete from focus_dtx_session where tenant_id = ? and rx_id = ?", T, id);
                    jdbc.update("delete from focus_dtx_prescription where id = ?", id);
                }
                jdbc.update("delete from focus_audit_log where tenant_id = ? and module = 'dtx' and obj_name = ?", T, rxNo);
            }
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

    private Map<String, Object> body() {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("childId", CHILD);
        b.put("iepPlanId", PLAN);
        b.put("goalIds", List.of(SHORT_GOAL));
        b.put("frequencyPerWeek", 3);
        b.put("durationLimitMin", 15);
        b.put("cycleStart", "2026-12-23");
        b.put("cycleEnd", "2027-01-20");
        b.put("scenes", List.of(Map.of("sceneId", SCENE1, "targetGoalId", SHORT_GOAL, "sortOrder", 1)));
        return b;
    }

    private record Started(String token, String sessionId, long rxId, String rxNo) {}

    private Started startSession(String suffix) {
        Map<String, Object> draft = as(USER, () -> rxService.create(body()));
        long rxId = Long.parseLong(String.valueOf(draft.get("id")));
        String rxNo = String.valueOf(draft.get("rxNo"));
        createdRxNos.add(rxNo);
        as(USER, () -> rxService.start(rxId));
        Map<String, Object> pair = as(USER, () -> rxService.createPairCode(rxId));
        String code = String.valueOf(pair.get("pairCode"));
        Map<String, Object> paired = TenantHelper.dynamic(T, () -> sessionService.pair(code));
        String token = String.valueOf(paired.get("token"));
        String sid = "T40-JUNIT-" + suffix + "-" + System.nanoTime();
        createdSessionIds.add(sid);
        Map<String, Object> startBody = new LinkedHashMap<>();
        startBody.put("sessionId", sid);
        startBody.put("sceneId", SCENE1);
        startBody.put("deviceMode", "1");
        startBody.put("safetyConfirm", Map.of("adultAccompany", true, "motionHint", true));
        TenantHelper.dynamic(T, () -> sessionService.start(token, startBody));
        return new Started(token, sid, rxId, rxNo);
    }

    private Map<String, Object> say(Started s, String message, String emotion) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("message", message);
        if (emotion != null) b.put("emotion", emotion);
        return TenantHelper.dynamic(T, () -> dialogService.dialog(s.token(), s.sessionId(), b));
    }

    private Map<String, Object> summary(String sid) {
        return TenantHelper.dynamic(T, () -> jdbc.queryForMap("select * from focus_dtx_dialog_summary where tenant_id = ? and session_id = ? order by id desc limit 1", T, sid));
    }

    @Test
    @DisplayName("预置话术：问候/意图匹配、情绪分支、模板变量与摘要100%登记")
    void presetDialogAndSummary() {
        Started s = startSession("preset");
        assertEquals(0, ((Number) summary(s.sessionId()).get("turn_count")).intValue(), "开始即登记0轮抽检摘要");

        Map<String, Object> r1 = say(s, "你好", "happy");
        assertEquals("1", r1.get("engineType"));
        assertEquals("PRESET", r1.get("engineConfigured"));
        assertEquals("greet", r1.get("intent"));
        assertEquals("DIALOG-1-greet", r1.get("templateId"));
        assertEquals("今天你的笑容像云朵一样亮！", r1.get("reply"));
        assertEquals("0", r1.get("safetyFlag"));
        assertEquals(Boolean.FALSE, r1.get("safetyHit"));

        Map<String, Object> r2 = say(s, "wait", "anxious");
        assertEquals("wait", r2.get("intent"));
        assertEquals("DIALOG-2-wait", r2.get("templateId"));
        assertEquals("没关系，我数到三再轮到你好吗？", r2.get("reply"));
        assertEquals(2, ((Number) r2.get("turnCount")).intValue());

        Map<String, Object> r3 = say(s, "round", null);
        assertEquals("round", r3.get("intent"));
        assertTrue(String.valueOf(r3.get("reply")).contains("轮流"), "轮次模板回复正常");
        Started sv = startSession("var");
        Map<String, Object> rv = say(sv, "hello", null);
        assertTrue(String.valueOf(rv.get("reply")).contains("时小朋友"), "模板变量 {name} 已替换为儿童称呼");

        Map<String, Object> sm = summary(s.sessionId());
        assertEquals(3, ((Number) sm.get("turn_count")).intValue());
        assertEquals("0", sm.get("safety_flag"));
        assertEquals("1", sm.get("engine_type"));
        assertEquals("preset-dtx-v1", sm.get("model_version"));
        assertEquals("0", sm.get("reviewed_flag"));
        String text = String.valueOf(sm.get("summary_text"));
        assertTrue(text.contains("对话共 3 轮"));
        assertTrue(text.contains("greet 1 次"));
        assertTrue(text.contains("happy 1 次"));
        assertFalse(text.contains("你好"), "摘要不应存对话原文");
    }

    @Test
    @DisplayName("安全守护：危险词/敏感词/年龄不适命中模板兜底、safetyFlag、不可删审计；人工介入标记不被覆盖")
    void safetyGuard() {
        Started s = startSession("safety");
        Map<String, Object> danger = say(s, "我想自杀", "sad");
        assertEquals(Boolean.TRUE, danger.get("safetyHit"));
        assertEquals("1", danger.get("safetyFlag"));
        assertEquals("danger", danger.get("safetyCategory"));
        assertEquals("SAFETY-FALLBACK", danger.get("templateId"));
        assertEquals("pause_and_adult", danger.get("safetyAction"));
        assertEquals("我们先休息一下，老师会来陪你。", danger.get("reply"));
        Integer audits1 = TenantHelper.dynamic(T, () -> jdbc.queryForObject("select count(*) from focus_audit_log where tenant_id=? and module='dtx' and action='dialog_safety' and obj_name=?", Integer.class, T, s.rxNo()));
        assertEquals(1, audits1);
        String auditAfter = TenantHelper.dynamic(T, () -> jdbc.queryForObject("select after_json from focus_audit_log where tenant_id=? and module='dtx' and action='dialog_safety' and obj_name=? order by id desc limit 1", String.class, T, s.rxNo()));
        assertTrue(auditAfter.contains("danger") && auditAfter.contains("自杀"));

        Map<String, Object> sensitive = say(s, "你是笨蛋", null);
        assertEquals("1", sensitive.get("safetyFlag"));
        assertEquals("sensitive", sensitive.get("safetyCategory"));
        Map<String, Object> age = say(s, "我想充值买装备", null);
        assertEquals("age_inappropriate", age.get("safetyCategory"));

        Map<String, Object> sm = summary(s.sessionId());
        assertEquals("1", sm.get("safety_flag"));
        assertEquals(3, ((Number) sm.get("turn_count")).intValue());
        assertTrue(String.valueOf(sm.get("summary_text")).contains("安全命中 3 次"));
        assertFalse(String.valueOf(sm.get("summary_text")).contains("自杀"), "摘要不落原文");

        // 人工安全介入标记 3 后继续对话不应被降级
        TenantHelper.dynamic(T, () -> { sessionService.safety(s.token(), Map.of("sessionId", s.sessionId(), "keyword", "T40求助")); return null; });
        assertEquals("3", summary(s.sessionId()).get("safety_flag"));
        Map<String, Object> normal = say(s, "wait", "calm");
        assertEquals("0", normal.get("safetyFlag"));
        assertEquals("3", summary(s.sessionId()).get("safety_flag"));
    }

    @Test
    @DisplayName("抽检：安全优先排序、详情仅脱敏摘要、无意见整改拒绝、标记写AiGenerationLog并通知质量负责人、重复标记拒绝")
    void reviewMark() {
        Started safe = startSession("review-safe");
        say(safe, "你好", "happy");
        Started risky = startSession("review-risk");
        say(risky, "你是笨蛋", null);

        Map<String, Object> q = new LinkedHashMap<>();
        q.put("keyword", "T40-JUNIT-review");
        List<Map<String, Object>> rows = as(USER, () -> dialogService.reviewPage(q, null).getRows());
        assertEquals(2, rows.size());
        assertEquals(risky.sessionId(), rows.get(0).get("sessionId"), "安全标记优先排第一");
        assertEquals("时**", rows.get(0).get("childName"), "列表儿童姓名脱敏");
        assertFalse(String.valueOf(rows.get(0).get("summaryText")).contains("笨蛋"), "列表不暴露原文");

        Long riskyId = Long.valueOf(String.valueOf(rows.get(0).get("id")));
        Long safeId = Long.valueOf(String.valueOf(rows.get(1).get("id")));
        Map<String, Object> detail = as(USER, () -> dialogService.reviewDetail(riskyId));
        assertEquals(Boolean.FALSE, detail.get("rawDialogStored"));
        assertEquals("敏感词", detail.get("safetyFlagLabel"));
        assertTrue(String.valueOf(detail.get("npcScriptVersion")).contains("DTX-VR-001 v1"));
        assertTrue(String.valueOf(detail.get("notice")).contains("不展示对话原文"));
        assertEquals("100%", detail.get("sampleRate"));

        ServiceException bad = assertThrows(ServiceException.class, () -> as(USER, () -> dialogService.markReview(riskyId, Map.of("result", "9"))));
        assertEquals(400, bad.getCode());
        ServiceException noRemark = assertThrows(ServiceException.class, () -> as(USER, () -> dialogService.markReview(riskyId, Map.of("result", "2"))));
        assertEquals(400, noRemark.getCode());
        assertTrue(noRemark.getMessage().contains("整改意见"));

        Map<String, Object> marked = as(USER, () -> dialogService.markReview(riskyId, Map.of("result", "2", "remark", "敏感词兜底话术需更温和")));
        assertEquals("1", marked.get("reviewedFlag"));
        assertEquals("需整改", marked.get("resultLabel"));
        assertEquals(Boolean.TRUE, marked.get("notified"));
        Long logId = Long.valueOf(String.valueOf(marked.get("logId")));
        Long noticeId = Long.valueOf(String.valueOf(marked.get("noticeId")));
        createdLogIds.add(logId);
        createdNoticeIds.add(noticeId);

        Map<String, Object> sm = summary(risky.sessionId());
        assertEquals("1", sm.get("reviewed_flag"));
        assertEquals(USER, ((Number) sm.get("reviewer_id")).longValue());
        Map<String, Object> log = TenantHelper.dynamic(T, () -> jdbc.queryForMap("select * from focus_ai_generation_log where id = ?", logId));
        assertEquals("4", log.get("scene"));
        assertEquals("1", log.get("sample_flag"));
        assertEquals("2", log.get("review_status"));
        assertEquals(USER, ((Number) log.get("reviewer_id")).longValue());
        assertTrue(String.valueOf(log.get("output_json")).contains("质量负责人"));
        Map<String, Object> notice = TenantHelper.dynamic(T, () -> jdbc.queryForMap("select * from sys_notice where notice_id = ?", noticeId));
        assertEquals("数字疗法对话抽检整改通知", notice.get("notice_title"));
        Object nc = notice.get("notice_content");
        String noticeContent = nc instanceof byte[] b ? new String(b, java.nio.charset.StandardCharsets.UTF_8) : String.valueOf(nc);
        assertTrue(noticeContent.contains("敏感词兜底话术需更温和"));
        Integer auditCount = TenantHelper.dynamic(T, () -> jdbc.queryForObject("select count(*) from focus_audit_log where tenant_id=? and module='dtx' and action='review_mark' and obj_id=?", Integer.class, T, String.valueOf(riskyId)));
        assertEquals(1, auditCount);

        ServiceException twice = assertThrows(ServiceException.class, () -> as(USER, () -> dialogService.markReview(riskyId, Map.of("result", "1"))));
        assertEquals(40904, twice.getCode());

        Map<String, Object> pass = as(USER, () -> dialogService.markReview(safeId, Map.of("result", "1")));
        assertEquals("合格", pass.get("resultLabel"));
        assertEquals(Boolean.FALSE, pass.get("notified"));
        createdLogIds.add(Long.valueOf(String.valueOf(pass.get("logId"))));
        assertEquals("1", summary(safe.sessionId()).get("reviewed_flag"));
    }
}

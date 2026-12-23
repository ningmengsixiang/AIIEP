package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockStatic;

/** T38 数字疗法场景库：无障碍四项校验、审核人≠创建人、上架锁定与版本发布唯一。 */
@Tag("dev")
@SpringBootTest(properties = {"snail-job.enabled=false", "captcha.enable=false"})
@DisplayName("数字疗法场景库与版本")
class DtxSceneServiceTest {
    private static final String T = "880227";
    private static final long AUTHOR = 9900520001L;
    private static final long REVIEWER = 9900520002L;
    private static final String CODE = "DTX-VR-9910";

    @Autowired private IFocusDtxSceneService sceneService;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach void cleanup() {
        TenantHelper.dynamic(T, () -> {
            jdbc.update("delete from focus_dtx_scene where tenant_id = ? and scene_code = ?", T, CODE);
            jdbc.update("delete from focus_audit_log where tenant_id = ? and module = 'dtx' and obj_name = ?", T, CODE);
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

    private Map<String, Object> body(String name) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("sceneCode", CODE);
        b.put("name", name);
        b.put("versionNo", "v1");
        b.put("sceneType", "2");
        b.put("carrier", "2");
        b.put("ageRange", "4-9");
        b.put("durationMin", 12);
        b.put("completionRule", "完成 3 轮轮流任务");
        b.put("scriptJson", Map.of(
            "nodes", List.of(Map.of("id", "start", "title", "开始", "prompt", "和 NPC 打招呼")),
            "dialogs", List.of(Map.of("intent", "greet", "reply", "你好{name}", "safetyFallback", "先休息一下"))));
        b.put("accessibilityJson", Map.of("voicePrompt", true, "iconPrompt", true, "noCountdown", true, "pauseAllowed", true));
        return b;
    }

    private ServiceException expect(Runnable r) {
        return assertThrows(ServiceException.class, r::run);
    }

    @Test
    @DisplayName("无障碍四项必填且必须无倒计时；脚本必须含 nodes 与 dialogs")
    void accessibilityAndScriptValidation() {
        ServiceException miss = expect(() -> {
            Map<String, Object> b = body("缺无障碍");
            b.put("accessibilityJson", Map.of("voicePrompt", true, "iconPrompt", true, "noCountdown", true));
            as(AUTHOR, () -> sceneService.create(b));
        });
        assertEquals(400, miss.getCode());
        assertTrue(miss.getMessage().contains("无障碍配置缺少"));

        ServiceException countdown = expect(() -> {
            Map<String, Object> b = body("有倒计时");
            b.put("accessibilityJson", Map.of("voicePrompt", true, "iconPrompt", true, "noCountdown", false, "pauseAllowed", true));
            as(AUTHOR, () -> sceneService.create(b));
        });
        assertEquals(400, countdown.getCode());
        assertTrue(countdown.getMessage().contains("无倒计时"));

        ServiceException noDialog = expect(() -> {
            Map<String, Object> b = body("无对话");
            b.put("scriptJson", Map.of("nodes", List.of(Map.of("id", "n1"))));
            as(AUTHOR, () -> sceneService.create(b));
        });
        assertEquals(400, noDialog.getCode());
        assertTrue(noDialog.getMessage().contains("dialogs"));

        Map<String, Object> draft = as(AUTHOR, () -> sceneService.create(body("T38 单测场景")));
        assertEquals("0", draft.get("status"));
        assertEquals(Boolean.TRUE, draft.get("accessibilityReady"));
        assertEquals(Boolean.TRUE, draft.get("canSubmit"));
    }

    @Test
    @DisplayName("草稿→待审→创建人自审被拒→另一审核人上架→上架后锁定→下架可重提")
    void lifecycleAndSelfReview() {
        Map<String, Object> draft = as(AUTHOR, () -> sceneService.create(body("T38 生命周期")));
        Long id = Long.valueOf(String.valueOf(draft.get("id")));
        Map<String, Object> submitted = as(AUTHOR, () -> sceneService.submit(id));
        assertEquals("1", submitted.get("status"));

        ServiceException self = as(AUTHOR, () -> expect(() -> sceneService.approve(id, Map.of("note", "自审"))));
        assertEquals(40904, self.getCode());
        assertTrue(self.getMessage().contains("审核人不能是场景创建人"));

        Map<String, Object> published = as(REVIEWER, () -> sceneService.approve(id, Map.of("note", "同意上架")));
        assertEquals("2", published.get("status"));
        @SuppressWarnings("unchecked")
        Map<String, Object> review = (Map<String, Object>) published.get("reviewRecord");
        assertEquals("同意上架", review.get("reviewNote"));
        assertEquals(Boolean.TRUE, published.get("canOffline"));

        ServiceException edit = as(AUTHOR, () -> expect(() -> sceneService.update(id, body("改名"))));
        assertEquals(40904, edit.getCode());
        ServiceException again = as(REVIEWER, () -> expect(() -> sceneService.approve(id, Map.of())));
        assertEquals(40904, again.getCode());

        Map<String, Object> offline = as(REVIEWER, () -> sceneService.offline(id, Map.of("reason", "单测下架")));
        assertEquals("3", offline.get("status"));
        Map<String, Object> resubmit = as(AUTHOR, () -> sceneService.submit(id));
        assertEquals("1", resubmit.get("status"));
    }

    @Test
    @DisplayName("新版本复制草稿，新版本上架后旧版本自动下架；同编码同版本唯一")
    void newVersionAndPublishedUniqueness() {
        Map<String, Object> draft = as(AUTHOR, () -> sceneService.create(body("T38 版本管理")));
        Long id1 = Long.valueOf(String.valueOf(draft.get("id")));
        ServiceException dup = as(AUTHOR, () -> expect(() -> sceneService.create(body("重复"))));
        assertEquals(40904, dup.getCode());

        as(AUTHOR, () -> sceneService.submit(id1));
        as(REVIEWER, () -> sceneService.approve(id1, Map.of("note", "v1 上架")));

        Map<String, Object> v2 = as(AUTHOR, () -> sceneService.newVersion(id1));
        assertEquals("v2", v2.get("versionNo"));
        assertEquals("0", v2.get("status"));
        Long id2 = Long.valueOf(String.valueOf(v2.get("id")));
        assertNotEquals(id1, id2);
        @SuppressWarnings("unchecked")
        Map<String, Object> script = (Map<String, Object>) v2.get("scriptJson");
        assertNotNull(script.get("dialogs"));

        as(AUTHOR, () -> sceneService.submit(id2));
        Map<String, Object> published2 = as(REVIEWER, () -> sceneService.approve(id2, Map.of("note", "v2 上架")));
        assertEquals("2", published2.get("status"));
        Map<String, Object> old = as(AUTHOR, () -> sceneService.detail(id1));
        assertEquals("3", old.get("status"), "同编码旧版本应自动下架");
        Integer auditCount = jdbc.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'dtx' and obj_name = ? and action = 'scene_approve'", Integer.class, T, CODE);
        assertTrue(auditCount != null && auditCount >= 2);
    }
}

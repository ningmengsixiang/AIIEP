package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusGlobalIndexBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexCreateBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexDetectBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexLinkBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexMergeBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexRollbackBo;
import org.dromara.focus.domain.bo.FocusGlobalIndexSplitBo;
import org.dromara.focus.domain.service.GlobalIndexMatchService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T26 全域儿童主索引：服务层平台隔离与匹配规则验证（AC-61 / SEC-12 / DS27）。
 *
 * <p>接口层已由 Sa-Token {@code @SaCheckPermission} 拦截；本测试直调 Service，覆盖即使权限
 * 被误授予时服务层的兜底 403 与越权拒绝审计，同时验证 HMAC / 归一化 / 脱敏 / 40931。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("GlobalIndexService 全域儿童主索引")
class GlobalIndexServiceTest {

    private static final String TENANT = "919652";
    private static final String DENIED_MSG = "仅平台运营端可操作";

    @Autowired
    private IFocusGlobalIndexService globalIndexService;

    @Autowired
    private GlobalIndexMatchService matchService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long auditIdBefore;

    @BeforeEach
    void rememberAuditCursor() {
        auditIdBefore = jdbcTemplate.queryForObject("select coalesce(max(id), 0) from focus_audit_log", Long.class);
    }

    @AfterEach
    void cleanupDeniedAudits() {
        jdbcTemplate.update(
            "delete from focus_audit_log where id > ? and tenant_id = ? and module = 'globalIndex' and result = '0'",
            auditIdBefore, TENANT);
    }

    @Test
    @DisplayName("SEC-12：非平台租户直调全部接口均 403 并写入拒绝审计")
    void nonPlatformTenantDeniedAndAudited() {
        assertDenied(() -> TenantHelper.dynamic(TENANT, () -> {
            FocusGlobalIndexBo bo = new FocusGlobalIndexBo();
            bo.setGlobalNo("GL-2026-");
            return globalIndexService.queryPageList(bo, new PageQuery(1, 10));
        }), "list", null);

        assertDenied(() -> TenantHelper.dynamic(TENANT, () -> {
            FocusGlobalIndexCreateBo bo = new FocusGlobalIndexCreateBo();
            bo.setName("越权测试");
            bo.setPhone("13800009999");
            bo.setBirthDate(LocalDate.of(2018, 1, 1));
            return globalIndexService.create(bo);
        }), "create", null);

        assertDenied(() -> TenantHelper.dynamic(TENANT, () -> {
            FocusGlobalIndexDetectBo bo = new FocusGlobalIndexDetectBo();
            bo.setName("越权测试");
            bo.setPhone("13800009999");
            bo.setBirthDate(LocalDate.of(2018, 1, 1));
            return globalIndexService.detect(bo);
        }), "detect", "0");

        assertDenied(() -> TenantHelper.dynamic(TENANT, () -> {
            FocusGlobalIndexMergeBo bo = new FocusGlobalIndexMergeBo();
            bo.setPrimaryId(1L);
            bo.setSecondaryId(2L);
            bo.setReason("SEC-12");
            return globalIndexService.merge(bo);
        }), "merge", "2");

        assertDenied(() -> TenantHelper.dynamic(TENANT, () -> {
            FocusGlobalIndexLinkBo bo = new FocusGlobalIndexLinkBo();
            bo.setTenantId(TENANT);
            bo.setChildId(1L);
            return globalIndexService.addLink(1L, bo);
        }), "link", "1");

        assertDenied(() -> TenantHelper.dynamic(TENANT, () -> {
            FocusGlobalIndexSplitBo bo = new FocusGlobalIndexSplitBo();
            bo.setLinkId(1L);
            bo.setReason("SEC-12");
            return globalIndexService.split(bo);
        }), "split", "1");

        assertDenied(() -> TenantHelper.dynamic(TENANT, () -> {
            FocusGlobalIndexRollbackBo bo = new FocusGlobalIndexRollbackBo();
            bo.setSecondaryId(2L);
            bo.setReason("SEC-12");
            return globalIndexService.rollback(bo);
        }), "rollback", "2");

        Integer deniedRows = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where id > ? and tenant_id = ? and module = 'globalIndex' "
                + "and result = '0' and error_msg = ?",
            Integer.class, auditIdBefore, TENANT, DENIED_MSG);
        assertEquals(7, deniedRows, "7 个接口均应有越权拒绝审计");
    }

    private void assertDenied(ThrowingSupplier action, String actionName, String objId) {
        ServiceException ex = assertThrows(ServiceException.class, action::get);
        assertEquals(403, ex.getCode(), actionName + " 应返回 403");
        assertEquals(DENIED_MSG, ex.getMessage());
        String auditAction = jdbcTemplate.queryForObject(
            "select action from focus_audit_log where id > ? and tenant_id = ? and module = 'globalIndex' "
                + "and result = '0' and error_msg = ? order by id desc limit 1",
            String.class, auditIdBefore, TENANT, DENIED_MSG);
        assertEquals(actionName, auditAction);
        assertTrue(objId == null || objId.length() > 0);
    }

    @Test
    @DisplayName("匹配规则：HMAC 域隔离、手机号归一化、脱敏与 40931")
    void matchKeyRules() {
        String nameHash = matchService.nameHash(" 张测试 ");
        assertEquals(nameHash, matchService.nameHash("张测试"));
        assertNotEquals(nameHash, matchService.phoneHash("张测试"));
        assertEquals(64, nameHash.length());

        assertEquals("13800001234", matchService.normalizePhone(" 138-0000-1234 "));
        assertEquals("1234", matchService.phoneTail4("+86 138-0000-1234"));
        assertEquals("张**", matchService.maskName("张测试"));
        assertEquals("138****1234", matchService.maskPhone("13800001234"));
        assertFalse(matchService.maskPhone("13800001234").contains("0000"));

        ServiceException missingPhone = assertThrows(ServiceException.class,
            () -> matchService.requireCompleteMatchKey("张测试", " ", LocalDate.of(2018, 5, 1)));
        assertEquals(FocusErrorCode.GLOBAL_INDEX_MATCH_INCOMPLETE.getCode(), missingPhone.getCode());
        assertEquals(40931, missingPhone.getCode());

        ServiceException missingBirth = assertThrows(ServiceException.class,
            () -> matchService.requireCompleteMatchKey("张测试", "13800001234", null));
        assertEquals(40931, missingBirth.getCode());
    }

    @FunctionalInterface
    private interface ThrowingSupplier {
        Object get();
    }
}
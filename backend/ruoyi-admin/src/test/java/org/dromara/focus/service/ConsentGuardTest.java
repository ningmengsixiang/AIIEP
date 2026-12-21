package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusConsentRecord;
import org.dromara.focus.domain.service.ConsentGuard;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ConsentGuard + 同意到期任务 + 事件同步验证（SDD T07 / AC-01 / AC-02 / AC-03）。
 *
 * <p>使用独立测试租户 990011（不触碰业务租户数据），用例前后清理该租户的儿童、同意记录、审计与编号序列。
 * 签署/撤回的登录态接口由 HTTP 验收脚本覆盖，本测试聚焦领域护栏、无登录态到期任务与幂等性。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("ConsentGuard 知情同意护栏与到期任务")
class ConsentGuardTest {

    private static final String T = "990011";
    private static final long CHILD_A = 9900110001L;
    private static final long CHILD_B = 9900110002L;

    @Autowired
    private ConsentGuard consentGuard;

    @Autowired
    private IFocusConsentService consentService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_consent_record where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_child where tenant_id = ?", T);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id = ?", T);
    }

    private void insertChild(long id, String status, String consentStatus) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', '2018-01-01', ?, ?, '0', '1', '0', now())",
            id, T, "C-T" + id % 1000, "同意测试儿童" + id % 1000, status, consentStatus);
    }

    private void insertConsent(long id, long childId, String consentNo, int scope, String status,
                               LocalDate expireDate) {
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, "
                + "scope, signer_name, sign_type, sign_time, expire_date, status, del_flag, create_time) "
                + "values (?, ?, ?, ?, '1', ?, '监护人', '1', now(), ?, ?, '0', now())",
            id, T, consentNo, childId, scope, expireDate, status);
    }

    @Test
    @DisplayName("AC-01：无有效同意时校验被拒 40301，canCollect=false")
    void noConsentRejected() {
        insertChild(CHILD_A, "1", "0");
        ServiceException ex = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> consentGuard.check(CHILD_A, 1)));
        assertEquals(FocusErrorCode.CONSENT_REQUIRED.getCode(), ex.getCode());
        assertNull(TenantHelper.dynamic(T, () -> consentGuard.currentValid(CHILD_A)));
        assertFalse(TenantHelper.dynamic(T, () -> consentGuard.canCollect(CHILD_A)));
    }

    @Test
    @DisplayName("AC-03：仅勾选评估与训练数据（scope=1）时，眼动采集被拒 40302")
    void eyeScopeSeparated() {
        insertChild(CHILD_A, "1", "1");
        insertConsent(9900110101L, CHILD_A, "CT-T-0001", 1, "1", LocalDate.now().plusDays(30));

        FocusConsentRecord hit = TenantHelper.dynamic(T, () -> consentGuard.check(CHILD_A, 1));
        assertNotNull(hit);
        assertTrue(TenantHelper.dynamic(T, () -> consentGuard.canCollect(CHILD_A)));
        assertFalse(TenantHelper.dynamic(T, () -> consentGuard.canCollectEye(CHILD_A)));

        ServiceException ex = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> consentGuard.check(CHILD_A, 2)));
        assertEquals(FocusErrorCode.CONSENT_SCOPE_MISSING.getCode(), ex.getCode());
        // 组合位 3（评估+影像）同样不满足
        ServiceException ex3 = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> consentGuard.check(CHILD_A, 3)));
        assertEquals(FocusErrorCode.CONSENT_SCOPE_MISSING.getCode(), ex3.getCode());
        // 共享位 4 未勾选
        ServiceException ex4 = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> consentGuard.check(CHILD_A, 4)));
        assertEquals(FocusErrorCode.CONSENT_SCOPE_MISSING.getCode(), ex4.getCode());
    }

    @Test
    @DisplayName("过期日期早于今日即失效（不依赖定时任务先行置状态）")
    void expiredDateIsInvalidImmediately() {
        insertChild(CHILD_A, "1", "1");
        insertConsent(9900110201L, CHILD_A, "CT-T-0002", 3, "1", LocalDate.now().minusDays(1));

        assertNull(TenantHelper.dynamic(T, () -> consentGuard.currentValid(CHILD_A)));
        ServiceException ex = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(T, () -> consentGuard.check(CHILD_A, 1)));
        assertEquals(FocusErrorCode.CONSENT_REQUIRED.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("到期任务：无登录态下把过期有效记录置为已过期(3)，同事务儿童 consent_status→2，审计留痕且幂等")
    void expireOverdueJob() {
        insertChild(CHILD_A, "1", "1");
        insertConsent(9900110301L, CHILD_A, "CT-T-0003", 1, "1", LocalDate.now().minusDays(2));
        // 未过期的有效记录不应被处理
        insertChild(CHILD_B, "1", "1");
        insertConsent(9900110302L, CHILD_B, "CT-T-0004", 3, "1", LocalDate.now().plusDays(10));

        int handled = consentService.expireOverdue();
        assertTrue(handled >= 1);

        String statusA = jdbcTemplate.queryForObject(
            "select status from focus_consent_record where tenant_id = ? and id = 9900110301", String.class, T);
        assertEquals("3", statusA);
        String consentStatusA = jdbcTemplate.queryForObject(
            "select consent_status from focus_child where tenant_id = ? and id = ?", String.class, T, CHILD_A);
        assertEquals("2", consentStatusA);

        String statusB = jdbcTemplate.queryForObject(
            "select status from focus_consent_record where tenant_id = ? and id = 9900110302", String.class, T);
        assertEquals("1", statusB);
        String consentStatusB = jdbcTemplate.queryForObject(
            "select consent_status from focus_child where tenant_id = ? and id = ?", String.class, T, CHILD_B);
        assertEquals("1", consentStatusB);

        Integer audit = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'consent' "
                + "and action = 'expire' and obj_id = '9900110301' and result = '1'", Integer.class, T);
        assertEquals(1, audit);

        // 幂等：再次执行不再处理该记录
        consentService.expireOverdue();
        String statusA2 = jdbcTemplate.queryForObject(
            "select status from focus_consent_record where tenant_id = ? and id = 9900110301", String.class, T);
        assertEquals("3", statusA2);
        Integer audit2 = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'consent' "
                + "and action = 'expire' and obj_id = '9900110301'", Integer.class, T);
        assertEquals(1, audit2);
    }
}
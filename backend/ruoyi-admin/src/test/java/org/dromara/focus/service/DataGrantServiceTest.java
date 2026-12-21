package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.bo.FocusDataGrantBo;
import org.dromara.focus.domain.vo.FocusDataGrantVo;
import org.dromara.focus.domain.vo.FocusGrantReadVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 跨机构只读授权服务验证（T08 / AC-13 / F0.4）。
 *
 * <p>使用独立测试租户 990021（授权方）/ 990022（接收方），用例前后清理测试数据；
 * 通过 {@code TenantHelper.dynamic} 模拟接收方登录租户上下文，验证：
 * 只读放行与 read_cross 审计、范围位校验、到期 / 撤销拒绝、监护人撤回共享同意后拒绝、到期任务幂等。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("DataGrantService 跨机构只读授权")
class DataGrantServiceTest {

    private static final String SRC = "990021";
    private static final String DST = "990022";
    private static final long CHILD = 9900210001L;
    private static final long GRANT = 9900220001L;
    private static final long GRANT_EXPIRED = 9900220002L;

    @Autowired
    private IFocusDataGrantService dataGrantService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_data_grant where id in (?, ?)", GRANT, GRANT_EXPIRED);
        jdbcTemplate.update("delete from focus_consent_record where tenant_id = ?", SRC);
        jdbcTemplate.update("delete from focus_child where tenant_id = ?", SRC);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", SRC, DST);
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", SRC, DST);
    }

    private void seed(int scopes, String grantStatus, boolean expirePast) {
        jdbcTemplate.update("insert into focus_child (id, tenant_id, child_no, name, gender, birth_date, status, "
                + "consent_status, rescue_eligible, source, del_flag, create_time) "
                + "values (?, ?, 'C-T8-1', '跨机构测试儿童', '1', '2018-01-01', '1', '1', '0', '1', '0', now())",
            CHILD, SRC);
        jdbcTemplate.update("insert into focus_consent_record (id, tenant_id, consent_no, child_id, consent_type, "
                + "scope, signer_name, sign_type, sign_time, expire_date, status, del_flag, create_time) "
                + "values (9900210002, ?, 'CT-T8-0001', ?, '1', 7, '监护人', '1', now(), "
                + "date_add(curdate(), interval 30 day), '1', '0', now())", SRC, CHILD);
        String expireExpr = expirePast
            ? "date_sub(now(), interval 1 minute)"
            : "date_add(now(), interval 7 day)";
        jdbcTemplate.update("insert into focus_data_grant (id, grant_no, child_id, from_tenant_id, to_tenant_id, "
                + "scopes, start_time, expire_time, status, del_flag, create_time) "
                + "values (?, 'GR-T8-0001', ?, ?, ?, ?, date_sub(now(), interval 1 minute), " + expireExpr
                + ", ?, '0', now())", GRANT, CHILD, SRC, DST, scopes, grantStatus);
    }

    private int auditCount(String action, String result) {
        Integer n = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'grant' and action = ? "
                + "and obj_id = ? and result = ?", Integer.class, DST, action, String.valueOf(CHILD), result);
        return n == null ? 0 : n;
    }

    @Test
    @DisplayName("有效授权：接收方按 scope 读取档案摘要成功并写 read_cross 审计")
    void readSummaryAndAudit() {
        seed(15, "1", false);
        FocusGrantReadVo vo = TenantHelper.dynamic(DST, () -> dataGrantService.read(CHILD, 1));
        assertNotNull(vo);
        assertEquals("GR-T8-0001", vo.getGrantNo());
        assertEquals("跨机构测试儿童", vo.getChildName());
        assertEquals("档案摘要", vo.getScopeLabel());
        assertNotNull(vo.getSummary());
        assertEquals("C-T8-1", vo.getSummary().get("childNo"));
        assertNull(vo.getAssessments());
        assertEquals(1, auditCount("read_cross", "1"));
    }

    @Test
    @DisplayName("范围位未覆盖：授权仅含档案摘要时读取评估 → 40304 且写失败审计")
    void scopeNotCovered() {
        seed(1, "1", false);
        ServiceException ex = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(DST, () -> dataGrantService.read(CHILD, 2)));
        assertEquals(40304, ex.getCode());
        assertTrue(ex.getMessage().contains("授权范围不包含"));
        assertEquals(1, auditCount("read_cross", "0"));
    }

    @Test
    @DisplayName("AC-13：授权到期后读取被拒；撤销后立即失效")
    void expiredAndRevoked() {
        seed(15, "1", true);
        ServiceException expired = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(DST, () -> dataGrantService.read(CHILD, 1)));
        assertEquals(40304, expired.getCode());
        assertTrue(expired.getMessage().contains("授权已过期"), expired.getMessage());

        jdbcTemplate.update("update focus_data_grant set expire_time = date_add(now(), interval 7 day), "
            + "status = '2' where id = ?", GRANT);
        ServiceException revoked = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(DST, () -> dataGrantService.read(CHILD, 1)));
        assertEquals(40304, revoked.getCode());
        assertTrue(revoked.getMessage().contains("授权已撤销"), revoked.getMessage());
        assertEquals(2, auditCount("read_cross", "0"));
    }

    @Test
    @DisplayName("监护人撤回「向转介机构共享」同意后，授权范围内读取同样被拒 40304")
    void consentWithdrawnBlocksRead() {
        seed(15, "1", false);
        jdbcTemplate.update("update focus_consent_record set status = '2' where tenant_id = ?", SRC);
        ServiceException ex = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(DST, () -> dataGrantService.read(CHILD, 1)));
        assertEquals(40304, ex.getCode());
        assertTrue(ex.getMessage().contains("监护人未同意向转介机构共享"), ex.getMessage());
        assertEquals(1, auditCount("read_cross", "0"));
    }

    @Test
    @DisplayName("接收方 /received 列表：仅返回有效授权，并带出来源租户儿童姓名")
    void receivedList() {
        seed(15, "1", false);
        TableDataInfo<FocusDataGrantVo> page = TenantHelper.dynamic(DST,
            () -> dataGrantService.queryReceivedPageList(new FocusDataGrantBo(), new PageQuery(1, 10)));
        assertEquals(1, page.getRows().size());
        FocusDataGrantVo vo = page.getRows().get(0);
        assertEquals("跨机构测试儿童", vo.getChildName());
        assertEquals("C-T8-1", vo.getChildNo());
        assertEquals("1", vo.getStatus());
        assertEquals(4, vo.getScopeLabels().size());
    }

    @Test
    @DisplayName("到期任务：无登录态把过期授权置为已过期并写审计，未过期不受影响，重复执行幂等")
    void expireOverdue() {
        seed(15, "1", false);
        jdbcTemplate.update("insert into focus_data_grant (id, grant_no, child_id, from_tenant_id, to_tenant_id, "
                + "scopes, start_time, expire_time, status, del_flag, create_time) "
                + "values (?, 'GR-T8-0002', ?, ?, ?, 15, date_sub(now(), interval 2 hour), "
                + "date_sub(now(), interval 1 minute), '1', '0', now())", GRANT_EXPIRED, CHILD, SRC, DST);

        int handled = dataGrantService.expireOverdue();
        assertTrue(handled >= 1);
        assertEquals("3", jdbcTemplate.queryForObject(
            "select status from focus_data_grant where id = ?", String.class, GRANT_EXPIRED));
        assertEquals("1", jdbcTemplate.queryForObject(
            "select status from focus_data_grant where id = ?", String.class, GRANT));
        Integer audit1 = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'grant' and action = 'expire' "
                + "and obj_id = ? and result = '1'", Integer.class, SRC, String.valueOf(GRANT_EXPIRED));
        assertEquals(1, audit1);

        dataGrantService.expireOverdue();
        Integer audit2 = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'grant' and action = 'expire' "
                + "and obj_id = ?", Integer.class, SRC, String.valueOf(GRANT_EXPIRED));
        assertEquals(1, audit2);
    }
}
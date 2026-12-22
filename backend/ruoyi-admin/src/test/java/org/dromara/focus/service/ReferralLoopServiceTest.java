package org.dromara.focus.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.vo.FocusReferralLoopTimelineVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T27 转介闭环：到期提醒 / 超时关闭幂等 + 跨租户状态守卫（AC-63）。
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("ReferralLoopService 转介闭环")
class ReferralLoopServiceTest {

    private static final String FROM = "919652";
    private static final String TO = "196016";

    @Autowired
    private IFocusReferralLoopService referralLoopService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long createdId;

    @AfterEach
    void cleanup() {
        if (createdId != null) {
            jdbcTemplate.update("delete from focus_referral_event where referral_id = ?", createdId);
            jdbcTemplate.update("delete from focus_audit_log where module = 'referralLoop' and obj_id = ?", String.valueOf(createdId));
            jdbcTemplate.update("delete from focus_cross_org_referral where id = ?", createdId);
            createdId = null;
        }
    }

    private Long insertReferral(String status) {
        long id = IdWorker.getId();
        createdId = id;
        Timestamp now = new Timestamp(System.currentTimeMillis());
        Timestamp expirePast = Timestamp.from(Instant.now().minus(1, ChronoUnit.MINUTES));
        Timestamp remindPast = Timestamp.from(Instant.now().minus(2, ChronoUnit.HOURS));
        jdbcTemplate.update(
            "insert into focus_cross_org_referral (id, tenant_id, referral_no, child_id, from_tenant_id, to_tenant_id, "
                + "source_type, share_scope, share_days, purpose, status, expire_at, remind_at, remind_sent_at, "
                + "del_flag, create_time, update_time) values (?,?,?,?,?,?,?,?,?,?,?,?,?,null,'0',?,?)",
            id, FROM, "RL-TEST-" + id % 100000, 1L, FROM, TO, "2", "1", 10, "JUnit T27", status,
            expirePast, remindPast, now, now);
        return id;
    }

    @Test
    @DisplayName("到期前 24h 提醒 + 超时关闭：事件 / 审计落库且重复执行幂等")
    void expireOverdueRemindAndCloseIdempotent() {
        Long id = insertReferral("1");

        int expired = referralLoopService.expireOverdue();
        assertTrue(expired >= 1, "至少关闭本测试单 1 条");

        String status = jdbcTemplate.queryForObject(
            "select status from focus_cross_org_referral where id = ?", String.class, id);
        String closeType = jdbcTemplate.queryForObject(
            "select close_type from focus_cross_org_referral where id = ?", String.class, id);
        Timestamp remindSent = jdbcTemplate.queryForObject(
            "select remind_sent_at from focus_cross_org_referral where id = ?", Timestamp.class, id);
        assertEquals("6", status);
        assertEquals("3", closeType);
        assertNotNull(remindSent, "到期前提醒应写入 remind_sent_at");

        Integer expireEvents = jdbcTemplate.queryForObject(
            "select count(*) from focus_referral_event where referral_id = ? and action = 'expire'", Integer.class, id);
        Integer remindAudits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where module = 'referralLoop' and action = 'remind' and obj_id = ?",
            Integer.class, String.valueOf(id));
        Integer expireAudits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where module = 'referralLoop' and action = 'expire' and obj_id = ?",
            Integer.class, String.valueOf(id));
        assertEquals(1, expireEvents);
        assertEquals(1, remindAudits);
        assertEquals(1, expireAudits);

        referralLoopService.expireOverdue();
        Integer expireEventsAgain = jdbcTemplate.queryForObject(
            "select count(*) from focus_referral_event where referral_id = ? and action = 'expire'", Integer.class, id);
        assertEquals(1, expireEventsAgain, "重复执行不得重复写超时事件");
    }

    @Test
    @DisplayName("跨租户守卫：发起方不可接案，接收方可接案，无关租户不可查看详情")
    void crossTenantGuards() {
        Long id = insertReferral("2");

        ServiceException fromAccept = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(FROM, () -> referralLoopService.accept(id, "越权接案")));
        assertEquals(403, fromAccept.getCode());

        ServiceException otherView = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic("880227", () -> referralLoopService.queryDetail(id)));
        assertEquals(403, otherView.getCode());

        FocusReferralLoopTimelineVo accepted = TenantHelper.dynamic(TO, () -> referralLoopService.accept(id, "接收方接案"));
        assertEquals("3", accepted.getStatus());
        assertNotNull(jdbcTemplate.queryForObject(
            "select accepted_at from focus_cross_org_referral where id = ?", Timestamp.class, id));
    }
}
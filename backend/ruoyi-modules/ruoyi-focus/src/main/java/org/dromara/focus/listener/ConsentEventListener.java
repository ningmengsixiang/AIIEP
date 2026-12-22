package org.dromara.focus.listener;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.event.ConsentExpiredEvent;
import org.dromara.focus.domain.event.ConsentScopeWithdrawnEvent;
import org.dromara.focus.domain.event.ConsentSignedEvent;
import org.dromara.focus.domain.event.ConsentWithdrawnEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 知情同意领域事件监听：同事务同步 focus_child.consent_status（F2.2 / R01）。
 *
 * <p>常见偏差：撤回只改同意记录、不改儿童 consent_status —— 此处由事件统一重算，
 * 避免多处手写状态机；监听方法默认在发布者事务内同步执行（签署 / 撤回 / 到期任务同事务生效）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConsentEventListener {

    private final JdbcTemplate jdbcTemplate;

    @EventListener
    public void onSigned(ConsentSignedEvent event) {
        syncChildConsentStatus(event.tenantId(), event.childId());
    }

    @EventListener
    public void onWithdrawn(ConsentWithdrawnEvent event) {
        syncChildConsentStatus(event.tenantId(), event.childId());
    }

    @EventListener
    public void onScopeWithdrawn(ConsentScopeWithdrawnEvent event) {
        syncChildConsentStatus(event.tenantId(), event.childId());
    }

    @EventListener
    public void onExpired(ConsentExpiredEvent event) {
        syncChildConsentStatus(event.tenantId(), event.childId());
    }

    /**
     * 依据该儿童现有同意记录重算 focus_child.consent_status：
     * 存在有效（status=1 且 expire_date >= 今天）→ 1 有效；
     * 否则存在已过期（status=3）→ 2 已过期；
     * 否则存在已撤回（status=2）→ 3 已撤回；否则 0 无。
     *
     * <p>全部用带 tenant_id 的原生 SQL，保证在定时任务（无登录态）与请求事务内都能同事务生效。</p>
     */
    public String syncChildConsentStatus(String tenantId, Long childId) {
        if (StrUtil.isBlank(tenantId) || childId == null) {
            return null;
        }
        String status;
        if (exists(tenantId, childId, "status = '1' and expire_date >= curdate()")) {
            status = FocusConstants.CONSENT_STATUS_VALID;
        } else if (exists(tenantId, childId, "status = '3'")) {
            status = FocusConstants.CONSENT_STATUS_EXPIRED;
        } else if (exists(tenantId, childId, "status = '2'")) {
            status = FocusConstants.CONSENT_STATUS_WITHDRAWN;
        } else {
            status = FocusConstants.CONSENT_STATUS_NONE;
        }
        jdbcTemplate.update("update focus_child set consent_status = ?, update_time = now() "
            + "where tenant_id = ? and id = ?", status, tenantId, childId);
        return status;
    }

    private boolean exists(String tenantId, Long childId, String statusCondition) {
        Long n = jdbcTemplate.queryForObject(
            "select count(*) from focus_consent_record where tenant_id = ? and child_id = ? "
                + "and del_flag = '0' and " + statusCondition,
            Long.class, tenantId, childId);
        return n != null && n > 0;
    }
}
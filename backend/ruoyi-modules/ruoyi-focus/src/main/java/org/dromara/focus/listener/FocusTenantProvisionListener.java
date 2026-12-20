package org.dromara.focus.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.service.ITenantProvisioningService;
import org.dromara.system.event.TenantCreatedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 租户创建事件监听：触发 ruoyi-focus 的租户初始化。
 * 同步监听且不吞异常——初始化失败将使租户创建事务整体回滚（SDD T03）。
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FocusTenantProvisionListener {

    private final ITenantProvisioningService tenantProvisioningService;

    @EventListener
    public void onTenantCreated(TenantCreatedEvent event) {
        log.info("收到租户创建事件，开始康教业务初始化 tenantId={} packageId={}", event.tenantId(), event.packageId());
        tenantProvisioningService.provision(event.tenantId(), event.packageId(), event.companyName());
    }
}

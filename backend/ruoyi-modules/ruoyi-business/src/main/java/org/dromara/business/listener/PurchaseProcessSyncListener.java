package org.dromara.business.listener;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import org.dromara.business.service.IPurchaseRequestService;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.flowable.event.FlowProcessFinishedEvent;

/**
 * 流程结束回写采购申请状态:正常完成→已通过(2),终止→已终止(3)
 */
@Component
public class PurchaseProcessSyncListener {

    @Autowired
    private IPurchaseRequestService purchaseService;

    @EventListener
    public void onProcessFinished(FlowProcessFinishedEvent event) {
        // 引擎结束事件可能不在请求线程, 按事件携带租户切换到对应租户库回写
        if (StringUtils.isNotEmpty(event.getTenantId())) {
            TenantHelper.dynamic(event.getTenantId(), () -> purchaseService.updateStatusByProcessInstanceId(
                    event.getProcessInstanceId(), event.isTerminated() ? "3" : "2"));
        } else {
            purchaseService.updateStatusByProcessInstanceId(event.getProcessInstanceId(),
                    event.isTerminated() ? "3" : "2");
        }
    }
}

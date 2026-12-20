package org.dromara.flowable.config;

import org.flowable.common.engine.api.delegate.event.FlowableEngineEvent;
import org.flowable.common.engine.api.delegate.event.FlowableEngineEventType;
import org.flowable.common.engine.api.delegate.event.FlowableEvent;
import org.flowable.common.engine.api.delegate.event.FlowableEventListener;
import org.flowable.common.engine.impl.event.FlowableEventDispatcherImpl;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.spring.SpringProcessEngineConfiguration;
import org.flowable.spring.boot.EngineConfigurationConfigurer;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Configuration;

import org.dromara.flowable.event.FlowProcessFinishedEvent;

/**
 * 流程引擎全局事件:实例结束/终止时发布 Spring 事件,供业务模块回写单据状态
 */
@Configuration
public class FlowableEngineEventConfig implements EngineConfigurationConfigurer<SpringProcessEngineConfiguration>
{
    private final ApplicationEventPublisher publisher;

    public FlowableEngineEventConfig(ApplicationEventPublisher publisher)
    {
        this.publisher = publisher;
    }

    @Override
    public void configure(SpringProcessEngineConfiguration configuration)
    {
        // 引擎构建阶段事件分发器尚未初始化,需先挂载默认实现再注册监听
        if (configuration.getEventDispatcher() == null)
        {
            configuration.setEventDispatcher(new FlowableEventDispatcherImpl());
        }
        configuration.getEventDispatcher().addEventListener(new FlowableEventListener()
        {
            @Override
            public void onEvent(FlowableEvent event)
            {
                // PROCESS_CANCELLED 为非实体事件(FlowableProcessCancelledEventImpl),统一按引擎事件取流程实例
                if (event instanceof FlowableEngineEvent)
                {
                    String processInstanceId = ((FlowableEngineEvent) event).getProcessInstanceId();
                    if (processInstanceId != null)
                    {
                        boolean terminated = event.getType() == FlowableEngineEventType.PROCESS_CANCELLED;
                        // 实例已结束, 引擎侧仅历史表可查租户; 事件携带租户供业务线程外回写
                        HistoricProcessInstance instance = configuration.getHistoryService()
                                .createHistoricProcessInstanceQuery()
                                .processInstanceId(processInstanceId).singleResult();
                        String tenantId = instance == null ? null : instance.getTenantId();
                        publisher.publishEvent(new FlowProcessFinishedEvent(this, processInstanceId, tenantId, terminated));
                    }
                }
            }

            @Override
            public boolean isFailOnException()
            {
                return false;
            }

            @Override
            public boolean isFireOnTransactionLifecycleEvent()
            {
                return false;
            }

            @Override
            public String getOnTransaction()
            {
                return null;
            }
        }, FlowableEngineEventType.PROCESS_COMPLETED, FlowableEngineEventType.PROCESS_CANCELLED);
    }
}

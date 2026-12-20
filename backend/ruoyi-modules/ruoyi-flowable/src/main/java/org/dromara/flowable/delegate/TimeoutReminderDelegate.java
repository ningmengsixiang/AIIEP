package org.dromara.flowable.delegate;

import org.flowable.bpmn.model.BoundaryEvent;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.common.engine.impl.identity.Authentication;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.TaskService;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import org.dromara.flowable.service.FlowTaskService;

/**
 * 节点超时提醒:挂在用户任务的非中断边界定时器之后,超时写入审批记录
 * (BPMN 中以 flowable:delegateExpression="${timeoutReminderDelegate}" 引用)
 */
@Component("timeoutReminderDelegate")
public class TimeoutReminderDelegate implements JavaDelegate
{
    @Autowired
    private TaskService taskService;
    @Autowired
    private RepositoryService repositoryService;

    @Override
    public void execute(DelegateExecution execution)
    {
        String processInstanceId = execution.getProcessInstanceId();
        String attachedActivityId = resolveAttachedActivity(execution);
        Task task = attachedActivityId == null ? null
                : taskService.createTaskQuery().processInstanceId(processInstanceId)
                        .taskDefinitionKey(attachedActivityId).list().stream().findFirst().orElse(null);
        try
        {
            Authentication.setAuthenticatedUserId("system");
            if (task != null)
            {
                taskService.addComment(task.getId(), processInstanceId, FlowTaskService.COMMENT_REMIND,
                        "节点「" + task.getName() + "」处理超时,请尽快办理");
            }
            else
            {
                taskService.addComment(null, processInstanceId, FlowTaskService.COMMENT_REMIND,
                        "流程节点处理超时,请尽快办理");
            }
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    private String resolveAttachedActivity(DelegateExecution execution)
    {
        BpmnModel model = repositoryService.getBpmnModel(execution.getProcessDefinitionId());
        if (model == null)
        {
            return null;
        }
        FlowElement element = model.getFlowElement(execution.getCurrentActivityId());
        if (element instanceof BoundaryEvent)
        {
            return ((BoundaryEvent) element).getAttachedToRefId();
        }
        return null;
    }
}

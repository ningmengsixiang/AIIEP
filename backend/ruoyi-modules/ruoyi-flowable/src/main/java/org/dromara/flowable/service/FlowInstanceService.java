package org.dromara.flowable.service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.flowable.common.engine.impl.identity.Authentication;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.engine.runtime.ProcessInstanceBuilder;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.flowable.common.FlowTenantHelper;
import org.dromara.flowable.dto.FlowInstanceStartDto;

/**
 * 流程实例:发起(业务标识关联)、撤回、催办、运行态流程图、变量同步
 */
@Service
public class FlowInstanceService
{
    @Autowired
    private RuntimeService runtimeService;
    @Autowired
    private HistoryService historyService;
    @Autowired
    private RepositoryService repositoryService;
    @Autowired
    private TaskService taskService;
    @Autowired
    private FlowTaskService flowTaskService;
    @Autowired
    private FlowNotifyService flowNotifyService;

    /** 发起流程实例(支持 businessKey/名称/变量) */
    public ProcessInstance start(String definitionId, FlowInstanceStartDto dto)
    {
        Map<String, Object> variables = dto == null || dto.getVariables() == null
                ? new HashMap<>() : dto.getVariables();
        // 仅允许发起本租户已部署的流程定义
        long exists = repositoryService.createProcessDefinitionQuery()
                .processDefinitionId(definitionId)
                .processDefinitionTenantId(FlowTenantHelper.tenant())
                .count();
        if (exists == 0)
        {
            throw new ServiceException("流程定义不存在");
        }
        try
        {
            String username = FlowTenantHelper.userId();
            Authentication.setAuthenticatedUserId(username);
            // 发起人流程变量:待办列表按发起人筛选用(业务方已显式传入时保留)
            variables.putIfAbsent("initiator", username);
            ProcessInstanceBuilder builder = runtimeService.createProcessInstanceBuilder()
                    .processDefinitionId(definitionId)
                    .tenantId(FlowTenantHelper.tenant())
                    .variables(variables);
            if (dto != null && StringUtils.isNotEmpty(dto.getBusinessKey()))
            {
                builder.businessKey(dto.getBusinessKey());
            }
            if (dto != null && StringUtils.isNotEmpty(dto.getName()))
            {
                builder.name(dto.getName());
            }
            return builder.start();
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /** 撤回:发起人将运行中实例全部活动分支拉回发起人节点,修改后可重新提交 */
    public void withdraw(String processInstanceId, String comment)
    {
        String username = FlowTenantHelper.userId();
        HistoricProcessInstance instance = requireInstance(processInstanceId);
        if (instance.getEndTime() != null)
        {
            throw new ServiceException("流程已结束,无法撤回");
        }
        if (!isAdmin() && !username.equals(instance.getStartUserId()))
        {
            throw new ServiceException("仅发起人可撤回流程");
        }
        String initiatorActivityId = initiatorActivityId(processInstanceId);
        List<Task> activeTasks = taskService.createTaskQuery().processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant()).list();
        if (activeTasks.isEmpty())
        {
            throw new ServiceException("流程当前无待办任务,无法撤回");
        }
        if (activeTasks.stream().allMatch(t -> initiatorActivityId.equals(t.getTaskDefinitionKey())))
        {
            throw new ServiceException("流程已处于发起人节点,无需撤回");
        }
        if (flowTaskService.hasApprovalProcessed(processInstanceId, initiatorActivityId))
        {
            throw new ServiceException("已有审批人办理,无法撤回");
        }
        try
        {
            Authentication.setAuthenticatedUserId(username);
            taskService.addComment(null, processInstanceId, FlowTaskService.COMMENT_WITHDRAW,
                    StringUtils.isNotEmpty(comment) ? comment : "发起人撤回");
            flowTaskService.moveActiveActivitiesTo(processInstanceId, initiatorActivityId);
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /** 催办:发起人或管理员向当前办理人发送提醒(写入审批记录) */
    public void remind(String processInstanceId, String message)
    {
        String username = FlowTenantHelper.userId();
        HistoricProcessInstance instance = requireInstance(processInstanceId);
        if (instance.getEndTime() != null)
        {
            throw new ServiceException("流程已结束,无需催办");
        }
        if (!isAdmin() && !username.equals(instance.getStartUserId()))
        {
            throw new ServiceException("仅发起人或管理员可催办");
        }
        try
        {
            Authentication.setAuthenticatedUserId(username);
            taskService.addComment(null, processInstanceId, FlowTaskService.COMMENT_URGE,
                    StringUtils.isNotEmpty(message) ? message : "请尽快处理当前审批任务");
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
        // 同时写入消息中心,通知当前办理人
        flowNotifyService.send(processInstanceId, message);
    }

    /** 业务单据在发起人节点被修改后,把最新字段同步回流程变量 */
    public void syncVariables(String processInstanceId, Map<String, Object> variables)
    {
        if (StringUtils.isEmpty(processInstanceId) || variables == null || variables.isEmpty())
        {
            return;
        }
        runtimeService.setVariables(processInstanceId, variables);
    }

    /** 运行态流程图:定义 XML + 已完成/进行中节点 */
    public Map<String, Object> diagram(String processInstanceId)
    {
        HistoricProcessInstance instance = requireInstance(processInstanceId);
        String processDefinitionId = instance.getProcessDefinitionId();
        String xml;
        try (InputStream in = repositoryService.getProcessModel(processDefinitionId))
        {
            xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (Exception e)
        {
            throw new ServiceException("流程定义文件读取失败");
        }
        Set<String> active = new HashSet<>();
        if (instance.getEndTime() == null)
        {
            active.addAll(runtimeService.getActiveActivityIds(processInstanceId));
        }
        Set<String> finished = historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId).finished().list().stream()
                .map(HistoricActivityInstance::getActivityId)
                .collect(Collectors.toSet());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("xml", xml);
        result.put("active", new ArrayList<>(active));
        result.put("finished", new ArrayList<>(finished));
        result.put("finishedProcess", instance.getEndTime() != null);
        result.put("endTime", instance.getEndTime());
        return result;
    }

    /** 发起人节点(实例中最早完成的用户任务节点) */
    public String initiatorActivityId(String processInstanceId)
    {
        List<HistoricActivityInstance> activities = historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .activityType("userTask")
                .orderByHistoricActivityInstanceStartTime().asc().list();
        if (activities.isEmpty())
        {
            throw new ServiceException("未找到流程发起节点");
        }
        return activities.get(0).getActivityId();
    }

    public HistoricProcessInstance requireInstance(String processInstanceId)
    {
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .processInstanceTenantId(FlowTenantHelper.tenant())
                .singleResult();
        if (instance == null)
        {
            throw new ServiceException("流程实例不存在");
        }
        return instance;
    }

    private boolean isAdmin()
    {
        return FlowTenantHelper.isAdmin();
    }
}

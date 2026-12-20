package org.dromara.flowable.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.flowable.engine.HistoryService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.identitylink.api.IdentityLink;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.flowable.common.FlowTenantHelper;
import org.dromara.flowable.domain.FlowNotify;
import org.dromara.flowable.mapper.FlowNotifyMapper;

/**
 * 流程通知(催办):催办时写入消息中心,接收人为当前节点办理人/候选人/候选角色用户
 */
@Service
public class FlowNotifyService
{
    @Autowired
    private TaskService taskService;
    @Autowired
    private HistoryService historyService;
    @Autowired
    private FlowNotifyMapper notifyMapper;

    /** 发送催办通知(排除操作人本人;无接收人时静默跳过) */
    public void send(String processInstanceId, String message)
    {
        String sender = FlowTenantHelper.userId();
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .processInstanceTenantId(FlowTenantHelper.tenant()).singleResult();
        if (instance == null || instance.getEndTime() != null)
        {
            return;
        }
        List<Task> tasks = taskService.createTaskQuery().processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant()).list();
        Map<String, Set<String>> targets = new LinkedHashMap<>();
        for (Task task : tasks)
        {
            String nodeName = StringUtils.isNotEmpty(task.getName()) ? task.getName() : "当前节点";
            for (String receiver : notifyTargetsOf(task))
            {
                if (StringUtils.isEmpty(receiver) || receiver.equals(sender))
                {
                    continue;
                }
                targets.computeIfAbsent(receiver, key -> new LinkedHashSet<>()).add(nodeName);
            }
        }
        if (targets.isEmpty())
        {
            return;
        }
        String content = StringUtils.isNotEmpty(message) ? message : "请尽快处理当前审批任务";
        for (Map.Entry<String, Set<String>> entry : targets.entrySet())
        {
            FlowNotify notify = new FlowNotify();
            notify.setInstanceId(processInstanceId);
            notify.setProcessName(instance.getProcessDefinitionName());
            notify.setBusinessKey(instance.getBusinessKey());
            notify.setNodeName(String.join("、", entry.getValue()));
            notify.setSender(sender);
            notify.setReceiver(entry.getKey());
            notify.setContent(content);
            notifyMapper.insertFlowNotify(notify);
        }
    }

    /** 我的消息列表 */
    public List<FlowNotify> myList(String readFlag)
    {
        FlowNotify query = new FlowNotify();
        query.setReceiver(FlowTenantHelper.userId());
        query.setReadFlag(readFlag);
        return notifyMapper.selectNotifyList(query);
    }

    public int unreadCount()
    {
        return notifyMapper.selectUnreadCount(FlowTenantHelper.userId());
    }

    public void markRead(Long[] ids)
    {
        if (ids != null && ids.length > 0)
        {
            notifyMapper.markRead(FlowTenantHelper.userId(), ids);
        }
    }

    /** 任务的通知接收人:已签收取办理人,候选任务取候选人并解析候选角色 */
    private Set<String> notifyTargetsOf(Task task)
    {
        Set<String> users = new LinkedHashSet<>();
        if (StringUtils.isNotEmpty(task.getAssignee()))
        {
            users.add(task.getAssignee());
            return users;
        }
        List<String> roleKeys = new ArrayList<>();
        for (IdentityLink link : taskService.getIdentityLinksForTask(task.getId()))
        {
            if (StringUtils.isNotEmpty(link.getUserId()))
            {
                users.add(link.getUserId());
            }
            else if (StringUtils.isNotEmpty(link.getGroupId()))
            {
                // 候选组形如 租户ID:角色标识, 解析用户时回退为角色标识
                String groupId = link.getGroupId();
                String prefix = FlowTenantHelper.tenant() + FlowTenantHelper.GROUP_SEPARATOR;
                roleKeys.add(groupId.startsWith(prefix) ? groupId.substring(prefix.length()) : groupId);
            }
        }
        if (!roleKeys.isEmpty())
        {
            users.addAll(notifyMapper.selectUserIdsByRoleKeys(roleKeys));
        }
        return users;
    }
}

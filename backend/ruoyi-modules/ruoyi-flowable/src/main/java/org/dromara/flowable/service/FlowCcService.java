package org.dromara.flowable.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.flowable.common.engine.impl.identity.Authentication;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.dromara.system.domain.SysUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.flowable.common.FlowTenantHelper;
import org.dromara.flowable.domain.FlowCc;
import org.dromara.flowable.dto.FlowCcSendDto;
import org.dromara.flowable.mapper.FlowCcMapper;
import org.dromara.system.mapper.SysUserMapper;

/**
 * 流程抄送:发送 / 我的抄送 / 已读标记
 */
@Service
public class FlowCcService
{
    @Autowired
    private FlowCcMapper ccMapper;
    @Autowired
    private TaskService taskService;
    @Autowired
    private HistoryService historyService;
    @Autowired
    private RepositoryService repositoryService;
    @Autowired
    private FlowTaskService flowTaskService;
    @Autowired
    private SysUserMapper userMapper;

    /** 发送抄送:办理人/发起人/管理员把当前任务抄送给其他人 */
    public void send(String taskId, FlowCcSendDto dto)
    {
        String username = FlowTenantHelper.userId();
        Task task = flowTaskService.requireExistingTask(taskId);
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(task.getProcessInstanceId())
                .processInstanceTenantId(FlowTenantHelper.tenant()).singleResult();
        boolean admin = FlowTenantHelper.isAdmin();
        boolean initiator = instance != null && username.equals(instance.getStartUserId());
        if (!admin && !initiator && !flowTaskService.isOperable(task))
        {
            throw new ServiceException("无权抄送该任务");
        }
        Set<String> receivers = new LinkedHashSet<>();
        if (dto != null && dto.getReceivers() != null)
        {
            for (String receiver : dto.getReceivers())
            {
                if (StringUtils.isNotEmpty(receiver))
                {
                    receivers.add(receiver.trim());
                }
            }
        }
        receivers.remove(username);
        if (receivers.isEmpty())
        {
            throw new ServiceException("请选择抄送接收人");
        }
        for (String receiver : receivers)
        {
            requireActiveUser(receiver);
        }
        ProcessDefinition definition = repositoryService.getProcessDefinition(task.getProcessDefinitionId());
        String processName = definition == null ? null : definition.getName();
        String businessKey = instance == null ? null : instance.getBusinessKey();
        String content = dto == null || StringUtils.isEmpty(dto.getContent()) ? null : dto.getContent().trim();
        StringBuilder names = new StringBuilder();
        for (String receiver : receivers)
        {
            FlowCc cc = new FlowCc();
            cc.setInstanceId(task.getProcessInstanceId());
            cc.setProcessName(processName);
            cc.setBusinessKey(businessKey);
            cc.setTaskId(task.getId());
            cc.setNodeName(task.getName());
            cc.setSender(username);
            cc.setReceiver(receiver);
            cc.setContent(content);
            ccMapper.insertFlowCc(cc);
            names.append(names.length() == 0 ? "" : "、").append(receiver);
        }
        try
        {
            Authentication.setAuthenticatedUserId(username);
            taskService.addComment(taskId, task.getProcessInstanceId(), FlowTaskService.COMMENT_CC,
                    "抄送给 " + names + (content == null ? "" : "(" + content + ")"));
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /** 我的抄送列表(按接收人,可筛已读状态) */
    public List<FlowCc> myList(String readFlag)
    {
        FlowCc query = new FlowCc();
        query.setReceiver(FlowTenantHelper.userId());
        query.setReadFlag(StringUtils.isEmpty(readFlag) ? null : readFlag);
        return ccMapper.selectCcList(query);
    }

    /** 未读抄送数量 */
    public int unreadCount()
    {
        return ccMapper.selectUnreadCount(FlowTenantHelper.userId());
    }

    /** 标记已读(仅本人记录生效) */
    public void markRead(Long[] ids)
    {
        if (ids == null || ids.length == 0)
        {
            return;
        }
        ccMapper.markRead(FlowTenantHelper.userId(), ids);
    }

    private void requireActiveUser(String userId)
    {
        SysUser user = DataPermissionHelper.ignore(() -> userMapper.selectById(userId));
        if (user == null || !"0".equals(user.getStatus()))
        {
            throw new ServiceException("用户不存在或已停用: " + userId);
        }
    }
}

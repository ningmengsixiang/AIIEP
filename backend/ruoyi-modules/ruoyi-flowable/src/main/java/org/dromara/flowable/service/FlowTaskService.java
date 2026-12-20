package org.dromara.flowable.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.bpmn.model.MultiInstanceLoopCharacteristics;
import org.flowable.bpmn.model.UserTask;
import org.flowable.common.engine.api.FlowableTaskAlreadyClaimedException;
import org.flowable.common.engine.impl.identity.Authentication;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.ChangeActivityStateBuilder;
import org.flowable.engine.runtime.Execution;
import org.flowable.engine.task.Comment;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.flowable.task.api.history.HistoricTaskInstanceQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.flowable.common.FlowTenantHelper;
import org.dromara.flowable.dto.FlowNodeConfigDto;
import org.dromara.flowable.dto.FlowTaskAddSignDto;
import org.dromara.flowable.dto.FlowTaskCompleteDto;
import org.dromara.flowable.dto.FlowTaskRejectDto;
import org.dromara.flowable.dto.FlowTaskUserDto;
import org.dromara.flowable.mapper.FlowCcMapper;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.service.ISysRoleService;

/**
 * 流程任务中心:待办/已办查询、免领取办理、指派/转办/委派/加签、驳回、审批记录
 */
@Service
public class FlowTaskService
{
    /** 审批意见类型 */
    public static final String COMMENT_AGREE = "agree";
    public static final String COMMENT_REJECT = "reject";
    public static final String COMMENT_TRANSFER = "transfer";
    public static final String COMMENT_DELEGATE = "delegate";
    public static final String COMMENT_ASSIGN = "assign";
    public static final String COMMENT_ADDSIGN = "addsign";
    public static final String COMMENT_REMOVESIGN = "removeSign";
    public static final String COMMENT_URGE = "urge";
    public static final String COMMENT_REMIND = "remind";
    public static final String COMMENT_WITHDRAW = "withdraw";
    public static final String COMMENT_CC = "cc";
    public static final String COMMENT_BUDGET = "budget";
    public static final String COMMENT_ATTACH = "attach";

    /** 操作按钮中文名(节点配置校验提示用) */
    private static final Map<String, String> ACTION_LABELS = Map.of(
            "approve", "同意", "reject", "驳回", "transfer", "转办",
            "delegate", "委派", "addSign", "加签", "removeSign", "减签");

    @Autowired
    private TaskService taskService;
    @Autowired
    private HistoryService historyService;
    @Autowired
    private RuntimeService runtimeService;
    @Autowired
    private RepositoryService repositoryService;
    @Autowired
    private ISysRoleService roleService;
    @Autowired
    private SysUserMapper userMapper;
    @Autowired
    private FlowNodeConfigService nodeConfigService;
    @Autowired
    private FlowCcMapper ccMapper;
    /** 业务页签必填校验扩展(业务模块实现,避免流程模块反向依赖业务模块) */
    @Autowired(required = false)
    private List<FlowTabValidator> tabValidators;

    /* ------------------------------ 查询 ------------------------------ */

    /** 待办任务:分配给本人 / 本人为候选人(人) / 本人角色为候选组;支持流程名称/发起人/业务单号筛选 */
    public TableDataInfo todo(Integer pageNum, Integer pageSize, String processName, String startUser, String businessKey)
    {
        String username = FlowTenantHelper.userId();
        Set<String> groups = currentGroups();
        TaskQuery query = taskService.createTaskQuery().active()
                .taskTenantId(FlowTenantHelper.tenant())
                .orderByTaskCreateTime().desc();
        if (StringUtils.isNotEmpty(processName))
        {
            query.processDefinitionNameLike("%" + processName.trim() + "%");
        }
        if (StringUtils.isNotEmpty(startUser))
        {
            query.processVariableValueEquals("initiator", startUser.trim());
        }
        if (StringUtils.isNotEmpty(businessKey))
        {
            query.processInstanceBusinessKeyLike("%" + businessKey.trim() + "%");
        }
        if (!groups.isEmpty())
        {
            query.or()
                    .taskCandidateOrAssigned(username)
                    .taskCandidateGroupIn(new ArrayList<>(groups))
                    .endOr();
        }
        else
        {
            query.taskCandidateOrAssigned(username);
        }
        long total = query.count();
        List<Task> list = query.listPage((pageNum - 1) * pageSize, pageSize);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Task t : list)
        {
            rows.add(taskRow(t));
        }
        return buildTable(rows, total);
    }

    /** 已办任务:本人办理完成的;支持流程名称/发起人/业务单号筛选 */
    public TableDataInfo done(Integer pageNum, Integer pageSize, String processName, String startUser, String businessKey)
    {
        String username = FlowTenantHelper.userId();
        HistoricTaskInstanceQuery query = historyService.createHistoricTaskInstanceQuery()
                .taskTenantId(FlowTenantHelper.tenant())
                .taskAssignee(username)
                .finished()
                .orderByHistoricTaskInstanceEndTime().desc();
        if (StringUtils.isNotEmpty(processName))
        {
            query.processDefinitionNameLike("%" + processName.trim() + "%");
        }
        if (StringUtils.isNotEmpty(startUser))
        {
            query.processVariableValueEquals("initiator", startUser.trim());
        }
        if (StringUtils.isNotEmpty(businessKey))
        {
            query.processInstanceBusinessKeyLike("%" + businessKey.trim() + "%");
        }
        long total = query.count();
        List<HistoricTaskInstance> list = query.listPage((pageNum - 1) * pageSize, pageSize);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (HistoricTaskInstance t : list)
        {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", t.getId());
            row.put("name", t.getName());
            row.put("assignee", t.getAssignee());
            row.put("createTime", t.getCreateTime());
            row.put("endTime", t.getEndTime());
            row.put("processInstanceId", t.getProcessInstanceId());
            row.put("processDefinitionName", processDefinitionName(t.getProcessDefinitionId()));
            row.put("businessKey", businessKey(t.getProcessInstanceId()));
            row.put("deleteReason", t.getDeleteReason());
            row.put("result", taskResultLabel(t));
            rows.add(row);
        }
        return buildTable(rows, total);
    }

    /** 选人:按账号搜索可用用户(不做数据权限过滤,仅返回正常用户);无关键字返回全部(名称映射用) */
    public List<Map<String, Object>> users(String keyword)
    {
        boolean searching = StringUtils.isNotEmpty(keyword);
        List<SysUserVo> users = DataPermissionHelper.ignore(() -> userMapper.selectUserList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SysUser>()
                        .eq("status", "0")
                        .like(searching, "user_name", searching ? keyword.trim() : null)
                        .orderByAsc("user_id")));
        return users.stream().limit(searching ? 20 : Integer.MAX_VALUE).map(u -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userId", String.valueOf(u.getUserId()));
            row.put("nickName", u.getNickName());
            return row;
        }).collect(Collectors.toList());
    }

    /** 指定实例下处于某节点的活动任务 */
    public Task activeTaskOf(String processInstanceId, String taskDefinitionKey)
    {
        if (StringUtils.isEmpty(processInstanceId))
        {
            return null;
        }
        return taskService.createTaskQuery().processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant())
                .taskDefinitionKey(taskDefinitionKey).list().stream().findFirst().orElse(null);
    }

    /** 批量查询某节点的活动任务(用于列表"可编辑"判断) */
    public List<Task> activeTasksOf(Collection<String> processInstanceIds, String taskDefinitionKey)
    {
        if (processInstanceIds == null || processInstanceIds.isEmpty())
        {
            return List.of();
        }
        return taskService.createTaskQuery().processInstanceIdIn(new ArrayList<>(processInstanceIds))
                .taskTenantId(FlowTenantHelper.tenant())
                .taskDefinitionKey(taskDefinitionKey).list();
    }

    /**
     * 任务详情:活动任务(办理模式)优先,历史任务只读;按实例进入时取本人可办理的活动任务
     * 返回值含节点开放按钮、角色过滤后的业务页签与实例级操作标记
     */
    public Map<String, Object> detail(String taskId, String instanceId)
    {
        String username = FlowTenantHelper.userId();
        Set<String> roleKeys = currentRoleKeys();
        Task activeTask = null;
        HistoricTaskInstance historicTask = null;
        if (StringUtils.isNotEmpty(taskId))
        {
            activeTask = taskService.createTaskQuery().taskId(taskId)
                    .taskTenantId(FlowTenantHelper.tenant()).singleResult();
            if (activeTask == null)
            {
                historicTask = historyService.createHistoricTaskInstanceQuery().taskId(taskId)
                        .taskTenantId(FlowTenantHelper.tenant()).singleResult();
            }
        }
        else if (StringUtils.isNotEmpty(instanceId))
        {
            List<Task> activeTasks = taskService.createTaskQuery().processInstanceId(instanceId)
                    .taskTenantId(FlowTenantHelper.tenant())
                    .orderByTaskCreateTime().asc().list();
            activeTask = activeTasks.stream().filter(task -> operable(task, username, roleKeys))
                    .findFirst().orElse(activeTasks.isEmpty() ? null : activeTasks.get(0));
            if (activeTask == null)
            {
                historicTask = historyService.createHistoricTaskInstanceQuery()
                        .processInstanceId(instanceId)
                        .taskTenantId(FlowTenantHelper.tenant())
                        .orderByHistoricTaskInstanceEndTime().desc().list().stream()
                        .findFirst().orElse(null);
            }
        }
        if (activeTask == null && historicTask == null)
        {
            throw new ServiceException("任务不存在或已办理");
        }
        boolean active = activeTask != null;
        boolean operable = active && operable(activeTask, username, roleKeys);
        String processInstanceId = active ? activeTask.getProcessInstanceId() : historicTask.getProcessInstanceId();
        String processDefinitionId = active ? activeTask.getProcessDefinitionId()
                : historicTask.getProcessDefinitionId();
        String taskDefinitionKey = active ? activeTask.getTaskDefinitionKey() : historicTask.getTaskDefinitionKey();
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .processInstanceTenantId(FlowTenantHelper.tenant())
                .singleResult();
        if (instance == null)
        {
            throw new ServiceException("流程实例不存在");
        }
        boolean admin = isAdmin();
        boolean initiator = username.equals(instance.getStartUserId());
        List<HistoricTaskInstance> myFinishedTasks = historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId).taskAssignee(username)
                .taskTenantId(FlowTenantHelper.tenant()).list();
        boolean viewable = admin || operable || initiator
                || hasPermission("flow:instance:query")
                || !myFinishedTasks.isEmpty()
                || ccMapper.countByReceiver(processInstanceId, username) > 0;
        if (!viewable)
        {
            throw new ServiceException("无权查看该流程任务");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("active", active);
        result.put("operable", operable);
        result.put("initiator", initiator);
        result.put("task", active ? taskRow(activeTask) : historicTaskRow(historicTask));
        result.put("instance", instanceRow(instance));
        List<Task> currentTasks = taskService.createTaskQuery()
                .processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant())
                .orderByTaskCreateTime().asc().list();
        result.put("currentNodeNames", joinTaskNames(currentTasks));
        result.put("processDefinitionKey", processDefinitionKey(processDefinitionId));
        boolean multiInstance = isMultiInstanceNode(processDefinitionId, taskDefinitionKey);
        result.put("multiInstance", multiInstance);
        result.put("signers", multiInstance && operable ? nodeSigners(activeTask) : List.of());
        result.put("allowedActions",
                operable ? nodeConfigService.allowedActions(processDefinitionId, taskDefinitionKey) : List.of());
        // 页签并集:当前所选节点保留可写标记,本人办过的节点与管理员全量只读并入
        List<FlowNodeConfigDto.Tab> nodeTabs = new ArrayList<>(nodeConfigService.visibleTabs(
                processDefinitionId, taskDefinitionKey, roleKeys, admin));
        Set<String> tabKeys = nodeTabs.stream().map(FlowNodeConfigDto.Tab::getKey)
                .collect(Collectors.toSet());
        for (HistoricTaskInstance finishedTask : myFinishedTasks)
        {
            mergeReadonlyTabs(nodeTabs, tabKeys, nodeConfigService.visibleTabs(
                    finishedTask.getProcessDefinitionId(), finishedTask.getTaskDefinitionKey(), roleKeys, admin));
        }
        if (admin)
        {
            mergeReadonlyTabs(nodeTabs, tabKeys, nodeConfigService.allTabs(processDefinitionId));
        }
        result.put("nodeTabs", nodeTabs);
        // 实例级动作统一按实例状态与身份判定,与进入方式(taskId/instanceId)无关:
        // 撤回/催办=发起人或管理员;抄送=发起人/当前办理人/管理员;已办参与人一律只读
        // 撤回时机对齐钉钉/飞书:本轮提交后尚无审批人办结、且不在发起人节点
        boolean running = instance.getEndTime() == null;
        boolean withdrawable = false;
        boolean remindable = false;
        if (running && (admin || initiator))
        {
            String startActivityId = initiatorActivityId(processInstanceId);
            boolean atInitiatorNode = !currentTasks.isEmpty()
                    && currentTasks.stream().allMatch(t -> startActivityId.equals(t.getTaskDefinitionKey()));
            withdrawable = !atInitiatorNode && !hasApprovalProcessed(processInstanceId, startActivityId);
            remindable = !atInitiatorNode;
        }
        result.put("canWithdraw", withdrawable);
        result.put("canRemind", remindable);
        result.put("canCc", running && (admin || operable || initiator));
        // 抄送按活动任务落库:历史任务进入时指向实例当前活动任务
        result.put("activeTaskId", active ? activeTask.getId()
                : (currentTasks.isEmpty() ? null : currentTasks.get(0).getId()));
        result.put("rejectStrategy",
                active ? nodeConfigService.rejectStrategy(processDefinitionId, taskDefinitionKey) : "any");
        return result;
    }

    /** 页签并集:仅并入未出现的 key,统一强制只读(深拷贝,不修改节点配置缓存对象) */
    private void mergeReadonlyTabs(List<FlowNodeConfigDto.Tab> target, Set<String> existingKeys,
            List<FlowNodeConfigDto.Tab> extras)
    {
        for (FlowNodeConfigDto.Tab tab : extras)
        {
            if (!existingKeys.add(tab.getKey()))
            {
                continue;
            }
            FlowNodeConfigDto.Tab copy = new FlowNodeConfigDto.Tab();
            copy.setKey(tab.getKey());
            copy.setEditable(false);
            copy.setRoles(tab.getRoles() == null ? new ArrayList<>() : new ArrayList<>(tab.getRoles()));
            target.add(copy);
        }
    }

    /**
     * 批量查询本人可办理的活动任务(排除指定节点),processInstanceId → taskId
     * 用于业务列表展示"处理"入口
     */
    public Map<String, String> operableTaskMapOf(Collection<String> processInstanceIds,
            String excludeTaskDefinitionKey)
    {
        if (processInstanceIds == null || processInstanceIds.isEmpty())
        {
            return Map.of();
        }
        String username = FlowTenantHelper.userId();
        Set<String> roleKeys = currentRoleKeys();
        Map<String, String> result = new HashMap<>();
        List<Task> tasks = taskService.createTaskQuery()
                .processInstanceIdIn(new ArrayList<>(processInstanceIds))
                .taskTenantId(FlowTenantHelper.tenant()).list();
        for (Task task : tasks)
        {
            if (excludeTaskDefinitionKey != null
                    && excludeTaskDefinitionKey.equals(task.getTaskDefinitionKey()))
            {
                continue;
            }
            if (!result.containsKey(task.getProcessInstanceId()) && operable(task, username, roleKeys))
            {
                result.put(task.getProcessInstanceId(), task.getId());
            }
        }
        return result;
    }

    /**
     * 批量查询实例当前所在节点名称,processInstanceId → 节点名称
     * 用于业务列表状态列展示审批进度(并行分支的多个节点以"、"连接)
     */
    public Map<String, String> activeNodeNameMapOf(Collection<String> processInstanceIds)
    {
        if (processInstanceIds == null || processInstanceIds.isEmpty())
        {
            return Map.of();
        }
        Map<String, List<Task>> grouped = taskService.createTaskQuery()
                .processInstanceIdIn(new ArrayList<>(processInstanceIds))
                .taskTenantId(FlowTenantHelper.tenant())
                .orderByTaskCreateTime().asc().list().stream()
                .collect(Collectors.groupingBy(Task::getProcessInstanceId));
        Map<String, String> result = new HashMap<>();
        grouped.forEach((processInstanceId, tasks) -> result.put(processInstanceId, joinTaskNames(tasks)));
        return result;
    }

    /** 活动任务节点名称去重后以"、"连接(会签同节点只显示一次) */
    private String joinTaskNames(List<Task> tasks)
    {
        Set<String> names = new LinkedHashSet<>();
        for (Task task : tasks)
        {
            names.add(StringUtils.isNotEmpty(task.getName()) ? task.getName() : task.getTaskDefinitionKey());
        }
        return String.join("、", names);
    }

    /* ------------------------------ 办理 ------------------------------ */

    /** 办理任务:候选任务免签收直接办理(内部自动认领),意见写入审批记录 */
    public void complete(String taskId, FlowTaskCompleteDto dto)
    {
        String username = FlowTenantHelper.userId();
        Task task = requireOperableTask(taskId);
        assertActionAllowed(task, "approve");
        // 委派待确认仅交还任务不流转节点,不做可写页签必填校验
        if (task.getDelegationState() != org.flowable.task.api.DelegationState.PENDING)
        {
            assertRequiredTabsFilled(task);
        }
        String comment = dto == null ? null : dto.getComment();
        Map<String, Object> variables = dto == null || dto.getVariables() == null
                ? new HashMap<>() : dto.getVariables();
        try
        {
            Authentication.setAuthenticatedUserId(username);
            if (StringUtils.isNotEmpty(comment))
            {
                taskService.addComment(taskId, task.getProcessInstanceId(), COMMENT_AGREE, comment);
            }
            if (StringUtils.isEmpty(task.getAssignee()))
            {
                claimQuietly(taskId, username);
            }
            // 委派/前加签的任务:受托人办理完成时交还任务所有人(节点不流转)
            if (task.getDelegationState() == org.flowable.task.api.DelegationState.PENDING)
            {
                taskService.resolveTask(taskId, variables);
            }
            else
            {
                taskService.complete(taskId, variables);
            }
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /** 指派(管理员将任务直接分配给指定人,无需对方领取) */
    public void assign(String taskId, FlowTaskUserDto dto)
    {
        if (!isAdmin())
        {
            throw new ServiceException("仅管理员可指派任务");
        }
        Task task = requireExistingTask(taskId);
        String target = requireUser(dto);
        try
        {
            Authentication.setAuthenticatedUserId(FlowTenantHelper.userId());
            taskService.setAssignee(taskId, target);
            taskService.addComment(taskId, task.getProcessInstanceId(), COMMENT_ASSIGN, "指派给 " + target);
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /** 转办(办理人将任务移交他人) */
    public void transfer(String taskId, FlowTaskUserDto dto)
    {
        String username = FlowTenantHelper.userId();
        Task task = requireOperableTask(taskId);
        assertActionAllowed(task, "transfer");
        String target = requireUser(dto);
        try
        {
            Authentication.setAuthenticatedUserId(username);
            if (StringUtils.isEmpty(task.getAssignee()))
            {
                claimQuietly(taskId, username);
            }
            taskService.setAssignee(taskId, target);
            taskService.addComment(taskId, task.getProcessInstanceId(), COMMENT_TRANSFER,
                    "转办给 " + target + commentSuffix(dto.getComment()));
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /** 委派(办理人临时委托他人处理,处理后自动归还本人) */
    public void delegate(String taskId, FlowTaskUserDto dto)
    {
        String username = FlowTenantHelper.userId();
        Task task = requireOperableTask(taskId);
        assertActionAllowed(task, "delegate");
        String target = requireUser(dto);
        try
        {
            Authentication.setAuthenticatedUserId(username);
            if (StringUtils.isEmpty(task.getAssignee()))
            {
                claimQuietly(taskId, username);
            }
            taskService.setOwner(taskId, username);
            taskService.delegateTask(taskId, target);
            taskService.addComment(taskId, task.getProcessInstanceId(), COMMENT_DELEGATE,
                    "委派给 " + target + ",处理后退回本人确认" + commentSuffix(dto.getComment()));
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /**
     * 加签
     * - 会签(多实例)节点:动态追加会签参与人(真正加入本轮会签)
     * - 单签节点 before:前加签,委派语义,加签人处理后退回本人确认
     * - 单签节点 after:后加签,本人同意后任务转交加签人终审
     */
    public void addSign(String taskId, FlowTaskAddSignDto dto)
    {
        String username = FlowTenantHelper.userId();
        Task task = requireOperableTask(taskId);
        assertActionAllowed(task, "addSign");
        String target = StringUtils.isEmpty(dto.getUserId()) ? null : dto.getUserId().trim();
        if (StringUtils.isEmpty(target))
        {
            throw new ServiceException("请选择加签人");
        }
        if (target.equals(username))
        {
            throw new ServiceException("不能加签给本人");
        }
        requireActiveUser(target);
        boolean before = !"after".equals(dto.getPosition());
        try
        {
            Authentication.setAuthenticatedUserId(username);
            if (StringUtils.isEmpty(task.getAssignee()))
            {
                claimQuietly(taskId, username);
            }
            if (addMultiInstanceSigner(task, target))
            {
                taskService.addComment(taskId, task.getProcessInstanceId(), COMMENT_ADDSIGN,
                        "会签加签 " + target + commentSuffix(dto.getComment()));
                return;
            }
            if (before)
            {
                taskService.setOwner(taskId, username);
                taskService.delegateTask(taskId, target);
                taskService.addComment(taskId, task.getProcessInstanceId(), COMMENT_ADDSIGN,
                        "前加签给 " + target + ",加签人处理后退回本人确认" + commentSuffix(dto.getComment()));
            }
            else
            {
                taskService.setOwner(taskId, target);
                taskService.setAssignee(taskId, target);
                taskService.addComment(taskId, task.getProcessInstanceId(), COMMENT_ADDSIGN,
                        "本人同意,后加签给 " + target + " 终审" + commentSuffix(dto.getComment()));
            }
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /* ------------------------------ 减签 ------------------------------ */

    /** 减签:会签(多实例)节点动态移除一名其他参与人的待办 */
    public void removeSign(String taskId, FlowTaskUserDto dto)
    {
        String username = FlowTenantHelper.userId();
        Task task = requireOperableTask(taskId);
        assertActionAllowed(task, "removeSign");
        if (!isMultiInstanceNode(task.getProcessDefinitionId(), task.getTaskDefinitionKey()))
        {
            throw new ServiceException("仅会签节点支持减签");
        }
        String target = requireUser(dto);
        if (target.equals(username))
        {
            throw new ServiceException("不能移除自己的会签任务");
        }
        List<Task> nodeTasks = taskService.createTaskQuery()
                .processInstanceId(task.getProcessInstanceId())
                .taskTenantId(FlowTenantHelper.tenant())
                .taskDefinitionKey(task.getTaskDefinitionKey()).list();
        if (nodeTasks.size() <= 1)
        {
            throw new ServiceException("会签节点仅剩一名办理人,无法减签");
        }
        Task targetTask = nodeTasks.stream().filter(t -> target.equals(t.getAssignee()))
                .findFirst()
                .orElseThrow(() -> new ServiceException("该用户不是当前会签办理人"));
        try
        {
            Authentication.setAuthenticatedUserId(username);
            taskService.addComment(taskId, task.getProcessInstanceId(), COMMENT_REMOVESIGN,
                    "减签:移除会签人 " + target);
            runtimeService.deleteMultiInstanceExecution(targetTask.getExecutionId(), false);
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /* ------------------------------ 驳回 ------------------------------ */

    /** 可驳回的目标节点(依节点驳回策略:任意历史节点 / 上一节点 / 发起人) */
    public List<Map<String, Object>> rejectNodes(String taskId)
    {
        Task task = requireOperableTask(taskId);
        String strategy = nodeConfigService.rejectStrategy(task.getProcessDefinitionId(), task.getTaskDefinitionKey());
        return rejectTargets(task, strategy);
    }

    /** 按驳回策略计算目标节点列表(最近在前;策略节点的固定目标仅一项) */
    private List<Map<String, Object>> rejectTargets(Task task, String strategy)
    {
        if ("initiator".equals(strategy))
        {
            // 发起人节点:本实例最早的用户任务
            HistoricTaskInstance first = historyService.createHistoricTaskInstanceQuery()
                    .processInstanceId(task.getProcessInstanceId())
                    .taskTenantId(FlowTenantHelper.tenant())
                    .orderByHistoricTaskInstanceStartTime().asc()
                    .listPage(0, 1).stream().findFirst().orElse(null);
            if (first == null || first.getTaskDefinitionKey().equals(task.getTaskDefinitionKey()))
            {
                return List.of();
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("activityId", first.getTaskDefinitionKey());
            row.put("name", first.getName());
            return List.of(row);
        }
        List<HistoricActivityInstance> activities = historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(task.getProcessInstanceId())
                .activityType("userTask")
                .finished()
                .orderByHistoricActivityInstanceEndTime().desc()
                .list();        Map<String, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (HistoricActivityInstance activity : activities)
        {
            if (activity.getActivityId().equals(task.getTaskDefinitionKey()))
            {
                continue;
            }
            nodes.computeIfAbsent(activity.getActivityId(), key -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("activityId", key);
                row.put("name", activity.getActivityName());
                return row;
            });
            if ("previous".equals(strategy))
            {
                // 上一节点:最近一个已办结的其他用户任务节点
                break;
            }
        }
        return new ArrayList<>(nodes.values());
    }

    /** 驳回:将实例全部活动分支拉回目标节点(含并行分支),意见写入审批记录 */
    public void reject(String taskId, FlowTaskRejectDto dto)
    {
        String username = FlowTenantHelper.userId();
        Task task = requireOperableTask(taskId);
        assertActionAllowed(task, "reject");
        String target = dto == null ? null : dto.getTargetActivityId();
        if (StringUtils.isEmpty(target))
        {
            throw new ServiceException("请选择驳回目标节点");
        }
        if (target.equals(task.getTaskDefinitionKey()))
        {
            throw new ServiceException("不能驳回到当前节点");
        }
        String strategy = nodeConfigService.rejectStrategy(task.getProcessDefinitionId(), task.getTaskDefinitionKey());
        if (rejectTargets(task, strategy).stream().noneMatch(node -> target.equals(node.get("activityId"))))
        {
            throw new ServiceException("当前节点驳回策略不允许驳回到该节点");
        }
        BpmnModel model = repositoryService.getBpmnModel(task.getProcessDefinitionId());
        FlowElement element = model.getFlowElement(target);
        if (!(element instanceof UserTask))
        {
            throw new ServiceException("驳回目标节点不存在");
        }
        String pid = task.getProcessInstanceId();
        try
        {
            Authentication.setAuthenticatedUserId(username);
            // 免领取驳回时自动认领,保证操作记录归属本人(已办可见、审批记录署名准确)
            if (StringUtils.isEmpty(task.getAssignee()))
            {
                claimQuietly(taskId, username);
            }
            taskService.addComment(taskId, pid, COMMENT_REJECT,
                    StringUtils.isNotEmpty(dto.getComment()) ? dto.getComment()
                            : "驳回至「" + element.getName() + "」");
            moveActiveActivitiesTo(pid, target);
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /** 将实例的所有活动用户任务统一迁移到目标节点(并行分支一并收回) */
    public void moveActiveActivitiesTo(String processInstanceId, String targetActivityId)
    {
        List<Task> activeTasks = taskService.createTaskQuery().processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant()).list();
        if (activeTasks.isEmpty())
        {
            throw new ServiceException("流程当前无待办任务,无法流转");
        }
        Set<String> activityIds = activeTasks.stream().map(Task::getTaskDefinitionKey)
                .collect(Collectors.toCollection(HashSet::new));
        ChangeActivityStateBuilder builder = runtimeService.createChangeActivityStateBuilder()
                .processInstanceId(processInstanceId);
        boolean moved = false;
        for (String activityId : activityIds)
        {
            if (!activityId.equals(targetActivityId))
            {
                builder.moveActivityIdTo(activityId, targetActivityId);
                moved = true;
            }
        }
        if (!moved)
        {
            throw new ServiceException("流程已位于目标节点");
        }
        builder.changeState();
    }

    /* ------------------------------ 审批记录 ------------------------------ */

    /** 审批记录(按任务节点聚合,含意见与处理状态) */
    public List<Map<String, Object>> timeline(String processInstanceId)
    {
        List<HistoricTaskInstance> tasks = historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant())
                .orderByHistoricTaskInstanceStartTime().asc().list();
        Map<String, Map<String, Object>> rows = new LinkedHashMap<>();
        for (HistoricTaskInstance t : tasks)
        {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("taskId", t.getId());
            row.put("nodeName", t.getName());
            row.put("assignee", t.getAssignee());
            row.put("startTime", t.getCreateTime());
            row.put("endTime", t.getEndTime());
            row.put("status", t.getEndTime() == null ? "running" : "done");
            row.put("messages", new ArrayList<Map<String, Object>>());
            rows.put(t.getId(), row);
        }
        List<Map<String, Object>> timeline = new ArrayList<>(rows.values());
        for (Comment comment : taskService.getProcessInstanceComments(processInstanceId))
        {
            Map<String, Object> message = new LinkedHashMap<>();
            message.put("userId", comment.getUserId());
            message.put("type", comment.getType());
            message.put("message", comment.getFullMessage());
            message.put("time", comment.getTime());
            Map<String, Object> row = comment.getTaskId() == null ? null : rows.get(comment.getTaskId());
            if (row != null)
            {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> messages = (List<Map<String, Object>>) row.get("messages");
                messages.add(message);
            }
            else
            {
                // 流程级动态(撤回/催办等)
                Map<String, Object> dynamic = new LinkedHashMap<>();
                dynamic.put("taskId", null);
                dynamic.put("nodeName", "流程动态");
                dynamic.put("assignee", comment.getUserId());
                dynamic.put("startTime", comment.getTime());
                dynamic.put("endTime", null);
                dynamic.put("status", "comment");
                List<Map<String, Object>> messages = new ArrayList<>();
                messages.add(message);
                dynamic.put("messages", messages);
                timeline.add(dynamic);
            }
        }
        return timeline;
    }

    /* ------------------------------ 内部方法 ------------------------------ */

    private Map<String, Object> taskRow(Task task)
    {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", task.getId());
        row.put("name", task.getName());
        row.put("taskDefinitionKey", task.getTaskDefinitionKey());
        row.put("assignee", task.getAssignee());
        row.put("owner", task.getOwner());
        row.put("delegationState", task.getDelegationState() == null ? null
                : task.getDelegationState().name());
        row.put("createTime", task.getCreateTime());
        row.put("processInstanceId", task.getProcessInstanceId());
        row.put("processDefinitionId", task.getProcessDefinitionId());
        row.put("processDefinitionName", processDefinitionName(task.getProcessDefinitionId()));
        row.put("businessKey", businessKey(task.getProcessInstanceId()));
        row.put("startUserId", startUserId(task.getProcessInstanceId()));
        return row;
    }

    private Map<String, Object> historicTaskRow(HistoricTaskInstance task)
    {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", task.getId());
        row.put("name", task.getName());
        row.put("taskDefinitionKey", task.getTaskDefinitionKey());
        row.put("assignee", task.getAssignee());
        row.put("owner", task.getOwner());
        row.put("createTime", task.getCreateTime());
        row.put("endTime", task.getEndTime());
        row.put("processInstanceId", task.getProcessInstanceId());
        row.put("processDefinitionId", task.getProcessDefinitionId());
        row.put("processDefinitionName", processDefinitionName(task.getProcessDefinitionId()));
        row.put("businessKey", businessKey(task.getProcessInstanceId()));
        row.put("startUserId", startUserId(task.getProcessInstanceId()));
        row.put("deleteReason", task.getDeleteReason());
        row.put("result", taskResultLabel(task));
        return row;
    }

    private Map<String, Object> instanceRow(HistoricProcessInstance instance)
    {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", instance.getId());
        row.put("name", instance.getName());
        row.put("businessKey", instance.getBusinessKey() == null ? "" : instance.getBusinessKey());
        row.put("processDefinitionId", instance.getProcessDefinitionId());
        row.put("processDefinitionKey", processDefinitionKey(instance.getProcessDefinitionId()));
        row.put("processDefinitionName", processDefinitionName(instance.getProcessDefinitionId()));
        row.put("processDefinitionVersion", instance.getProcessDefinitionVersion());
        row.put("startUserId", instance.getStartUserId());
        row.put("startTime", instance.getStartTime());
        row.put("endTime", instance.getEndTime());
        row.put("deleteReason", instance.getDeleteReason());
        return row;
    }

    private String processDefinitionKey(String processDefinitionId)
    {
        if (StringUtils.isEmpty(processDefinitionId))
        {
            return "";
        }
        ProcessDefinition definition = repositoryService.getProcessDefinition(processDefinitionId);
        return definition == null ? "" : definition.getKey();
    }

    /** 当前登录人是否持有指定权限(用于流程实例级只读查看放行) */
    private boolean hasPermission(String permission)
    {
        Set<String> permissions = LoginHelper.getLoginUser().getMenuPermission();
        return permissions != null
                && (permissions.contains("*:*:*") || permissions.contains(permission));
    }

    /** 办理/转办等操作的任务校验:本人办理人、候选人或管理员 */
    public Task requireOperableTask(String taskId)
    {
        Task task = requireExistingTask(taskId);
        if (operable(task, FlowTenantHelper.userId(), currentRoleKeys()))
        {
            return task;
        }
        throw new ServiceException("无权操作该任务");
    }

    /** 当前登录人是否可以办理指定任务(抄送等旁路动作判断用) */
    public boolean isOperable(Task task)
    {
        return operable(task, FlowTenantHelper.userId(), currentRoleKeys());
    }

    /** 流程实例查看权限校验(管理员/实例查询权限/发起人/可办理/历史办理人/抄送接收人) */
    public void assertViewable(String processInstanceId)
    {
        String username = FlowTenantHelper.userId();
        if (isAdmin() || hasPermission("flow:instance:query"))
        {
            return;
        }
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .processInstanceTenantId(FlowTenantHelper.tenant())
                .singleResult();
        if (instance == null)
        {
            throw new ServiceException("流程实例不存在");
        }
        if (username.equals(instance.getStartUserId()))
        {
            return;
        }
        Set<String> roleKeys = currentRoleKeys();
        boolean operableActive = taskService.createTaskQuery().processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant()).list()
                .stream().anyMatch(task -> operable(task, username, roleKeys));
        if (operableActive)
        {
            return;
        }
        long participated = historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId).taskAssignee(username)
                .taskTenantId(FlowTenantHelper.tenant()).count();
        if (participated > 0 || ccMapper.countByReceiver(processInstanceId, username) > 0)
        {
            return;
        }
        throw new ServiceException("无权查看该流程任务");
    }

    /**
     * 业务页签可写校验:返回当前登录人在该实例上的可办理任务,
     * 要求节点配置中该页签 editable=true(按角色过滤后判定)
     */
    public Task requireEditableTabTask(String processInstanceId, String tabKey)
    {
        String username = FlowTenantHelper.userId();
        Set<String> roleKeys = currentRoleKeys();
        boolean admin = isAdmin();
        List<Task> tasks = taskService.createTaskQuery().processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant())
                .orderByTaskCreateTime().asc().list();
        for (Task task : tasks)
        {
            if (!operable(task, username, roleKeys))
            {
                continue;
            }
            boolean editable = nodeConfigService
                    .visibleTabs(task.getProcessDefinitionId(), task.getTaskDefinitionKey(), roleKeys, admin)
                    .stream()
                    .anyMatch(tab -> tabKey.equals(tab.getKey()) && Boolean.TRUE.equals(tab.getEditable()));
            if (editable)
            {
                return task;
            }
        }
        throw new ServiceException("当前节点未开放该页签的编辑权限");
    }

    /** 追加一条审批记录(业务侧页签写操作留痕) */
    public void addComment(String taskId, String processInstanceId, String type, String message)
    {
        try
        {
            Authentication.setAuthenticatedUserId(FlowTenantHelper.userId());
            taskService.addComment(taskId, processInstanceId, type, message);
        }
        finally
        {
            Authentication.setAuthenticatedUserId(null);
        }
    }

    /** 任务是否可由指定用户办理(管理员 / 本人签收 / 候选人) */
    private boolean operable(Task task, String username, Set<String> roleKeys)
    {
        if (isAdmin())
        {
            return true;
        }
        if (username.equals(task.getAssignee()))
        {
            return true;
        }
        return StringUtils.isEmpty(task.getAssignee()) && isCandidate(task, username, roleKeys);
    }

    /** 按节点配置校验操作按钮(approve / reject / transfer / delegate / addSign) */
    private void assertActionAllowed(Task task, String action)
    {
        if (!nodeConfigService.allowedActions(task.getProcessDefinitionId(), task.getTaskDefinitionKey())
                .contains(action))
        {
            throw new ServiceException("当前节点未开启「"
                    + ACTION_LABELS.getOrDefault(action, action) + "」操作");
        }
    }

    /** 可写业务页签的必填校验:节点上 editable 的页签交由对应业务校验器判定是否已填写 */
    private void assertRequiredTabsFilled(Task task)
    {
        List<String> requiredKeys = nodeConfigService
                .nodeConfig(task.getProcessDefinitionId(), task.getTaskDefinitionKey())
                .getTabs().stream()
                .filter(tab -> Boolean.TRUE.equals(tab.getEditable()))
                .map(FlowNodeConfigDto.Tab::getKey)
                .collect(Collectors.toList());
        if (requiredKeys.isEmpty() || tabValidators == null)
        {
            return;
        }
        String key = businessKey(task.getProcessInstanceId());
        for (String tabKey : requiredKeys)
        {
            for (FlowTabValidator validator : tabValidators)
            {
                if (tabKey.equals(validator.tabKey()))
                {
                    validator.assertFilled(key, task.getProcessInstanceId());
                }
            }
        }
    }

    public Task requireExistingTask(String taskId)
    {
        Task task = taskService.createTaskQuery().taskId(taskId)
                .taskTenantId(FlowTenantHelper.tenant()).singleResult();
        if (task == null)
        {
            throw new ServiceException("任务不存在或已办理");
        }
        return task;
    }

    /** 发起人节点(实例中最早开始的用户任务节点) */
    private String initiatorActivityId(String processInstanceId)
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

    /** 本轮提交后是否已有审批人办结(发起人节点任务不计,钉钉/飞书式撤回时机) */
    public boolean hasApprovalProcessed(String processInstanceId, String initiatorActivityId)
    {
        List<HistoricTaskInstance> finishedTasks = historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId)
                .taskTenantId(FlowTenantHelper.tenant())
                .finished()
                .orderByHistoricTaskInstanceEndTime().desc().list();
        Date lastSubmitAt = null;
        for (HistoricTaskInstance task : finishedTasks)
        {
            if (initiatorActivityId.equals(task.getTaskDefinitionKey()))
            {
                lastSubmitAt = task.getEndTime();
                break;
            }
        }
        for (HistoricTaskInstance task : finishedTasks)
        {
            if (initiatorActivityId.equals(task.getTaskDefinitionKey()))
            {
                continue;
            }
            if (lastSubmitAt == null
                    || (task.getEndTime() != null && task.getEndTime().after(lastSubmitAt)))
            {
                return true;
            }
        }
        return false;
    }

    private boolean isCandidate(Task task, String username, Set<String> roleKeys)
    {
        if (taskService.createTaskQuery().taskId(task.getId()).taskCandidateUser(username).count() > 0)
        {
            return true;
        }
        return !roleKeys.isEmpty()
                && taskService.createTaskQuery().taskId(task.getId())
                        .taskCandidateGroupIn(roleKeys.stream().map(FlowTenantHelper::group).toList()).count() > 0;
    }

    private void claimQuietly(String taskId, String username)
    {
        try
        {
            taskService.claim(taskId, username);
        }
        catch (FlowableTaskAlreadyClaimedException e)
        {
            throw new ServiceException("任务已被他人签收,请刷新待办列表");
        }
    }

    /** 会签(多实例)节点动态追加会签人,成功返回 true */
    private boolean addMultiInstanceSigner(Task task, String userId)
    {
        if (!isMultiInstanceNode(task.getProcessDefinitionId(), task.getTaskDefinitionKey()))
        {
            return false;
        }
        BpmnModel model = repositoryService.getBpmnModel(task.getProcessDefinitionId());
        UserTask userTask = (UserTask) model.getFlowElement(task.getTaskDefinitionKey());
        MultiInstanceLoopCharacteristics characteristics = (MultiInstanceLoopCharacteristics) userTask
                .getLoopCharacteristics();
        Execution execution = runtimeService.createExecutionQuery().executionId(task.getExecutionId()).singleResult();
        if (execution == null || StringUtils.isEmpty(execution.getParentId()))
        {
            return false;
        }
        // 任务的父执行即多实例根(is_mi_root=1),而 AddMultiInstanceExecutionCmd 要求传入多实例根的执行父级(流程实例执行)
        Execution miRoot = runtimeService.createExecutionQuery().executionId(execution.getParentId()).singleResult();
        if (miRoot == null || StringUtils.isEmpty(miRoot.getParentId()))
        {
            return false;
        }
        String elementVariable = StringUtils.isNotEmpty(characteristics.getElementVariable())
                ? characteristics.getElementVariable() : "assignee";
        Map<String, Object> variables = new HashMap<>();
        variables.put(elementVariable, userId);
        runtimeService.addMultiInstanceExecution(task.getTaskDefinitionKey(), miRoot.getParentId(), variables);
        return true;
    }

    /** 节点是否为会签(多实例)用户任务 */
    public boolean isMultiInstanceNode(String processDefinitionId, String taskDefinitionKey)
    {
        BpmnModel model = repositoryService.getBpmnModel(processDefinitionId);
        if (model == null)
        {
            return false;
        }
        FlowElement element = model.getFlowElement(taskDefinitionKey);
        return element instanceof UserTask
                && ((UserTask) element).getLoopCharacteristics() instanceof MultiInstanceLoopCharacteristics;
    }

    /** 会签节点当前全部参与人(任务级,用于减签选择) */
    private List<Map<String, Object>> nodeSigners(Task activeTask)
    {
        List<Map<String, Object>> signers = new ArrayList<>();
        if (activeTask == null)
        {
            return signers;
        }
        for (Task task : taskService.createTaskQuery()
                .processInstanceId(activeTask.getProcessInstanceId())
                .taskTenantId(FlowTenantHelper.tenant())
                .taskDefinitionKey(activeTask.getTaskDefinitionKey()).list())
        {
            Map<String, Object> signer = new LinkedHashMap<>();
            signer.put("taskId", task.getId());
            signer.put("userId", task.getAssignee());
            signers.add(signer);
        }
        return signers;
    }

    private String requireUser(FlowTaskUserDto dto)
    {
        String target = dto == null || StringUtils.isEmpty(dto.getUserId()) ? null : dto.getUserId().trim();
        if (StringUtils.isEmpty(target))
        {
            throw new ServiceException("请选择目标用户");
        }
        requireActiveUser(target);
        return target;
    }

    private void requireActiveUser(String userId)
    {
        SysUser user = DataPermissionHelper.ignore(() -> userMapper.selectById(userId));
        if (user == null || !"0".equals(user.getStatus()))
        {
            throw new ServiceException("用户不存在或已停用");
        }
    }

    private Set<String> currentRoleKeys()
    {
        return new HashSet<>(roleService.selectRolePermissionByUserId(LoginHelper.getUserId()));
    }

    /** 当前登录人的候选组(租户前缀 + 角色标识) */
    private Set<String> currentGroups()
    {
        Set<String> groups = new HashSet<>();
        for (String roleKey : currentRoleKeys())
        {
            groups.add(FlowTenantHelper.group(roleKey));
        }
        return groups;
    }

    private boolean isAdmin()
    {
        return FlowTenantHelper.isAdmin();
    }

    private String commentSuffix(String comment)
    {
        return StringUtils.isEmpty(comment) ? "" : "(" + comment.trim() + ")";
    }

    private String processDefinitionName(String processDefinitionId)
    {
        if (StringUtils.isEmpty(processDefinitionId))
        {
            return "";
        }
        ProcessDefinition definition = repositoryService.getProcessDefinition(processDefinitionId);
        return definition == null ? "" : String.valueOf(definition.getName());
    }

    private String businessKey(String processInstanceId)
    {
        if (StringUtils.isEmpty(processInstanceId))
        {
            return "";
        }
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .processInstanceTenantId(FlowTenantHelper.tenant())
                .singleResult();
        return instance == null || instance.getBusinessKey() == null ? "" : instance.getBusinessKey();
    }

    private String startUserId(String processInstanceId)
    {
        if (StringUtils.isEmpty(processInstanceId))
        {
            return "";
        }
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .processInstanceTenantId(FlowTenantHelper.tenant())
                .singleResult();
        return instance == null ? "" : String.valueOf(instance.getStartUserId());
    }

    /** 已办结果:驳回意见优先,其次按任务结束原因归类为中文 */
    private String taskResultLabel(HistoricTaskInstance task)
    {
        String reason = task.getDeleteReason();
        if (reason == null || "completed".equalsIgnoreCase(reason))
        {
            return "已完成";
        }
        if (reason.startsWith("Change activity to "))
        {
            return taskService.getTaskComments(task.getId(), COMMENT_REJECT).isEmpty() ? "已流转" : "已驳回";
        }
        return reason;
    }

    private TableDataInfo buildTable(List<?> rows, long total)
    {
        TableDataInfo table = new TableDataInfo();
        table.setRows(rows);
        table.setTotal(total);
        table.setCode(200);
        table.setMsg("查询成功");
        return table;
    }
}

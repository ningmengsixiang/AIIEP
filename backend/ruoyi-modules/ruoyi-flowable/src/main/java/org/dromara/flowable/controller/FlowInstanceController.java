package org.dromara.flowable.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.flowable.common.FlowTenantHelper;
import org.dromara.flowable.dto.FlowInstanceStartDto;
import org.dromara.flowable.service.FlowInstanceService;
import org.dromara.flowable.service.FlowTaskService;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.history.HistoricProcessInstanceQuery;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程实例(发起、查询、撤回、催办、流程图、审批记录、终止)
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/flow/instance")
public class FlowInstanceController extends BaseController {

    private final RuntimeService runtimeService;
    private final HistoryService historyService;
    private final FlowInstanceService flowInstanceService;
    private final FlowTaskService flowTaskService;

    @SaCheckPermission("flow:instance:list")
    @GetMapping("/list")
    public TableDataInfo<Map<String, Object>> list(@RequestParam(required = false) Boolean finished,
            @RequestParam(required = false) Boolean myOnly,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        HistoricProcessInstanceQuery query = historyService.createHistoricProcessInstanceQuery()
                .processInstanceTenantId(FlowTenantHelper.tenant())
                .orderByProcessInstanceStartTime().desc();
        if (Boolean.TRUE.equals(myOnly)) {
            // 已发任务:仅当前登录人发起的实例
            query.startedBy(FlowTenantHelper.userId());
        }
        if (Boolean.TRUE.equals(finished)) {
            query.finished();
        } else if (Boolean.FALSE.equals(finished)) {
            query.unfinished();
        }
        long total = query.count();
        List<HistoricProcessInstance> list = query.listPage((pageNum - 1) * pageSize, pageSize);
        List<Map<String, Object>> rows = new ArrayList<>();
        List<String> runningIds = new ArrayList<>();
        for (HistoricProcessInstance hi : list) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", hi.getId());
            row.put("name", hi.getName());
            row.put("businessKey", hi.getBusinessKey());
            row.put("processDefinitionName", hi.getProcessDefinitionName());
            row.put("processDefinitionKey", hi.getProcessDefinitionKey());
            row.put("processDefinitionVersion", hi.getProcessDefinitionVersion());
            row.put("startUserId", hi.getStartUserId());
            row.put("startTime", hi.getStartTime());
            row.put("endTime", hi.getEndTime());
            row.put("deleteReason", hi.getDeleteReason());
            rows.add(row);
            if (hi.getEndTime() == null) {
                runningIds.add(hi.getId());
            }
        }
        // 运行中实例回填当前流程节点(状态列展示审批进度)
        Map<String, String> nodeNames = flowTaskService.activeNodeNameMapOf(runningIds);
        for (Map<String, Object> row : rows) {
            String nodeName = nodeNames.get((String) row.get("id"));
            if (nodeName != null) {
                row.put("currentNodeName", nodeName);
            }
        }
        return new TableDataInfo<>(rows, total);
    }

    /** 发起流程实例(支持 businessKey/名称/变量,业务单据经 businessKey 关联流程) */
    @SaCheckPermission("flow:instance:start")
    @PostMapping("/start/{definitionId}")
    public R<Map<String, Object>> start(@PathVariable String definitionId,
            @RequestBody(required = false) FlowInstanceStartDto dto) {
        ProcessInstance instance = flowInstanceService.start(definitionId, dto);
        return R.ok("流程已发起", Map.of("id", instance.getId()));
    }

    /** 实例详情(含任务节点与业务标识) */
    @SaCheckPermission("flow:instance:query")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable String id) {
        HistoricProcessInstance hi = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(id)
                .processInstanceTenantId(FlowTenantHelper.tenant())
                .singleResult();
        if (hi == null) {
            return R.fail("流程实例不存在");
        }
        List<HistoricTaskInstance> tasks = historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(id)
                .taskTenantId(FlowTenantHelper.tenant())
                .orderByHistoricTaskInstanceStartTime().asc().list();
        List<Map<String, Object>> taskRows = new ArrayList<>();
        for (HistoricTaskInstance t : tasks) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", t.getId());
            row.put("name", t.getName());
            row.put("taskDefinitionKey", t.getTaskDefinitionKey());
            row.put("assignee", t.getAssignee());
            row.put("startTime", t.getCreateTime());
            row.put("endTime", t.getEndTime());
            row.put("deleteReason", t.getDeleteReason());
            taskRows.add(row);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", hi.getId());
        data.put("name", hi.getName());
        data.put("businessKey", hi.getBusinessKey());
        data.put("processDefinitionName", hi.getProcessDefinitionName());
        data.put("startUserId", hi.getStartUserId());
        data.put("startTime", hi.getStartTime());
        data.put("endTime", hi.getEndTime());
        data.put("deleteReason", hi.getDeleteReason());
        data.put("tasks", taskRows);
        return R.ok(data);
    }

    /** 撤回:发起人将运行中流程拉回发起人节点,修改后可重新提交 */
    @SaCheckPermission("flow:task:withdraw")
    @PostMapping("/withdraw/{id}")
    public R<Void> withdraw(@PathVariable String id,
            @RequestParam(required = false) String comment) {
        flowInstanceService.withdraw(id, comment);
        return R.ok("已撤回");
    }

    /** 催办:发起人或管理员提醒当前办理人(写入审批记录) */
    @SaCheckPermission("flow:task:remind")
    @PostMapping("/remind/{id}")
    public R<Void> remind(@PathVariable String id,
            @RequestParam(required = false) String message) {
        flowInstanceService.remind(id, message);
        return R.ok("已催办");
    }

    /** 运行态流程图(定义 XML + 已完成/进行中节点) */
    @SaCheckPermission(value = {"flow:instance:query", "flow:task:todo"}, mode = SaMode.OR)
    @GetMapping("/diagram/{id}")
    public R<Map<String, Object>> diagram(@PathVariable String id) {
        return R.ok(Map.of("diagram", flowInstanceService.diagram(id)));
    }

    /** 审批记录(按任务节点聚合的意见时间线) */
    @SaCheckPermission(value = {"flow:instance:query", "flow:task:todo"}, mode = SaMode.OR)
    @GetMapping("/timeline/{id}")
    public R<Map<String, Object>> timeline(@PathVariable String id) {
        return R.ok(Map.of("rows", flowTaskService.timeline(id)));
    }

    /** 终止运行中的实例(保留历史,流程图与审批记录可继续查看) */
    @SaCheckPermission("flow:instance:remove")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable String id) {
        ProcessInstance instance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(id)
                .processInstanceTenantId(FlowTenantHelper.tenant())
                .singleResult();
        if (instance == null) {
            return R.fail("流程不存在或已结束");
        }
        runtimeService.deleteProcessInstance(id, "管理员终止");
        return R.ok();
    }
}

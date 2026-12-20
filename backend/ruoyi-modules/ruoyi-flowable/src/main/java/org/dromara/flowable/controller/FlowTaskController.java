package org.dromara.flowable.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.flowable.dto.FlowCcSendDto;
import org.dromara.flowable.dto.FlowTaskAddSignDto;
import org.dromara.flowable.dto.FlowTaskCompleteDto;
import org.dromara.flowable.dto.FlowTaskRejectDto;
import org.dromara.flowable.dto.FlowTaskUserDto;
import org.dromara.flowable.service.FlowCcService;
import org.dromara.flowable.service.FlowTaskService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 流程任务(待办 / 已办 / 办理 / 指派 / 转办 / 委派 / 加签 / 驳回)
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/flow/task")
public class FlowTaskController extends BaseController {

    private final FlowTaskService flowTaskService;
    private final FlowCcService flowCcService;

    /** 待办任务(免领取:候选人可直接办理;含业务标识;支持流程名称/发起人/业务单号筛选) */
    @SaCheckPermission("flow:task:todo")
    @GetMapping("/todo")
    public TableDataInfo<Map<String, Object>> todo(@RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String processName,
            @RequestParam(required = false) String startUser,
            @RequestParam(required = false) String businessKey) {
        return flowTaskService.todo(pageNum, pageSize, processName, startUser, businessKey);
    }

    /** 已办任务(支持流程名称/发起人/业务单号筛选) */
    @SaCheckPermission("flow:task:done")
    @GetMapping("/done")
    public TableDataInfo<Map<String, Object>> done(@RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String processName,
            @RequestParam(required = false) String startUser,
            @RequestParam(required = false) String businessKey) {
        return flowTaskService.done(pageNum, pageSize, processName, startUser, businessKey);
    }

    /** 任务详情(活动任务办理模式 / 历史任务只读;taskId 与 instanceId 二选一) */
    @SaCheckPermission(value = {"flow:task:todo", "flow:task:done", "flow:task:my", "flow:instance:list"},
            mode = SaMode.OR)
    @GetMapping("/detail")
    public R<Map<String, Object>> detail(@RequestParam(required = false) String taskId,
            @RequestParam(required = false) String instanceId) {
        if (StringUtils.isEmpty(taskId) && StringUtils.isEmpty(instanceId)) {
            return R.fail("缺少任务或实例标识");
        }
        return R.ok(flowTaskService.detail(taskId, instanceId));
    }

    /** 转办/加签选人 */
    @SaCheckPermission("flow:task:todo")
    @GetMapping("/users")
    public R<Map<String, Object>> users(@RequestParam(required = false) String keyword) {
        List<Map<String, Object>> rows = flowTaskService.users(keyword);
        return R.ok(Map.of("rows", rows));
    }

    /** 办理任务(候选任务免签收直接办理,意见写入审批记录) */
    @SaCheckPermission("flow:task:todo")
    @PostMapping("/complete/{taskId}")
    public R<Void> complete(@PathVariable String taskId,
            @RequestBody(required = false) FlowTaskCompleteDto dto) {
        flowTaskService.complete(taskId, dto);
        return R.ok("办理完成");
    }

    /** 指派(管理员直接分配任务,无需对方领取) */
    @SaCheckPermission("flow:task:assign")
    @PostMapping("/assign/{taskId}")
    public R<Void> assign(@PathVariable String taskId, @RequestBody FlowTaskUserDto dto) {
        flowTaskService.assign(taskId, dto);
        return R.ok("已指派");
    }

    /** 转办 */
    @SaCheckPermission("flow:task:transfer")
    @PostMapping("/transfer/{taskId}")
    public R<Void> transfer(@PathVariable String taskId, @RequestBody FlowTaskUserDto dto) {
        flowTaskService.transfer(taskId, dto);
        return R.ok("已转办");
    }

    /** 委派(处理后退回本人确认) */
    @SaCheckPermission("flow:task:delegate")
    @PostMapping("/delegate/{taskId}")
    public R<Void> delegate(@PathVariable String taskId, @RequestBody FlowTaskUserDto dto) {
        flowTaskService.delegate(taskId, dto);
        return R.ok("已委派");
    }

    /** 加签(前加签/后加签;会签节点动态追加会签人) */
    @SaCheckPermission("flow:task:addsign")
    @PostMapping("/addSign/{taskId}")
    public R<Void> addSign(@PathVariable String taskId, @RequestBody FlowTaskAddSignDto dto) {
        flowTaskService.addSign(taskId, dto);
        return R.ok("已加签");
    }

    /** 减签(会签节点动态移除参与人) */
    @SaCheckPermission("flow:task:removesign")
    @PostMapping("/removeSign/{taskId}")
    public R<Void> removeSign(@PathVariable String taskId, @RequestBody FlowTaskUserDto dto) {
        flowTaskService.removeSign(taskId, dto);
        return R.ok("已减签");
    }

    /** 抄送(办理人/发起人/管理员把当前任务抄送给其他人) */
    @SaCheckPermission("flow:task:cc")
    @PostMapping("/cc/{taskId}")
    public R<Void> cc(@PathVariable String taskId, @RequestBody FlowCcSendDto dto) {
        flowCcService.send(taskId, dto);
        return R.ok("已抄送");
    }

    /** 可驳回的目标节点(本人已办理过的历史节点) */
    @SaCheckPermission("flow:task:reject")
    @GetMapping("/rejectNodes/{taskId}")
    public R<Map<String, Object>> rejectNodes(@PathVariable String taskId) {
        return R.ok(Map.of("rows", flowTaskService.rejectNodes(taskId)));
    }

    /** 驳回(拉回目标节点,并行分支一并收回) */
    @SaCheckPermission("flow:task:reject")
    @PostMapping("/reject/{taskId}")
    public R<Void> reject(@PathVariable String taskId, @RequestBody FlowTaskRejectDto dto) {
        flowTaskService.reject(taskId, dto);
        return R.ok("已驳回");
    }
}

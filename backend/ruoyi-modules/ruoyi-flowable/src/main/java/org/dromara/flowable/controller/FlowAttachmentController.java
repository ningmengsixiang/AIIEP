package org.dromara.flowable.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.file.FileUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.flowable.domain.FlowAttachment;
import org.dromara.flowable.service.FlowAttachmentService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

/**
 * 流程审批附件(上传/列表/下载/删除)
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/flow/attachment")
public class FlowAttachmentController extends BaseController {

    private final FlowAttachmentService flowAttachmentService;

    /** 上传附件到当前任务(写入审批记录) */
    @SaCheckPermission(value = {"flow:task:todo", "flow:task:done", "flow:task:my",
            "flow:instance:list", "flow:cc:list", "flow:notify:list"}, mode = SaMode.OR)
    @Log(title = "流程附件", businessType = BusinessType.INSERT)
    @PostMapping("/upload/{taskId}")
    public R<FlowAttachment> upload(@PathVariable String taskId,
            @RequestParam("file") MultipartFile file) {
        return R.ok("上传成功", flowAttachmentService.upload(taskId, file));
    }

    /** 实例附件列表 */
    @SaCheckPermission(value = {"flow:task:todo", "flow:task:done", "flow:task:my",
            "flow:instance:list", "flow:cc:list", "flow:notify:list"}, mode = SaMode.OR)
    @GetMapping("/list/{instanceId}")
    public R<Map<String, Object>> list(@PathVariable String instanceId) {
        List<FlowAttachment> rows = flowAttachmentService.list(instanceId);
        return R.ok(Map.of("rows", rows));
    }

    /** 下载附件(流式,附件存在且实例可见) */
    @SaCheckPermission(value = {"flow:task:todo", "flow:task:done", "flow:task:my",
            "flow:instance:list", "flow:cc:list", "flow:notify:list"}, mode = SaMode.OR)
    @GetMapping("/download/{id}")
    public void download(@PathVariable Long id, HttpServletResponse response) throws IOException {
        FlowAttachment attachment = flowAttachmentService.requireViewable(id);
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        FileUtils.setAttachmentResponseHeader(response, attachment.getFileName());
        Files.copy(flowAttachmentService.diskPath(attachment), response.getOutputStream());
    }

    /** 删除附件(上传人或管理员) */
    @SaCheckPermission(value = {"flow:task:todo", "flow:task:done", "flow:task:my",
            "flow:instance:list", "flow:cc:list", "flow:notify:list"}, mode = SaMode.OR)
    @Log(title = "流程附件", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        flowAttachmentService.delete(ids);
        return R.ok("附件已删除");
    }
}

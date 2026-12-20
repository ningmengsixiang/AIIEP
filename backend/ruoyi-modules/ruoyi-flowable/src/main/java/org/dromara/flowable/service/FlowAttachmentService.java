package org.dromara.flowable.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.flowable.engine.HistoryService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.flowable.common.FlowTenantHelper;
import org.dromara.flowable.domain.FlowAttachment;
import org.dromara.flowable.mapper.FlowAttachmentMapper;

/**
 * 流程审批附件:任务办理人/发起人/管理员可上传,加入审批记录;实例可见人可下载
 */
@Service
public class FlowAttachmentService
{
    /** 允许的附件类型(图片/文档/压缩包) */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "bmp", "webp",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt",
            "zip", "rar", "7z");

    /** 附件存储根目录(本地磁盘,可按部署环境覆盖) */
    @Value("${flow.attachment-path:./data/flow-attachments}")
    private String attachmentPath;

    @Autowired
    private HistoryService historyService;
    @Autowired
    private FlowTaskService flowTaskService;
    @Autowired
    private FlowAttachmentMapper attachmentMapper;

    /** 上传附件(校验审核权限与文件类型,写入审批记录) */
    public FlowAttachment upload(String taskId, MultipartFile file)
    {
        Task task = flowTaskService.requireExistingTask(taskId);
        requireUploadPermission(task);
        if (file == null || file.isEmpty())
        {
            throw new ServiceException("请选择要上传的文件");
        }
        String originalName = StringUtils.isNotEmpty(file.getOriginalFilename())
                ? file.getOriginalFilename() : "附件";
        String extension = StringUtils.substringAfterLast(originalName, ".");
        extension = extension == null ? "" : extension.toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension))
        {
            throw new ServiceException("不支持的附件类型: " + originalName);
        }
        String relativeDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        // Undertow 的 transferTo 会移走临时文件,元数据必须先取,否则 getSize/getContentType 抛 NoSuchFileException
        long fileSize = file.getSize();
        String contentType = file.getContentType();
        try
        {
            Path dir = Paths.get(attachmentPath, relativeDir.split("/"));
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(storedName).toAbsolutePath().toFile());
        }
        catch (IOException e)
        {
            throw new ServiceException("附件保存失败");
        }
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(task.getProcessInstanceId())
                .processInstanceTenantId(FlowTenantHelper.tenant()).singleResult();
        String username = FlowTenantHelper.userId();
        FlowAttachment attachment = new FlowAttachment();
        attachment.setInstanceId(task.getProcessInstanceId());
        attachment.setTaskId(taskId);
        attachment.setProcessName(instance == null ? null : instance.getProcessDefinitionName());
        attachment.setBusinessKey(instance == null ? null : instance.getBusinessKey());
        attachment.setNodeName(task.getName());
        attachment.setFileName(originalName);
        attachment.setFilePath(relativeDir + "/" + storedName);
        attachment.setFileSize(fileSize);
        attachment.setContentType(contentType);
        attachment.setUploader(username);
        attachmentMapper.insertFlowAttachment(attachment);
        flowTaskService.addComment(taskId, task.getProcessInstanceId(),
                FlowTaskService.COMMENT_ATTACH, "上传附件:" + originalName);
        return attachment;
    }

    /** 实例附件列表(实例可见人) */
    public List<FlowAttachment> list(String instanceId)
    {
        flowTaskService.assertViewable(instanceId);
        return attachmentMapper.selectAttachmentList(instanceId);
    }

    /** 下载前校验:附件存在且当前登录人可查看所属实例 */
    public FlowAttachment requireViewable(Long id)
    {
        FlowAttachment attachment = attachmentMapper.selectAttachmentById(id);
        if (attachment == null)
        {
            throw new ServiceException("附件不存在或已删除");
        }
        flowTaskService.assertViewable(attachment.getInstanceId());
        return attachment;
    }

    /** 删除附件(上传人本人或管理员),同时清理磁盘文件 */
    public void delete(Long[] ids)
    {
        if (ids == null)
        {
            return;
        }
        String username = FlowTenantHelper.userId();
        boolean admin = FlowTenantHelper.isAdmin();
        for (Long id : ids)
        {
            FlowAttachment attachment = attachmentMapper.selectAttachmentById(id);
            if (attachment == null)
            {
                continue;
            }
            if (!admin && !username.equals(attachment.getUploader()))
            {
                throw new ServiceException("仅上传人或管理员可删除附件");
            }
            attachmentMapper.deleteAttachmentByIds(new Long[] { id });
            deleteDiskFile(attachment.getFilePath());
        }
    }

    /** 附件的磁盘绝对路径 */
    public Path diskPath(FlowAttachment attachment)
    {
        if (StringUtils.isEmpty(attachment.getFilePath()))
        {
            throw new ServiceException("附件路径无效");
        }
        return Paths.get(attachmentPath).resolve(attachment.getFilePath()).toAbsolutePath().normalize();
    }

    private void requireUploadPermission(Task task)
    {
        String username = FlowTenantHelper.userId();
        boolean admin = FlowTenantHelper.isAdmin();
        if (admin || flowTaskService.isOperable(task))
        {
            return;
        }
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(task.getProcessInstanceId())
                .processInstanceTenantId(FlowTenantHelper.tenant()).singleResult();
        if (instance != null && username.equals(instance.getStartUserId()))
        {
            return;
        }
        throw new ServiceException("仅任务办理人、发起人或管理员可上传附件");
    }

    private void deleteDiskFile(String relativePath)
    {
        if (StringUtils.isEmpty(relativePath))
        {
            return;
        }
        try
        {
            Files.deleteIfExists(Paths.get(attachmentPath).resolve(relativePath).toAbsolutePath().normalize());
        }
        catch (IOException ignored)
        {
            // 磁盘文件已被手动清理时忽略
        }
    }
}

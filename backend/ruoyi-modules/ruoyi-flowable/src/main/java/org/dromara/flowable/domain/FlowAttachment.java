package org.dromara.flowable.domain;

import org.dromara.common.tenant.core.TenantEntity;

/**
 * 流程审批附件 flow_attachment
 */
public class FlowAttachment extends TenantEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 流程实例ID */
    private String instanceId;

    /** 来源任务ID */
    private String taskId;

    /** 流程名称(上传时快照) */
    private String processName;

    /** 业务单号(上传时快照) */
    private String businessKey;

    /** 节点名称 */
    private String nodeName;

    /** 原始文件名 */
    private String fileName;

    /** 存储路径(/profile/flow/...) */
    private String filePath;

    /** 文件大小(字节) */
    private Long fileSize;

    /** 文件类型(MIME) */
    private String contentType;

    /** 上传人登录名 */
    private String uploader;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getInstanceId()
    {
        return instanceId;
    }

    public void setInstanceId(String instanceId)
    {
        this.instanceId = instanceId;
    }

    public String getTaskId()
    {
        return taskId;
    }

    public void setTaskId(String taskId)
    {
        this.taskId = taskId;
    }

    public String getProcessName()
    {
        return processName;
    }

    public void setProcessName(String processName)
    {
        this.processName = processName;
    }

    public String getBusinessKey()
    {
        return businessKey;
    }

    public void setBusinessKey(String businessKey)
    {
        this.businessKey = businessKey;
    }

    public String getNodeName()
    {
        return nodeName;
    }

    public void setNodeName(String nodeName)
    {
        this.nodeName = nodeName;
    }

    public String getFileName()
    {
        return fileName;
    }

    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }

    public String getFilePath()
    {
        return filePath;
    }

    public void setFilePath(String filePath)
    {
        this.filePath = filePath;
    }

    public Long getFileSize()
    {
        return fileSize;
    }

    public void setFileSize(Long fileSize)
    {
        this.fileSize = fileSize;
    }

    public String getContentType()
    {
        return contentType;
    }

    public void setContentType(String contentType)
    {
        this.contentType = contentType;
    }

    public String getUploader()
    {
        return uploader;
    }

    public void setUploader(String uploader)
    {
        this.uploader = uploader;
    }
}

package org.dromara.flowable.domain;

import java.util.Date;

import org.dromara.common.tenant.core.TenantEntity;

/**
 * 流程抄送 flow_cc(一条记录对应一名接收人)
 */
public class FlowCc extends TenantEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 流程实例ID */
    private String instanceId;

    /** 流程名称(发送时快照) */
    private String processName;

    /** 业务单号(发送时快照) */
    private String businessKey;

    /** 来源任务ID */
    private String taskId;

    /** 抄送节点名称 */
    private String nodeName;

    /** 发送人登录名 */
    private String sender;

    /** 接收人登录名 */
    private String receiver;

    /** 抄送说明 */
    private String content;

    /** 已读标志(0未读 1已读) */
    private String readFlag;

    /** 阅读时间 */
    private Date readTime;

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

    public String getTaskId()
    {
        return taskId;
    }

    public void setTaskId(String taskId)
    {
        this.taskId = taskId;
    }

    public String getNodeName()
    {
        return nodeName;
    }

    public void setNodeName(String nodeName)
    {
        this.nodeName = nodeName;
    }

    public String getSender()
    {
        return sender;
    }

    public void setSender(String sender)
    {
        this.sender = sender;
    }

    public String getReceiver()
    {
        return receiver;
    }

    public void setReceiver(String receiver)
    {
        this.receiver = receiver;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public String getReadFlag()
    {
        return readFlag;
    }

    public void setReadFlag(String readFlag)
    {
        this.readFlag = readFlag;
    }

    public Date getReadTime()
    {
        return readTime;
    }

    public void setReadTime(Date readTime)
    {
        this.readTime = readTime;
    }
}

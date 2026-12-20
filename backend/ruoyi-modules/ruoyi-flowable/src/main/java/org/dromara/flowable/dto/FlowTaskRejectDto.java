package org.dromara.flowable.dto;

/**
 * 任务驳回提交体
 */
public class FlowTaskRejectDto
{
    /** 驳回目标节点 activityId(取自驳回目标候选接口) */
    private String targetActivityId;

    /** 驳回意见 */
    private String comment;

    public String getTargetActivityId()
    {
        return targetActivityId;
    }

    public void setTargetActivityId(String targetActivityId)
    {
        this.targetActivityId = targetActivityId;
    }

    public String getComment()
    {
        return comment;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }
}

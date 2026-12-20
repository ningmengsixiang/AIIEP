package org.dromara.flowable.dto;

import java.util.Map;

/**
 * 办理任务提交体
 */
public class FlowTaskCompleteDto
{
    /** 审批意见(写入审批记录) */
    private String comment;

    /** 流程变量(可空) */
    private Map<String, Object> variables;

    public String getComment()
    {
        return comment;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }

    public Map<String, Object> getVariables()
    {
        return variables;
    }

    public void setVariables(Map<String, Object> variables)
    {
        this.variables = variables;
    }
}

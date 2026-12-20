package org.dromara.flowable.dto;

import java.util.Map;

/**
 * 发起流程实例提交体(业务单据通过 businessKey 关联流程)
 */
public class FlowInstanceStartDto
{
    /** 业务标识(如采购申请单号) */
    private String businessKey;

    /** 实例名称(展示用,如单据标题) */
    private String name;

    /** 流程变量 */
    private Map<String, Object> variables;

    public String getBusinessKey()
    {
        return businessKey;
    }

    public void setBusinessKey(String businessKey)
    {
        this.businessKey = businessKey;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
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

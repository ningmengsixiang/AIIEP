package org.dromara.flowable.dto;

import java.util.List;

/**
 * 抄送提交体
 */
public class FlowCcSendDto
{
    /** 接收人登录名列表 */
    private List<String> receivers;

    /** 抄送说明(可空) */
    private String content;

    public List<String> getReceivers()
    {
        return receivers;
    }

    public void setReceivers(List<String> receivers)
    {
        this.receivers = receivers;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }
}

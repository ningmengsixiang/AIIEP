package org.dromara.flowable.dto;

/**
 * 任务转办/委派/指派提交体
 */
public class FlowTaskUserDto
{
    /** 目标用户登录名 */
    private String userId;

    /** 说明(可空) */
    private String comment;

    public String getUserId()
    {
        return userId;
    }

    public void setUserId(String userId)
    {
        this.userId = userId;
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

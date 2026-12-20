package org.dromara.flowable.dto;

/**
 * 任务加签提交体
 */
public class FlowTaskAddSignDto
{
    /** 加签人登录名 */
    private String userId;

    /** 加签位置:before=前加签(先由加签人处理,再退回本人确认) after=后加签(本人同意后由加签人终审) */
    private String position;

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

    public String getPosition()
    {
        return position;
    }

    public void setPosition(String position)
    {
        this.position = position;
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

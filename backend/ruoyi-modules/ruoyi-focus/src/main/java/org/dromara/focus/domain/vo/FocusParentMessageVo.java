package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/** 家长端站内消息 / 待办 */
@Data
public class FocusParentMessageVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    /** 类型（bind 绑定 / grant 授权 / access 访问 / system 系统） */
    private String type;
    private String typeLabel;
    private String title;
    private String content;
    private Date time;
    private Boolean read;
    /** 前端跳转目标（hash 路由） */
    private String link;
    /** 静默时段内仅站内展示、不触发模板提醒（T34） */
    private Boolean quietSuppressed;
}
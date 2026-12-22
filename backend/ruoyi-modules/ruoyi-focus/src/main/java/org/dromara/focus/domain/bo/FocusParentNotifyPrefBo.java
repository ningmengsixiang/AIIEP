package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/** 家长端提醒偏好入参（PUT /api/parent/me/notify-pref） */
@Data
public class FocusParentNotifyPrefBo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 是否开启提醒 */
    private Boolean enabled;

    /** 频率（immediate 实时 / daily 每日 / weekly 每周） */
    private String frequency;

    /** 静默开始（HH:mm） */
    private String quietStart;

    /** 静默结束（HH:mm） */
    private String quietEnd;

    /** 站内消息开关 */
    private Boolean inappEnabled;

    /** 模板消息开关 */
    private Boolean templateEnabled;
}
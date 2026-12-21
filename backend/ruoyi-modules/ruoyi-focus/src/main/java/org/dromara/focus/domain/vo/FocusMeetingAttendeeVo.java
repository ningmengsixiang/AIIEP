package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 团队会议参会人（响应解析后的 attendees_json 元素）
 *
 * @author aiep-focus
 */
@Data
public class FocusMeetingAttendeeVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 姓名 */
    private String name;

    /** 角色 / 身份 */
    private String role;

    /** 是否签到 */
    private Boolean attended;
}
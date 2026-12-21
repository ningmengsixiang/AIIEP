package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 团队会议参会人入参（attendees_json 元素：{name, role, attended}）
 *
 * @author aiep-focus
 */
@Data
public class FocusMeetingAttendeeBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 姓名 */
    @NotBlank(message = "参会人姓名不能为空")
    @Size(max = 50, message = "参会人姓名不能超过 50 字")
    private String name;

    /** 角色 / 身份 */
    @Size(max = 50, message = "参会人角色不能超过 50 字")
    private String role;

    /** 是否签到（手工勾选，默认未签到） */
    private Boolean attended;
}
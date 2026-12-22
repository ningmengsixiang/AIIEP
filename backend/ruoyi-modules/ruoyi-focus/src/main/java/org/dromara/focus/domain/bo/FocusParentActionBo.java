package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 家长端二次确认动作入参（解绑 / 设主监护人 / 撤回 / 续期 / 注销） */
@Data
public class FocusParentActionBo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 二次确认标记 */
    private Boolean confirm;

    /** 原因 / 说明 */
    @Size(max = 500, message = "原因不能超过 500 字")
    private String reason;

    /** 续期天数（1–30，受总跨度 30 天约束） */
    @Min(value = 1, message = "续期天数须为 1–30 天")
    @Max(value = 30, message = "续期天数须为 1–30 天")
    private Integer additionalDays;
}
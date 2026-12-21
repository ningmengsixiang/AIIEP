package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 儿童状态动作入参（pause / resume / close / archive / invalidate）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildActionBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 原因（pause / close 必填；invalidate 建议填写） */
    @Size(max = 200, message = "原因不能超过 200 字")
    private String reason;

    /** 归档时：档案完整性检查未通过是否确认忽略（true 则强制归档并留痕） */
    private Boolean ignoreIncomplete;
}
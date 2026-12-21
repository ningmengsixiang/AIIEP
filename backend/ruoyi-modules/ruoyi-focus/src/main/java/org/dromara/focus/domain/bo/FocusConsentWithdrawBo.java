package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 撤回知情同意入参（POST /focus/consent/{id}/withdraw）
 *
 * @author aiep-focus
 */
@Data
public class FocusConsentWithdrawBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 撤回原因（必填） */
    @NotBlank(message = "撤回原因不能为空")
    @Size(max = 200, message = "撤回原因不能超过 200 字")
    private String reason;
}
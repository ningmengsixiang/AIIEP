package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 取消转介入参（POST /focus/referral/{id}/cancel）
 *
 * @author aiep-focus
 */
@Data
public class FocusReferralCancelBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 取消原因（写入审计 before/after，原转介原因保留不变） */
    @NotBlank(message = "取消原因不能为空")
    @Size(max = 500, message = "取消原因不能超过 500 字")
    private String reason;
}
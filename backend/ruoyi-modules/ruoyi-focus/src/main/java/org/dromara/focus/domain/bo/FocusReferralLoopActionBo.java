package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** 转介动作原因 / 关闭类型 */
@Data
public class FocusReferralLoopActionBo {
    @Size(max = 500, message = "原因不能超过500字")
    private String reason;
    private String closeType;
    private Long operatorId;
}

package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;
/** 共享授权动作 */
@Data
public class FocusShareGrantActionBo {
    @Size(max = 500, message = "原因不能超过500字")
    private String reason;
    private Integer additionalDays;
}

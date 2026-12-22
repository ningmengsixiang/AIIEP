package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 家长取消自己的督导预约入参 */
@Data
public class FocusSupervisionCancelBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "取消原因不能为空")
    @Size(max = 500, message = "取消原因不能超过500字")
    private String reason;
}

package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 指导库上下架动作入参（T33） */
@Data
public class FocusGuidanceReasonBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "下架原因不能为空")
    @Size(max = 500, message = "原因不能超过500字")
    private String reason;
}

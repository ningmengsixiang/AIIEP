package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 家庭观察复核 / 退回入参（T33） */
@Data
public class FocusFamilyObservationReviewBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择复核结果")
    private Boolean pass;

    @NotBlank(message = "复核意见不能为空")
    @Size(max = 500, message = "复核意见不能超过500字")
    private String comment;
}

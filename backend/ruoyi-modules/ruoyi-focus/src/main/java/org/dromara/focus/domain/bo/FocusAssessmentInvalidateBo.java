package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 评估作废入参（POST /focus/assessment/{id}/invalidate，F3.9 / R10）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentInvalidateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 作废原因 */
    @NotBlank(message = "作废原因不能为空")
    @Size(max = 500, message = "作废原因不能超过 500 字")
    private String reason;
}

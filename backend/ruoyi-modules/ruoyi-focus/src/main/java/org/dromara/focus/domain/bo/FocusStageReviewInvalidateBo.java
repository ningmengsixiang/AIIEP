package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 作废阶段评量入参（POST /focus/stage-review/{id}/invalidate）
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewInvalidateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 作废原因 */
    @Size(max = 500, message = "作废原因不能超过 500 字")
    private String reason;
}
package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;
/** 发起复评参数 */
@Data
public class FocusEvalRefReassessmentBo {
    @Size(max = 500, message = "复评说明不能超过500字")
    private String purpose;
}

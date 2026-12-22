package org.dromara.focus.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class FocusEvalReassessmentVo extends FocusEvalReferenceVo {
    private String newAssessmentNo;
}

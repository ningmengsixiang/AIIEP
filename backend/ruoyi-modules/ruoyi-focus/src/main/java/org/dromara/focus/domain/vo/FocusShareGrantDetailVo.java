package org.dromara.focus.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class FocusShareGrantDetailVo extends FocusShareGrantVo {
    private List<FocusDataAccessLogVo> accessLogs;
    private List<FocusEvalReferenceVo> evalRefs;
}

package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
/** 新增评估复用引用 */
@Data
public class FocusEvalRefCreateBo {
    @NotNull(message = "共享授权不能为空")
    private Long grantId;
    @NotNull(message = "来源评估不能为空")
    private Long sourceAssessmentId;
    @Size(max = 500, message = "用途不能超过500字")
    private String purpose;
}

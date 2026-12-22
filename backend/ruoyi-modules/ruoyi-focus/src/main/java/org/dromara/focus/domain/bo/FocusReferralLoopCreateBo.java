package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 创建转介草稿 */
@Data
public class FocusReferralLoopCreateBo {
    @NotNull(message = "接收机构不能为空")
    private Long childId;
    @NotBlank(message = "接收机构不能为空")
    private String toTenantId;
    private String sourceType;
    private Long sourceScreenId;
    private Long sourceReferralId;
    private String shareScope;
    @NotNull(message = "共享期限不能为空")
    private Integer shareDays;
    @NotBlank(message = "转介用途不能为空")
    @Size(max = 500, message = "转介用途不能超过500字")
    private String purpose;
}

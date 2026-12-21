package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 创建跨机构只读授权入参（POST /focus/data-grant，F0.4 / AC-13）
 *
 * @author aiep-focus
 */
@Data
public class FocusDataGrantCreateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 儿童ID（本租户儿童） */
    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 接收方租户编号 */
    @NotBlank(message = "接收机构不能为空")
    @Size(max = 20, message = "接收机构租户编号不能超过 20 位")
    private String toTenantId;

    /** 授权范围位串（1 档案摘要 2 评估 4 计划 8 报告，可组合） */
    @NotNull(message = "授权范围不能为空")
    @Min(value = 1, message = "至少选择一项授权范围")
    private Integer scopes;

    /** 授权天数（1–30 天） */
    @NotNull(message = "授权天数不能为空")
    @Min(value = 1, message = "授权天数不得少于 1 天")
    @Max(value = 30, message = "授权天数不得超过 30 天")
    private Integer days;

    /** 授权原因 */
    @Size(max = 200, message = "授权原因不能超过 200 字")
    private String reason;
}
package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 新增主索引挂接入参（POST /focus/platform/global-index/{id}/links）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexLinkBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 机构租户编号 */
    @NotBlank(message = "机构租户编号不能为空")
    @Size(max = 20, message = "机构租户编号不能超过 20 位")
    private String tenantId;

    /** 机构内儿童ID */
    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 来源（1筛查 2机构建档 3学校；默认 2 机构建档） */
    private String sourceType;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;
}
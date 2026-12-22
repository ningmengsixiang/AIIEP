package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 拆分挂接入参（POST /focus/platform/global-index/split）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexSplitBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 待拆分挂接ID（focus_child_index_link.id） */
    @NotNull(message = "挂接ID不能为空")
    private Long linkId;

    /** 拆分原因（必填，写入审计） */
    @NotBlank(message = "拆分原因不能为空")
    @Size(max = 500, message = "拆分原因不能超过 500 字")
    private String reason;
}
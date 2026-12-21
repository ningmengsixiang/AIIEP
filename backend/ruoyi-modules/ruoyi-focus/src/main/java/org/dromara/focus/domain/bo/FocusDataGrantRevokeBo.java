package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 撤销跨机构授权入参（POST /focus/data-grant/{id}/revoke）
 *
 * @author aiep-focus
 */
@Data
public class FocusDataGrantRevokeBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 撤销原因 */
    @NotBlank(message = "撤销原因不能为空")
    @Size(max = 200, message = "撤销原因不能超过 200 字")
    private String reason;
}
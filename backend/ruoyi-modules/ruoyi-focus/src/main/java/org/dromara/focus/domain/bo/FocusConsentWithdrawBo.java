package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 撤回知情同意入参（POST /focus/consent/{id}/withdraw）
 *
 * @author aiep-focus
 */
@Data
public class FocusConsentWithdrawBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 撤回原因（必填） */
    @NotBlank(message = "撤回原因不能为空")
    @Size(max = 200, message = "撤回原因不能超过 200 字")
    private String reason;

    /**
     * 单项撤回的范围位（可选）。为空 → 整条撤回；传值（1/2/4/8/16/32/64/128/256/512）→
     * 仅撤回该项，剩余同意项继续有效，撤回记录写入 scope_withdraw_json 并按位联动停采 / 停用 / 删视频 / 停任务。
     */
    private Integer scopeBit;
}
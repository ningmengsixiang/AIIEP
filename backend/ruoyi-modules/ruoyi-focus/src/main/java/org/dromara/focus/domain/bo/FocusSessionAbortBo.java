package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 训练场次中止入参（POST /focus/session/{id}/abort、POST /focus/child-api/session/{sessionId}/abort）。
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionAbortBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 中止原因 */
    @NotBlank(message = "中止原因不能为空")
    @Size(max = 200, message = "中止原因不能超过 200 字")
    private String reason;

    /** 结束时间（yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd HH:mm；缺省服务端当前时间） */
    @Size(max = 30, message = "结束时间格式不合法")
    private String endTime;
}
package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 训练场次完成入参（POST /focus/session/{id}/finish、POST /focus/child-api/session/{sessionId}/finish）。
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionFinishBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 结束时间（yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd HH:mm；缺省服务端当前时间） */
    @Size(max = 30, message = "结束时间格式不合法")
    private String endTime;

    /** 训练指标（completion / accuracy / rounds / avgReactionMs / prompts 等） */
    private Map<String, Object> metrics;

    /** 备注（可选，覆盖原备注） */
    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}
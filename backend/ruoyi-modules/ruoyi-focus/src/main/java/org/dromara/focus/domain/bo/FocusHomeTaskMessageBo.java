package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 家长在已点评任务下追加留言入参 */
@Data
public class FocusHomeTaskMessageBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "留言内容不能为空")
    @Size(max = 1000, message = "留言内容不能超过1000字")
    private String content;
}

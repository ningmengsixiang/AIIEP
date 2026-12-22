package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 家长端绑定儿童入参（POST /api/parent/bind） */
@Data
public class FocusParentBindBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "绑定码不能为空")
    @Size(max = 64, message = "绑定码格式不正确")
    private String code;

    /** 绑定方式（1邀请码 2二维码 3治疗师派发；留空取绑定码登记来源） */
    private String source;
}
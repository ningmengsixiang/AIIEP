package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/** 家长端发送验证码入参（POST /api/parent/auth/send-code） */
@Data
public class FocusParentSendCodeBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "请输入正确的 11 位手机号")
    private String phone;

    /** 图形验证码 UUID（开启图形验证时必填） */
    private String captchaUuid;

    /** 图形验证码 */
    private String captchaCode;
}
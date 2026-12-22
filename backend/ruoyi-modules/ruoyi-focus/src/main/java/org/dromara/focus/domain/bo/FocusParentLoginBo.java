package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/** 家长端验证码登录入参（POST /api/parent/auth/login） */
@Data
public class FocusParentLoginBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "请输入正确的 11 位手机号")
    private String phone;

    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "请输入 6 位数字验证码")
    private String code;

    /** 是否已勾选隐私政策与个人信息收集清单 */
    private Boolean privacyAgreed;
}
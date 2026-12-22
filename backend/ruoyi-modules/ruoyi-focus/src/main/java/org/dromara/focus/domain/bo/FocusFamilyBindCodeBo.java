package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/** 管理端生成家长绑定码入参（POST /focus/family/bind-code） */
@Data
public class FocusFamilyBindCodeBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 绑定来源（1邀请码 2二维码 3治疗师派发） */
    private String bindSource;

    /** 有效期天数（1–30，默认 7） */
    private Integer expireDays;
}
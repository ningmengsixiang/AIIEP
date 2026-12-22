package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/** 家长端登录结果 */
@Data
public class FocusParentLoginVo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 独立家长 token（与机构账号不互通） */
    private String token;
    private String tokenType;
    /** 有效期（秒） */
    private Long expireIn;
    private Long guardianId;
    private String phoneMask;
    private String name;
    private String relation;
    private String relationLabel;
    private Boolean privacyAgreed;
    /** 隐私政策版本 */
    private String privacyPolicyVersion;
    /** 已绑定儿童数 */
    private Integer childrenCount;
    /** 首次登录标记 */
    private Boolean firstLogin;
    /** 本地开发环境验证码提示（仅 focus.parent.sms.expose-code=true 时返回） */
    private String devCode;
}
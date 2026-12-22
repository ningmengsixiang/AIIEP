package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.Map;

/** 家长端个人信息（GET /api/parent/me） */
@Data
public class FocusParentProfileVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long guardianId;
    /** 脱敏手机号（138****8000） */
    private String phoneMask;
    private String name;
    private String nameMask;
    private String relation;
    private String relationLabel;
    /** 状态（1正常 2已注销） */
    private String status;
    private String statusLabel;
    private Boolean privacyAgreed;
    private Date privacyAgreedAt;
    private Date lastLoginAt;
    private Integer childrenCount;
    /** 是否至少为一名儿童的主监护人 */
    private Boolean primaryGuardian;
    private String privacyPolicyVersion;
    private Map<String, Object> notifyPref;
}
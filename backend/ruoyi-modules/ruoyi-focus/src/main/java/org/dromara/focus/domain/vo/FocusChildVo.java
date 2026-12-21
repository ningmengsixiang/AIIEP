package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 儿童档案列表视图对象（敏感字段一律脱敏，明文走 /focus/child/{id}/sensitive）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String tenantId;
    private String childNo;
    private String name;
    private String gender;
    private LocalDate birthDate;
    private String certType;
    /** 证件号（脱敏） */
    private String certNoMask;
    private String disabilityTags;
    /** 监护人姓名（脱敏） */
    private String guardianNameMask;
    private String guardianRelation;
    /** 监护人手机号（脱敏） */
    private String guardianPhoneMask;
    private Long deptId;
    private String deptName;
    private String className;
    private Long primaryUserId;
    private String primaryUserName;
    private String status;
    private String consentStatus;
    private String rescueEligible;
    private LocalDate intakeDate;
    private String source;
    private String closeReason;
    private Date closeTime;
    private Date archiveTime;
    private String remark;
    private Date createTime;
}
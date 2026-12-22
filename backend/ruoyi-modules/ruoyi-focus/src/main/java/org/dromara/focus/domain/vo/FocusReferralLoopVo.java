package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;

/** 转介闭环列表 / 详情主信息 */
@Data
public class FocusReferralLoopVo {
    private Long id;
    private String referralNo;
    private Long childId;
    private String childName;
    private Long globalId;
    private String fromTenantId;
    private String fromTenantName;
    private String toTenantId;
    private String toTenantName;
    /** out 转出 / in 转入 */
    private String direction;
    private String sourceType;
    private Long sourceScreenId;
    private Long sourceReferralId;
    private String shareScope;
    private Integer shareDays;
    private String purpose;
    private String status;
    private String closeType;
    private String closeReason;
    private Date expireAt;
    private Date remindAt;
    private Date remindSentAt;
    private Long parentGuardianId;
    private Date parentConfirmedAt;
    private String rejectReason;
    private Long acceptedBy;
    private Date acceptedAt;
    private Date serviceStartedAt;
    private Date finishedAt;
    private Long grantId;
    private Long parentReferralId;
    private Date createTime;
    private Date updateTime;
}

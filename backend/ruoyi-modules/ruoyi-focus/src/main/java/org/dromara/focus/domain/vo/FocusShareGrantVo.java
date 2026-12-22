package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class FocusShareGrantVo {
    private Long id;
    private String grantNo;
    private Long childId;
    private String childName;
    private Long globalId;
    private String fromTenantId;
    private String fromTenantName;
    private String toTenantId;
    private String toTenantName;
    private String direction;
    private Long sourceReferralId;
    private String scopesJson;
    private List<String> scopes;
    private Integer shareDays;
    private Date startTime;
    private Date expireAt;
    private String purpose;
    private String status;
    private Long parentGuardianId;
    private Long receiverConfirmedBy;
    private Date receiverConfirmedAt;
    private Integer renewCount;
    private Date lastRenewAt;
    private Long revokedBy;
    private String revokeReason;
    private Date createTime;
    /** 当前登录租户是否可接收确认 / 续期 / 撤回（T28 前端按钮可见性） */
    private Boolean canConfirm;
    private Boolean canRenew;
    private Boolean canRevoke;
}

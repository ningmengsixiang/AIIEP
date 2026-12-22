package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** 家长授权中心授权项（F19.9 / AC-69） */
@Data
public class FocusParentGrantVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String grantNo;
    private Long childId;
    private String childNameMask;
    /** 授权方机构 */
    private String fromTenantId;
    private String fromTenantName;
    /** 接收方机构 */
    private String toTenantId;
    private String toTenantName;
    private List<Integer> scopes;
    private List<String> scopeLabels;
    private Integer shareDays;
    private Date startTime;
    private Date expireAt;
    private Integer remainingDays;
    /** 生效状态（1有效 2已撤销 3已过期） */
    private String status;
    private String statusLabel;
    private Boolean receiverConfirmed;
    private Date receiverConfirmedAt;
    private Integer renewCount;
    private Date lastRenewAt;
    private String purpose;
    private String revokeReason;
    private Date revokeTime;
    /** 访问次数 */
    private Integer accessCount;
    /** 最近访问（最多 5 条，访问人脱敏） */
    private List<Map<String, Object>> recentAccesses;
    /** 当前家长是否可操作（该儿童主监护人） */
    private Boolean canOperate;
    /** 当前家长是否主监护人 */
    private Boolean isPrimary;
    /** 续期后总跨度是否已达上限 */
    private Boolean renewMaxed;
    /** 最大可续期天数 */
    private Integer maxRenewDays;
}
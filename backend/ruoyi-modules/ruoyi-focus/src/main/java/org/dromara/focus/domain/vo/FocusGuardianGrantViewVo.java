package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 家长授权中心管理侧只读视图（F19.9 / AC-69 / T30）。
 *
 * <p>机构端只读查看本儿童所有共享授权的范围、期限、剩余天数、最近访问摘要与撤回/续期留痕；
 * 不提供机构侧撤回 / 续期入口（家长端 H5 操作在 T31 落地）。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusGuardianGrantViewVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long childId;
    private String childNo;
    private String childNameMask;
    private Date generatedAt;
    private Integer total;
    private Integer activeCount;
    private Integer revokedCount;
    private Integer expiredCount;
    private List<GrantItem> grants;
    /** 授权 / 撤回 / 续期 / 接收确认留痕，按时间倒序 */
    private List<TrailItem> trails;

    @Data
    public static class GrantItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private String grantNo;
        /** out：本机构档案对外授权；in：本机构接收跨机构共享 */
        private String direction;
        private String directionLabel;
        private String fromTenantId;
        private String fromTenantName;
        private String toTenantId;
        private String toTenantName;
        private String scopesJson;
        private List<String> scopeKeys;
        private List<String> scopeLabels;
        private Date startTime;
        private Date expireAt;
        private Integer remainingDays;
        private String status;
        private String statusLabel;
        private String purpose;
        private Boolean receiverConfirmed;
        private Date receiverConfirmedAt;
        private Date createdAt;
        private Date revokedAt;
        private String revokeReason;
        private Integer renewCount;
        private Date lastRenewAt;
        private Integer accessCount;
        private Date lastAccessAt;
        /** 最近访问人（脱敏，保留首字） */
        private String lastAccessorMask;
        private String lastAccessScopeKey;
        private String lastAccessScopeLabel;
        private List<AccessItem> recentAccesses;
    }

    @Data
    public static class AccessItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private Date accessTime;
        private String accessorMask;
        private String scopeKey;
        private String scopeLabel;
        private String accessDesc;
        private String toTenantId;
        private String toTenantName;
    }

    @Data
    public static class TrailItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private Date time;
        private String action;
        private String actionLabel;
        private String actorMask;
        private String detail;
        private String grantNo;
    }
}
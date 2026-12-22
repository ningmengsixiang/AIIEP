package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/** 跨机构共享授权（表 focus_data_share_grant，平台级 tenant=000000，tenant.excludes；状态 1有效 2已撤销 3已过期） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_data_share_grant")
public class FocusDataShareGrant extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableId("id") private Long id;
    private String tenantId;
    private String grantNo;
    private Long childId;
    private Long globalId;
    private String fromTenantId;
    private String toTenantId;
    private Long sourceReferralId;
    private String scopesJson;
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
    @TableLogic private String delFlag;
}

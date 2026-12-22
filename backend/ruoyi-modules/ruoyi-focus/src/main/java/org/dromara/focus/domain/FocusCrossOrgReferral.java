package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 跨机构转介闭环（表 focus_cross_org_referral，tenant.excludes，显式 from/to 租户校验）。
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_cross_org_referral")
public class FocusCrossOrgReferral extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;
    /** 发起租户 */
    private String tenantId;
    /** 转介编号 RL-yymm-0001 */
    private String referralNo;
    private Long childId;
    private Long globalId;
    private String fromTenantId;
    private String toTenantId;
    /** 1筛查转介 2机构转介 3手动 */
    private String sourceType;
    private Long sourceScreenId;
    private Long sourceReferralId;
    /** 1仅报告摘要 2报告全文 3评估 4计划 */
    private String shareScope;
    private Integer shareDays;
    private String purpose;
    /** 0草稿 1待家长确认 2待接收 3已接案 4服务中 5已完成 6已关闭 */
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
    @TableLogic
    private String delFlag;
}

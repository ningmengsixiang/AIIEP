package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 完成转介入参（POST /focus/referral/{id}/complete）
 *
 * <p>转出（direction=2）完成时可带 {@code createGrant=true} 同步创建跨机构只读授权（UC-07 → UC-08，
 * 仅机构管理员可执行授权创建）。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusReferralCompleteBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否同时创建跨机构只读授权 */
    private Boolean createGrant;

    /** 接收方租户编号（createGrant=true 时必填） */
    @Size(max = 20, message = "接收方租户编号不能超过 20 位")
    private String toTenantId;

    /** 授权范围位串（1 档案摘要 2 评估 4 计划 8 报告；createGrant=true 时必填） */
    private Integer scopes;

    /** 授权天数 1–30（createGrant=true 时必填） */
    private Integer days;

    /** 授权原因（留空时沿用转介原因） */
    @Size(max = 200, message = "授权原因不能超过 200 字")
    private String grantReason;
}
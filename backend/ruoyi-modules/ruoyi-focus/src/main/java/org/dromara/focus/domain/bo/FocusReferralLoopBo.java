package org.dromara.focus.domain.bo;

import lombok.Data;

/** 转介闭环查询条件 */
@Data
public class FocusReferralLoopBo {
    private String referralNo;
    private Long childId;
    private String direction;
    private String status;
    private String sourceType;
    private String toTenantId;
}

package org.dromara.focus.domain.bo;

import lombok.Data;
/** 评估复用查询条件 */
@Data
public class FocusEvalRefBo {
    private String refNo;
    private Long grantId;
    private String sourceTenantId;
    private String toTenantId;
    private String status;
    private String isReassessment;
}

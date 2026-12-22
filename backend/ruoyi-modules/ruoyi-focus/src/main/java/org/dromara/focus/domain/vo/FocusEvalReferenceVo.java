package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;

@Data
public class FocusEvalReferenceVo {
    private Long id;
    private String refNo;
    private Long grantId;
    private String sourceTenantId;
    private String sourceTenantName;
    private String toTenantId;
    private String toTenantName;
    private Long sourceAssessmentId;
    private String sourceAssessmentNo;
    private Date sourceDate;
    private String sourceScoresJson;
    private Long referencedBy;
    private Date referencedAt;
    private String purpose;
    private String isReassessment;
    private Long newAssessmentId;
    private String status;
    private Date createTime;
}

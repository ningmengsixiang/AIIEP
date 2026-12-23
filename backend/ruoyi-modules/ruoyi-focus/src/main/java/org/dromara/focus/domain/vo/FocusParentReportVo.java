package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;
import java.util.Map;

/** 家长版报告 VO（脱敏，仅本人绑定儿童已签发报告） */
@Data
public class FocusParentReportVo implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private String reportNo;
    private Long childId;
    private String childNo;
    private String childNameMask;
    private String reportType;
    private String reportTypeLabel;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private Date signedAt;
    private String suggestions;
    private Boolean parentSigned;
    private Map<String, Object> parentSign;
    private Map<String, Object> snapshot;
    private String compliance;
    private String status;
    private String statusLabel;
}

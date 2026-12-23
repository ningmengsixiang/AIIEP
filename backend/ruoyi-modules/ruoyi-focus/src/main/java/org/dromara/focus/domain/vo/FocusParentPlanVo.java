package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** 家长端 IEP / IRP 计划要点 VO（脱敏只读 + 家长签字确认） */
@Data
public class FocusParentPlanVo implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private String planNo;
    private String planType;
    private String planTypeLabel;
    private Integer versionNo;
    private Long childId;
    private String childNo;
    private String childNameMask;
    private LocalDate cycleStart;
    private LocalDate cycleEnd;
    private String status;
    private String statusLabel;
    private String summary;
    private LocalDate nextReviewDate;
    private Date effectiveAt;
    private Boolean parentSigned;
    private Map<String, Object> parentSign;
    private Map<String, Object> guardianSign;
    private Map<String, Object> orgSign;
    private Boolean canSign;
    private List<Map<String, Object>> goals = new ArrayList<>();
    private String compliance;
}

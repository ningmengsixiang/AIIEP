package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 计划列表视图对象（GET /focus/plan/list）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String planNo;
    private Long childId;
    private String childNo;
    private String childName;
    private String planType;
    private Integer versionNo;
    private Long parentPlanId;
    /** 是否当前版本（1是 0否） */
    private String isCurrent;
    private LocalDate cycleStart;
    private LocalDate cycleEnd;
    private String status;
    private Long sourceAssessmentId;
    private String sourceAssessmentNo;
    private String summary;
    private String reviseReason;
    private String rejectReason;
    private Date effectiveAt;
    private LocalDate nextReviewDate;
    private String closeSummary;
    private Date closeTime;
    private String remark;
    private Integer goalCount;
    private Integer longGoalCount;
    private Integer shortGoalCount;
    private Integer serviceCount;
    private Date createTime;
    private Date updateTime;
}
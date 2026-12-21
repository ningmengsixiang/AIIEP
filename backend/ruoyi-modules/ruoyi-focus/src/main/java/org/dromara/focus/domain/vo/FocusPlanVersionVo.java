package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 计划版本链节点视图对象
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanVersionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String planNo;
    private Integer versionNo;
    private Long parentPlanId;
    private String isCurrent;
    private String status;
    private LocalDate cycleStart;
    private LocalDate cycleEnd;
    private Long sourceAssessmentId;
    private Date effectiveAt;
    private String reviseReason;
    private String closeSummary;
    private Date closeTime;
    private Date createTime;
}
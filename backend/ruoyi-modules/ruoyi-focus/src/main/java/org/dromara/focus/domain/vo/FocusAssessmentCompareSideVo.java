package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 复评对比单侧评估摘要（F3.8）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentCompareSideVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String assessmentNo;
    private String assessType;
    private LocalDate assessDate;
    private String frameworkVersion;
    private BigDecimal totalScore;
    private Long assessorId;
    private String assessorName;
    private Long reviewerId;
    private String reviewerName;
    private Date reviewTime;
    private Long thresholdVersionId;
    private String thresholdVersionCode;
    private String thresholdVersionName;
    private String thresholdCalibrated;
    private String distributionLabel;
    private String gradeLabel;
    private String dataSource;
    private String dataSourceLabel;
}

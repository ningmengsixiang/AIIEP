package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 评估列表视图对象（F3.2）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String assessmentNo;
    private Long childId;
    private String childNo;
    private String childName;
    private String assessType;
    private LocalDate assessDate;
    private Long assessorId;
    private String assessorName;
    private String status;
    private Long thresholdVersionId;
    private String thresholdVersionCode;
    private String thresholdVersionName;
    /** 阈值是否已校准（0未校准 1已校准） */
    private String thresholdCalibrated;
    private String frameworkVersion;
    private BigDecimal totalScore;
    private String dataSource;
    private Date startTime;
    private Date submitTime;
    private Long reviewerId;
    private String reviewerName;
    private Date reviewTime;
    private String reviewComment;
    private String remark;
    private Date createTime;
    private Date updateTime;
}

package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 阶段评量列表 VO（F4.8）
 *
 * @author aiep-focus
 */
@Data
public class FocusStageReviewVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String reviewNo;
    private Long planId;
    private String planNo;
    private Integer planVersion;
    private Long childId;
    private String childNo;
    private String childName;
    private LocalDate reviewDate;
    private Long reviewerId;
    private String reviewerName;
    private String status;
    private BigDecimal overallRate;
    private String comment;
    private Long auditorId;
    private String auditorName;
    private Date auditTime;
    private String auditComment;
    private String remark;
    private Integer itemCount;
    private Integer ratedCount;
    private Date createTime;
    private Date updateTime;
}
package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 计划详情内的阶段评量摘要（评量完整维护属 T15）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanReviewVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String reviewNo;
    private Long planId;
    private Integer planVersion;
    private LocalDate reviewDate;
    private String reviewerName;
    private String status;
    private BigDecimal overallRate;
    private String comment;
    private Date auditTime;
}
package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 可引用评估视图对象（GET /focus/assessment/referenceable，仅 status=3 已完成；R03 / AC-04）
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentReferenceVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String assessmentNo;
    private String assessType;
    private LocalDate assessDate;
    private Long assessorId;
    private String assessorName;
    private BigDecimal totalScore;
    private String strengths;
    private String concerns;
    private Map<String, BigDecimal> dimScores = new LinkedHashMap<>();
    private String frameworkVersion;
    private String reviewComment;
    private String submitTime;
    private String reviewTime;
}
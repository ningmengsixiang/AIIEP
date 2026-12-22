package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 历史报告趋势点 VO（T22 / F8.5 数据基础）。
 *
 * @author aiep-focus
 */
@Data
public class FocusReportTrendPointVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long reportId;
    private String reportNo;
    private String reportType;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private String status;
    private Date signedAt;
    private String signedByName;
    private String trend;
    private BigDecimal baseAvgRatio;
    private BigDecimal currentAvgRatio;
    private BigDecimal delta;
    /** 各能力维度当前表现（dimensionCode -> 0–100 比率） */
    private Map<String, BigDecimal> currentRatios = new LinkedHashMap<>();
    /** 各能力维度基线表现（dimensionCode -> 0–100 比率） */
    private Map<String, BigDecimal> baseRatios = new LinkedHashMap<>();
}
package org.dromara.focus.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;

/**
 * 报告生成请求（T21 / F8.1）。
 *
 * @author aiep-focus
 */
@Data
public class FocusReportGenerateBo {

    private Long childId;

    private Long planId;

    private Long reviewId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodStart;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodEnd;

    /** 可选：报告类型（默认 1 阶段报告） */
    private String reportType;

    /** 可选：原已作废报告ID，提供时生成更正版（编号 -C1 / -C2 …） */
    private Long originReportId;
}
package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * AI 报告解读请求 BO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiReportSuggestBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long reportId;
    private Long childId;
}
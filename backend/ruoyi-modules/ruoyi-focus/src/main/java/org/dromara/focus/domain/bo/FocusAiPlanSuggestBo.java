package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * AI 计划建议请求 BO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAiPlanSuggestBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long childId;
    private Long planId;
}
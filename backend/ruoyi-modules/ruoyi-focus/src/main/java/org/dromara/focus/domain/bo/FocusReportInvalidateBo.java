package org.dromara.focus.domain.bo;

import lombok.Data;

/**
 * 报告作废请求（T21 / F8.2）。
 *
 * @author aiep-focus
 */
@Data
public class FocusReportInvalidateBo {

    /** 作废原因（必填） */
    private String reason;
}
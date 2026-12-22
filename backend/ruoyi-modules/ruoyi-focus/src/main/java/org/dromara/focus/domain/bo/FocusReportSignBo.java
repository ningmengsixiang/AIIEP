package org.dromara.focus.domain.bo;

import lombok.Data;

/**
 * 报告签发请求（T21 / F8.2）。
 *
 * @author aiep-focus
 */
@Data
public class FocusReportSignBo {

    /** 可选签发人用户ID（签名留痕），缺省取当前登录人 */
    private Long signedBy;
}
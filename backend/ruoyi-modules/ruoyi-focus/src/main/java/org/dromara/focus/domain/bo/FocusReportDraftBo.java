package org.dromara.focus.domain.bo;

import lombok.Data;

/**
 * 报告草稿修改请求（T21 / F8.1：建议模板可编辑）。
 *
 * @author aiep-focus
 */
@Data
public class FocusReportDraftBo {

    private Long id;

    /** 建议内容（模板可编辑） */
    private String suggestions;

    /** 备注 */
    private String remark;
}
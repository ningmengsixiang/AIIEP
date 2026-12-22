package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 救助对象审核 BO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusRescueAuditBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否通过（true → 已备案；false → 退回待申请） */
    private Boolean pass;

    /** 审核意见（退回必填） */
    private String comment;

    /** 备案回执号（通过时可选补充） */
    private String filingNo;
}
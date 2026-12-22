package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;

/** 转介闭环事件 */
@Data
public class FocusReferralEventVo {
    private Long id;
    private Long referralId;
    private String action;
    private Long operatorId;
    private String operatorName;
    private String note;
    private Date createTime;
}

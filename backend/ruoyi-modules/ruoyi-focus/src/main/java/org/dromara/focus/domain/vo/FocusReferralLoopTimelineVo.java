package org.dromara.focus.domain.vo;

import lombok.Data;

import java.util.Date;

/** 转介状态变更结果（含操作提示） */
@Data
public class FocusReferralLoopTimelineVo {
    private Long id;
    private String referralNo;
    private String status;
    private String action;
    private Date expireAt;
    private Date remindAt;
    private Long grantId;
    private Long newReferralId;
    private String newReferralNo;
}

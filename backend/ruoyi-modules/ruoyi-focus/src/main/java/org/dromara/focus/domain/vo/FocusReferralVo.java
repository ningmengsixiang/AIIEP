package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 转介与安置列表 / 详情出参
 *
 * @author aiep-focus
 */
@Data
public class FocusReferralVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String referralNo;
    private Long childId;
    private String childNo;
    private String childName;
    private String direction;
    private String fromOrg;
    private String toOrg;
    private String placementType;
    private String reason;
    private String materialsJson;
    private Date referralTime;
    private String status;
    private Long grantId;
    /** 关联授权编号（grantId 非空时补充） */
    private String grantNo;
    private Date createTime;
    private Date updateTime;
}
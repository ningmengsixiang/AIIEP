package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 知情同意记录列表 / 详情 VO（focus_consent_record，F2.2）
 *
 * @author aiep-focus
 */
@Data
public class FocusConsentVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String consentNo;
    private Long childId;
    private String childNo;
    private String childName;

    /** 类型（1初始 2续签 3范围变更） */
    private String consentType;

    /** 同意范围位串（1评估训练数据 2影像眼动 4对外共享） */
    private Integer scope;

    /** 拆解后的范围位（1 / 2 / 4） */
    private List<Integer> scopeBits;

    /** 拆解后的范围中文（评估与训练数据 / 影像与眼动数据 / 向转介机构共享） */
    private List<String> scopeLabels;

    /** 同意书模板版本 */
    private String versionNo;

    private String signerName;
    private String signerRelation;

    /** 签署方式（1电子 2纸质扫描） */
    private String signType;

    private Date signTime;
    private LocalDate expireDate;

    /** 状态（1有效 2已撤回 3已过期 4已变更） */
    private String status;

    /** 距到期天数（有效期至 − 今天；已过期时为负数） */
    private Long daysLeft;

    /** 是否即将到期（有效且剩余天数 ≤ focus.consent.remind.days） */
    private Boolean expiringSoon;

    private String withdrawReason;
    private Date withdrawTime;
    private Long attachmentId;
    private String remark;
    private Date createTime;
}
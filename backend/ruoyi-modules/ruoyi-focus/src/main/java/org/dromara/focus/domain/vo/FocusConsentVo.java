package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;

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

    /** 同意范围位串（1–512） */
    private Integer scope;

    /** 拆解后的范围位（1/2/4/8/16/32/64/128/256/512） */
    private List<Integer> scopeBits;

    /** 拆解后的范围中文 */
    private List<String> scopeLabels;

    /** 单项撤回原始记录 JSON（scope_withdraw_json） */
    private String scopeWithdrawJson;

    /** 单项撤回记录（解析后的数组：scopeBit / scopeLabel / time / reason） */
    private List<Map<String, Object>> scopeWithdraws;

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
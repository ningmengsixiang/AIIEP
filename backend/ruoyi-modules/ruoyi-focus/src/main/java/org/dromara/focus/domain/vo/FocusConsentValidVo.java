package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 当前有效知情同意 VO（GET /focus/consent/valid/{childId}，含 scope 位，F2.2 / R01 / R02）
 *
 * @author aiep-focus
 */
@Data
public class FocusConsentValidVo implements Serializable {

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

    private String versionNo;
    private String signerName;
    private String signerRelation;

    /** 签署方式（1电子 2纸质扫描） */
    private String signType;

    private Date signTime;
    private LocalDate expireDate;

    /** 状态（1有效） */
    private String status;

    /** 距到期天数 */
    private Long daysLeft;

    /** 是否即将到期（剩余天数 ≤ focus.consent.remind.days） */
    private Boolean expiringSoon;

    private Long attachmentId;
}
package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 知情同意列表查询条件（GET /focus/consent/list）
 *
 * @author aiep-focus
 */
@Data
public class FocusConsentBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 儿童ID */
    private Long childId;

    /** 儿童姓名（模糊） */
    private String childName;

    /** 同意书编号（模糊） */
    private String consentNo;

    /** 类型（1初始 2续签 3范围变更） */
    private String consentType;

    /** 状态（1有效 2已撤回 3已过期 4已变更） */
    private String status;
}
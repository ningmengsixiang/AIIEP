package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/** 家长端报告 / 计划在线签字入参（T34 / F17.6 / AC-51） */
@Data
public class FocusParentSignBo implements Serializable {
    private static final long serialVersionUID = 1L;
    /** 确认签字（必须 true） */
    private Boolean confirm;
    /** 签字方式：checkbox 勾选确认 / handwriting 手写签名图片 */
    private String method;
    /** 手写签名图片 fileId（method=handwriting 时必填） */
    private String signImageFileId;
    /** 签字人姓名（缺省取家长账号姓名） */
    private String guardianName;
}

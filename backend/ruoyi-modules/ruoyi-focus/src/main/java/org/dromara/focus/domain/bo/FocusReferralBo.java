package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 转介列表查询入参（GET /focus/referral/list）
 *
 * @author aiep-focus
 */
@Data
public class FocusReferralBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 儿童ID */
    private Long childId;

    /** 儿童姓名（模糊） */
    private String childName;

    /** 转介编号（模糊） */
    private String referralNo;

    /** 方向（1 转入 / 2 转出） */
    private String direction;

    /** 状态（1 已登记 2 已完成 3 已取消） */
    private String status;

    /** 安置方式（1 随班就读 2 特教学校 3 送教上门 4 康复机构 5 其他） */
    private String placementType;
}
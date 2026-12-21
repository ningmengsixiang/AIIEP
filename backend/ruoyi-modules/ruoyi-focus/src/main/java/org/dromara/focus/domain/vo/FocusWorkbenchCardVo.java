package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 工作台卡片（F1.7 / T09）
 *
 * @author aiep-focus
 */
@Data
public class FocusWorkbenchCardVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 卡片标识：assessmentReview / planReview / planSign / stageReview / reportAudit / consentDue / planDue / agreementDue / grantDue */
    private String key;

    /** 分组：待复核 / 待审议 / 待签字 / 待评量 / 待审核 / 到期提醒 */
    private String group;

    /** 卡片标题（如「待复评」「定点协议到期提醒」） */
    private String title;

    /** 卡片说明 */
    private String hint;

    /** 满足条件的总条数 */
    private Integer total;

    /** 每卡最多返回 8 条 */
    private List<FocusWorkbenchItemVo> items = new ArrayList<>();

    /** 查看全部跳转路径（带列表筛选参数） */
    private String viewAllPath;

    /** 空态文案 */
    private String emptyText;

    /** 提醒天数（到期提醒卡片使用） */
    private Integer remindDays;

    /** 卡片状态：normal / dueSoon / expired，仅到期提醒卡片可能返回 */
    private String state;

    /** 卡片状态文案（如「即将到期」「已过期」） */
    private String statusText;

    /** 状态色：blue / orange / red / green */
    private String tone;
}
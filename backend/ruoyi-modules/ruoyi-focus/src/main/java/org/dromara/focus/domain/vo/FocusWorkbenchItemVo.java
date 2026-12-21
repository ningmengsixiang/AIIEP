package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 工作台待办 / 提醒条目（F1.7 / T09）
 *
 * @author aiep-focus
 */
@Data
public class FocusWorkbenchItemVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 业务主键（计划 / 评估 / 报告 / 评量 / 同意 / 授权 ID 或协议 ID） */
    private String id;

    /** 主标题（编号 / 名称） */
    private String title;

    /** 副标题（儿童 + 类型 / 范围 / 说明） */
    private String subtitle;

    /** 状态文案（待复核 / 待审议 / 待签字 / 待评量 / 待审核 / 剩余 N 天 / 已过期） */
    private String statusText;

    /** 状态色：blue / orange / red / green */
    private String tone;

    /** 到期日 / 业务日期（yyyy-MM-dd 或 yyyy-MM-dd HH:mm） */
    private String dueDate;

    /** 距离到期的天数（负数为已过期天数；无期限条目为 null） */
    private Long daysLeft;

    /** 关联儿童ID */
    private Long childId;

    /** 关联儿童姓名 */
    private String childName;

    /** 直达路径（详情页或列表页带定位参数） */
    private String linkPath;
}
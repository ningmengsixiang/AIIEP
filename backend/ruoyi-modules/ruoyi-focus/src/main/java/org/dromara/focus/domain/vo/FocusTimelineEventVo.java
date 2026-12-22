package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 360 时间轴事件视图（F19.2 / AC-62 / T30）。
 *
 * <p>由 ChildTimelineMapper 的 9 类事件 UNION 查询直接映射；
 * 跨机构未授权时只返回占位事件，不携带机构名、医生名与得分。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusTimelineEventVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 事件唯一标识（type-来源主键，跨机构合并时用于去重） */
    private String eventId;
    /** 9 类事件桶：screen/assessment/assist/iep/training/family/classroom/referral/report */
    private String type;
    private String typeLabel;
    /** 细分来源：screen/assessment/assist/iep/training/dtx/home_task/family_observation/classroom/referral/share/eval_ref/report/placeholder */
    private String subType;
    private String subTypeLabel;
    private String title;
    private String summary;
    private String status;
    private String statusLabel;
    private Date occurredAt;
    /** 事件来源机构租户编号（出参前按授权情况决定是否返回） */
    private String originTenantId;
    private Long sourceId;
    /** 机构展示名：本机构 / 已授权跨机构返回；未授权跨机构为空 */
    private String institutionName;
    private Boolean crossOrg;
    private Boolean shared;
    private Boolean placeholder;
    /** 跳转类型：child/assessment/plan/session/report/assist/share/referral；无页面时为空走只读摘要 */
    private String targetType;
    private String targetPath;
    private Boolean readOnly;
}
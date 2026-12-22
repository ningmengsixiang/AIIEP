package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 工作台核心指标（按当前角色与儿童数据范围统计）
 *
 * @author aiep-focus
 */
@Data
public class FocusWorkbenchKpiVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 在册儿童数（在训 / 暂停） */
    private Integer childCount = 0;

    /** 当前执行中 / 已生效计划数 */
    private Integer activePlanCount = 0;

    /** 待完成评估数（待开始 / 进行中） */
    private Integer openAssessmentCount = 0;

    /** 本周已完成训练场次 */
    private Integer weekSessionCount = 0;

    /** 本周已完成训练总时长（分钟） */
    private Integer weekTrainingMinutes = 0;

    /** 待办事项总数 */
    private Integer todoTotal = 0;

    /** 到期提醒总数 */
    private Integer reminderTotal = 0;

    /** 已过期事项数 */
    private Integer overdueTotal = 0;

    /** 7 天内到期事项数 */
    private Integer dueSoonTotal = 0;
}

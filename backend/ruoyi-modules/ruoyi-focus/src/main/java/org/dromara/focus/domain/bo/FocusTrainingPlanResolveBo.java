package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 目标变更确认入参（POST /focus/training-plan/{id}/resolve-change）。
 *
 * <p>action：keep 保留并改绑新版本对应短期目标；replace 改绑指定新短期目标（newGoalId 必填）；
 * void 作废。replace 时可同时调整关卡与安排字段，未传字段沿用原值。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusTrainingPlanResolveBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String action;
    private Long newGoalId;
    private Long levelId;
    private Integer weeklyTimes;
    private Integer minutes;
    private Long implementerId;
    private String place;
    private LocalDate startDate;
    private LocalDate endDate;
    private String remark;
    private String activityDesc;
}

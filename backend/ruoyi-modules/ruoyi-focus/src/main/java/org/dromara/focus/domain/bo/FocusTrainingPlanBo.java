package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 训练计划项新增 / 修改入参（POST / PUT /focus/training-plan）
 *
 * @author aiep-focus
 */
@Data
public class FocusTrainingPlanBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long planId;
    /** 目标ID；0 表示非目标类活动（须填写 activityDesc） */
    private Long goalId;
    private String activityDesc;
    private Long levelId;
    private Integer weeklyTimes;
    private Integer minutes;
    private Long implementerId;
    private String place;
    private LocalDate startDate;
    private LocalDate endDate;
    private String remark;
}

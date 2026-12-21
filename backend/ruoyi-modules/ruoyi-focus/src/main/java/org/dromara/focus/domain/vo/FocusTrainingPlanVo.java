package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 训练计划项视图（GET /focus/training-plan/list）
 *
 * @author aiep-focus
 */
@Data
public class FocusTrainingPlanVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String planItemNo;
    private Long planId;
    private String planNo;
    private Integer planVersion;
    private String planType;
    private Long childId;
    private String childNo;
    private String childName;
    private Long goalId;
    private String goalDesc;
    private String goalType;
    private String activityDesc;
    private Long levelId;
    private String levelCode;
    private String levelName;
    private Integer weeklyTimes;
    private Integer minutes;
    private Long implementerId;
    private String implementerName;
    private String place;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private String execStatus;
    private String changeFlag;
    private String remark;
    private Date createTime;
    private Date updateTime;
}

package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 计划目标视图对象（含责任人姓名与超期提示）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanGoalVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long planId;
    private String goalNo;
    private String goalType;
    private String dimensionCode;
    private String goalDesc;
    private String baselineValue;
    private String targetValue;
    private String measureMethod;
    private String measureFreq;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long ownerUserId;
    private String ownerName;
    private String status;
    private Integer sortOrder;
    private String remark;
    /** 是否超期（未达成 / 进行中且结束日期早于今天） */
    private Boolean overdue;
    /** 超期天数 */
    private Long overdueDays;
}
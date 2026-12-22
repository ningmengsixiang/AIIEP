package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 训练数据周 / 月聚合视图（DS08 TrainingDataAggregator，F7.3 / T20）。
 *
 * <p>在训练汇总（次数、累计时长、出勤率、维度占比）基础上补充目标进度：当前计划短期目标的
 * 周期内训练投入（完成次数 / 时长）与最近一次已确认阶段评量的达成程度。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusTrainingPeriodSummaryVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 周期类型（week / month） */
    private String periodType;
    /** 周期锚点日期 */
    private java.time.LocalDate anchorDate;
    /** 周期开始（含） */
    private java.time.LocalDate from;
    /** 周期结束（含） */
    private java.time.LocalDate to;
    private Long childId;
    private String childNo;
    private String childName;
    private Integer sessionCount;
    private Long totalDurationSec;
    private Long totalMinutes;
    private Integer scheduleCount;
    private Integer checkedCount;
    private Integer attendedCount;
    private java.math.BigDecimal attendanceRate;
    private List<FocusSessionDimensionShareVo> dimensionShares = new ArrayList<>();
    /** 目标进度 */
    private List<FocusTrainingGoalProgressVo> goalProgress = new ArrayList<>();
}
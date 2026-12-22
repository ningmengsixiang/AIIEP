package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 目标进度视图（F7.3 / T20）。
 *
 * <p>周期训练投入按 status=1 且 goal_id 匹配的完成场次统计；达成程度取最近一次已确认（status=2）
 * 阶段评量中该目标的评量结果，尚未评量则为空。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusTrainingGoalProgressVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long goalId;
    private String goalNo;
    private String goalDesc;
    private String dimensionCode;
    private String dimensionName;
    /** 目标状态（1未开始 2进行中 3已达成 4未达成 5已调整 6已取消） */
    private String goalStatus;
    private String baselineValue;
    private String targetValue;
    /** 测量方式（1观察量表 2次数记录 3测试 4其他） */
    private String measureMethod;
    private String measureFreq;
    private LocalDate startDate;
    private LocalDate endDate;
    /** 周期内完成训练次数 */
    private Integer sessionCount;
    /** 周期内完成训练时长（秒） */
    private Long totalDurationSec;
    /** 周期内完成训练时长（分钟，向下取整） */
    private Long totalMinutes;
    /** 周期内最近一次完成训练时间 */
    private Date lastSessionTime;
    /** 最近一次已确认阶段评量的达成程度（1达成 2部分达成 3未达成 4不再适用） */
    private String latestAchieveLevel;
    /** 最近一次已确认阶段评量日期 */
    private LocalDate latestReviewDate;
}
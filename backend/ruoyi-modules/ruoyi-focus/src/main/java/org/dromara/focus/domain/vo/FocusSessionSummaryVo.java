package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 训练汇总视图（GET /focus/session/summary，T18）。
 *
 * <p>完成次数 / 完成时长只统计 status=1 的完成场次，中止场次不计入完成时长；
 * 出勤率 = 到场与迟到（attendance 1/2）÷ 已点名考勤记录（attendance 1–4），无点名记录时为 0。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionSummaryVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long childId;
    private String childNo;
    private String childName;
    private LocalDate from;
    private LocalDate to;
    /** 完成场次数（status=1） */
    private Integer sessionCount;
    /** 完成总时长（秒） */
    private Long totalDurationSec;
    /** 完成总时长（分钟，向下取整） */
    private Long totalMinutes;
    /** 时间范围内排课总数 */
    private Integer scheduleCount;
    /** 已点名考勤数（attendance 1–4） */
    private Integer checkedCount;
    /** 出勤数（attendance 1到场 / 2迟到） */
    private Integer attendedCount;
    /** 出勤率（0–1，四位小数） */
    private BigDecimal attendanceRate;
    /** 各维度完成时长占比（按完成时长降序） */
    private List<FocusSessionDimensionShareVo> dimensionShares = new ArrayList<>();
}
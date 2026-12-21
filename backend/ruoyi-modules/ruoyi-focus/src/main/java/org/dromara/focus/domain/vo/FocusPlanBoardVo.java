package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 计划执行看板（GET /focus/plan/{id}/board，F4.9）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanBoardVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long planId;
    private String planNo;
    private Integer versionNo;
    private String status;
    private LocalDate cycleStart;
    private LocalDate cycleEnd;
    private LocalDate nextReviewDate;

    /** 目标状态计数（状态码 → 数量） */
    private Map<String, Integer> goalStatusCounts = new LinkedHashMap<>();
    private List<FocusPlanGoalVo> goals = new ArrayList<>();
    private List<FocusPlanGoalVo> overdueGoals = new ArrayList<>();
    private List<String> overdueTips = new ArrayList<>();

    /** 关联训练统计（S4 训练场次落地后自动生效，当前无数据返回 0） */
    private Long trainingSessionCount;
    private Long trainingMinutes;
    /** 本周计划排课次数 / 已完成次数与完成率（百分比，0–100，保留 2 位；无排课时为空） */
    private Integer weeklyPlannedCount;
    private Integer weeklyCompletedCount;
    private BigDecimal weeklyPlanCompletionRate;

    private Date generatedAt;
}
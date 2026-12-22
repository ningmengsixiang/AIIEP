package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 儿童 360° 全景档案聚合视图（儿童档案详情看板数据）。
 *
 * <p>聚合档案基础指标、九维能力雷达、评估/训练变化曲线、当前个别化计划与目标、
 * 阶段评量、观察记录、近期训练与成长时间轴，所有数值均来自该儿童真实业务记录。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusChildProfileVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long childId;
    private Integer ageMonths;

    /** 累计完成训练天数（已完成场次按自然日去重） */
    private Integer trainingDays;
    /** 累计完成训练次数 */
    private Integer totalSessions;
    /** 累计训练分钟数（四舍五入） */
    private Integer totalMinutes;
    /** 训练完成率（完成 / (完成 + 中止) × 100，保留 1 位） */
    private BigDecimal completionRate;
    /** 已完成评估次数 */
    private Integer assessmentCount;
    /** 观察记录数 */
    private Integer observationCount;
    /** 阶段报告数 */
    private Integer reportCount;

    private BigDecimal baselineScore;
    private BigDecimal latestScore;
    private BigDecimal scoreDelta;
    private BigDecimal goalRate;
    private Integer achievedGoalCount;
    private Integer totalGoalCount;

    /** 九维能力（按维度排序） */
    private List<DimensionProfile> dimensions = new ArrayList<>();
    /** 已完成评估趋势点（按日期升序） */
    private List<AssessmentPoint> assessmentTrend = new ArrayList<>();
    /** 近 8 周训练趋势 */
    private List<TrainingWeekPoint> trainingTrend = new ArrayList<>();
    /** 当前个别化计划 */
    private PlanProfile currentPlan;
    /** 当前计划目标 */
    private List<GoalItem> goals = new ArrayList<>();
    /** 阶段评量 */
    private List<ReviewItem> reviews = new ArrayList<>();
    /** 观察记录 */
    private List<ObservationItem> observations = new ArrayList<>();
    /** 最近完成训练 */
    private List<RecentSession> recentSessions = new ArrayList<>();
    /** 成长时间轴（倒序） */
    private List<TimelineItem> timeline = new ArrayList<>();

    @Data
    public static class DimensionProfile implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String dimensionCode;
        private String dimensionName;
        private BigDecimal maxScore;
        private BigDecimal baselineScore;
        private BigDecimal latestScore;
        /** 0–100 表现率 */
        private BigDecimal baselineRatio;
        private BigDecimal latestRatio;
        /** 百分点变化 */
        private BigDecimal delta;
        private String levelLabel;
    }

    @Data
    public static class AssessmentPoint implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long assessmentId;
        private String assessmentNo;
        private String assessType;
        private String assessTypeLabel;
        private String assessDate;
        private BigDecimal totalScore;
        /** 维度编码 -> 0–100 表现率 */
        private Map<String, BigDecimal> ratios = new LinkedHashMap<>();
    }

    @Data
    public static class TrainingWeekPoint implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String weekStart;
        private String label;
        private Integer sessionCount;
        private Integer minutes;
        private Integer days;
        private BigDecimal completionRate;
    }

    @Data
    public static class PlanProfile implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long id;
        private String planNo;
        private String planType;
        private String planTypeLabel;
        private Integer versionNo;
        private String status;
        private String statusLabel;
        private String cycleStart;
        private String cycleEnd;
        private String nextReviewDate;
        private String effectiveAt;
        private String summary;
        private Integer itemCount;
        private Integer runningItemCount;
    }

    @Data
    public static class GoalItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long id;
        private String goalNo;
        private String goalType;
        private String dimensionCode;
        private String dimensionName;
        private String goalDesc;
        private String baselineValue;
        private String targetValue;
        private String status;
        private String statusLabel;
        private String achieveLevel;
        private String achieveLabel;
    }

    @Data
    public static class ReviewItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long id;
        private String reviewNo;
        private String planNo;
        private Integer planVersion;
        private String reviewDate;
        private String status;
        private String statusLabel;
        private BigDecimal overallRate;
        private String comment;
    }

    @Data
    public static class ObservationItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long id;
        private String scene;
        private String sceneLabel;
        private String content;
        private String obsTime;
        private String recorderName;
    }

    @Data
    public static class RecentSession implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long id;
        private String startTime;
        private Integer durationSec;
        private String levelName;
        private String planItemNo;
        private BigDecimal accuracy;
        private BigDecimal completion;
    }

    @Data
    public static class TimelineItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String occurredAt;
        private String type;
        private String title;
        private String description;
    }
}
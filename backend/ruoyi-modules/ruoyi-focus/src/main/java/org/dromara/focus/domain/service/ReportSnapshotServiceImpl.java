package org.dromara.focus.domain.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusAssessTask;
import org.dromara.focus.domain.FocusAssessment;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusObservation;
import org.dromara.focus.domain.FocusStageReview;
import org.dromara.focus.domain.FocusStageReviewItem;
import org.dromara.focus.domain.FocusTrainingSession;
import org.dromara.focus.domain.vo.FocusTrainingPeriodSummaryVo;
import org.dromara.focus.mapper.FocusAssessTaskMapper;
import org.dromara.focus.mapper.FocusAssessmentMapper;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusObservationMapper;
import org.dromara.focus.mapper.FocusStageReviewItemMapper;
import org.dromara.focus.mapper.FocusStageReviewMapper;
import org.dromara.focus.mapper.FocusTrainingSessionMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 报告快照领域服务实现（DS09，F8.1 / T21）。
 *
 * <p>口径说明：
 * <ul>
 *   <li>基线评估优先取计划 {@code source_assessment_id}，缺省回退该儿童最早一份已完成评估；</li>
 *   <li>当前评估取周期结束日前最近一份已完成评估（不含基线；缺省时与基线相同）；</li>
 *   <li>维度比率 = 维度得分 / 该维度任务权重之和 × 100，截断到 0–100，保留两位小数；</li>
 *   <li>趋势按各维度平均比率的变化判定：变化 ≥ +5 为“提高”，≤ -5 为“下降”，其余“持平”；</li>
 *   <li>训练统计复用 DS08 {@link TrainingDataAggregator}，仅统计已完成场次。</li>
 * </ul>
 * </p>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ReportSnapshotServiceImpl implements ReportSnapshotService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TREND_THRESHOLD = new BigDecimal("5");
    private static final int SUGGESTION_MAX = 2000;
    private static final int OBSERVATION_SNAPSHOT_MAX = 10;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Map<String, String> ACHIEVE_LABELS = Map.of(
        FocusConstants.ACHIEVE_LEVEL_ACHIEVED, "达成",
        FocusConstants.ACHIEVE_LEVEL_PARTIAL, "部分达成",
        FocusConstants.ACHIEVE_LEVEL_NOT_ACHIEVED, "未达成",
        FocusConstants.ACHIEVE_LEVEL_NOT_APPLICABLE, "不再适用");

    private final FocusChildMapper childMapper;
    private final FocusIepPlanMapper planMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusStageReviewMapper reviewMapper;
    private final FocusStageReviewItemMapper reviewItemMapper;
    private final FocusAssessmentMapper assessmentMapper;
    private final FocusDimensionMapper dimensionMapper;
    private final FocusAssessTaskMapper assessTaskMapper;
    private final FocusTrainingSessionMapper sessionMapper;
    private final FocusObservationMapper observationMapper;
    private final TrainingDataAggregator trainingDataAggregator;

    @Override
    public JSONObject build(Long childId, Long planId, Long reviewId, LocalDate periodStart, LocalDate periodEnd) {
        String tenantId = TenantHelper.getTenantId();
        List<String> missing = new ArrayList<>();

        FocusChild child = childId == null ? null : childMapper.selectById(childId);
        FocusIepPlan plan = planId == null ? null : planMapper.selectById(planId);
        if (plan == null || !Objects.equals(plan.getChildId(), childId)) {
            missing.add("个别化计划");
            plan = null;
        }
        FocusStageReview review = reviewId == null ? null : reviewMapper.selectById(reviewId);
        List<FocusStageReviewItem> reviewItems = new ArrayList<>();
        if (review == null
            || !FocusConstants.REVIEW_STATUS_CONFIRMED.equals(review.getStatus())
            || !Objects.equals(review.getChildId(), childId)
            || (plan != null && review.getPlanId() != null && !Objects.equals(review.getPlanId(), plan.getId()))) {
            missing.add("已确认阶段评量");
            review = null;
        } else {
            reviewItems = reviewItemMapper.selectList(Wrappers.<FocusStageReviewItem>lambdaQuery()
                .eq(FocusStageReviewItem::getTenantId, tenantId)
                .eq(FocusStageReviewItem::getReviewId, review.getId())
                .orderByAsc(FocusStageReviewItem::getSortOrder)
                .orderByAsc(FocusStageReviewItem::getId));
            if (reviewItems.isEmpty()) {
                missing.add("阶段评量明细");
            }
        }

        List<FocusDimension> dimensions = dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .orderByAsc(FocusDimension::getSortOrder)
            .orderByAsc(FocusDimension::getId));
        if (dimensions.isEmpty()) {
            missing.add("评估维度配置");
        }

        List<FocusAssessment> completed = assessmentMapper.selectList(Wrappers.<FocusAssessment>lambdaQuery()
            .eq(FocusAssessment::getTenantId, tenantId)
            .eq(FocusAssessment::getChildId, childId)
            .eq(FocusAssessment::getStatus, FocusConstants.ASSESS_STATUS_DONE)
            .le(periodEnd != null, FocusAssessment::getAssessDate, periodEnd)
            .orderByAsc(FocusAssessment::getAssessDate)
            .orderByAsc(FocusAssessment::getId));
        FocusAssessment base = resolveBaseline(tenantId, plan, completed);
        if (base == null) {
            missing.add("基线已完成评估");
        }
        FocusAssessment current = resolveCurrent(completed, base);

        Date fromStart = startOfDay(periodStart);
        Date toEnd = startOfDay(periodEnd.plusDays(1));
        List<FocusTrainingSession> sessions = sessionMapper.selectList(Wrappers.<FocusTrainingSession>lambdaQuery()
            .eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(FocusTrainingSession::getChildId, childId)
            .eq(FocusTrainingSession::getStatus, FocusConstants.SESSION_STATUS_FINISHED)
            .ge(FocusTrainingSession::getStartTime, fromStart)
            .lt(FocusTrainingSession::getStartTime, toEnd));
        if (sessions.isEmpty()) {
            missing.add("周期内训练记录");
        }

        if (!missing.isEmpty()) {
            throw FocusErrorCode.REPORT_DATA_INCOMPLETE.exception(String.join("、", missing));
        }

        List<FocusAssessTask> tasks = assessTaskMapper.selectList(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getTenantId, tenantId));
        Map<String, BigDecimal> weightByDim = new HashMap<>();
        for (FocusAssessTask task : tasks) {
            if (StrUtil.isBlank(task.getDimensionCode())) {
                continue;
            }
            BigDecimal w = task.getWeight() == null ? BigDecimal.ZERO : task.getWeight();
            weightByDim.merge(task.getDimensionCode(), w, BigDecimal::add);
        }

        Map<String, BigDecimal> baseScores = parseDimScores(base.getDimScoresJson());
        Map<String, BigDecimal> currentScores = parseDimScores(current.getDimScoresJson());

        JSONObject baseRadar = new JSONObject();
        JSONObject currentRadar = new JSONObject();
        List<JSONObject> dimensionList = new ArrayList<>();
        BigDecimal baseSum = BigDecimal.ZERO;
        BigDecimal currentSum = BigDecimal.ZERO;
        for (FocusDimension dim : dimensions) {
            String code = dim.getDimensionCode();
            BigDecimal max = weightByDim.getOrDefault(code, BigDecimal.ZERO);
            BigDecimal baseRatio = ratio(baseScores.get(code), max);
            BigDecimal currentRatio = ratio(currentScores.get(code), max);
            baseRadar.set(code, baseRatio);
            currentRadar.set(code, currentRatio);
            JSONObject d = new JSONObject();
            d.set("dimensionCode", code);
            d.set("dimensionName", dim.getDimensionName());
            d.set("baseScore", baseScores.getOrDefault(code, BigDecimal.ZERO));
            d.set("currentScore", currentScores.getOrDefault(code, BigDecimal.ZERO));
            d.set("baseRatio", baseRatio);
            d.set("currentRatio", currentRatio);
            d.set("delta", currentRatio.subtract(baseRatio).setScale(2, RoundingMode.HALF_UP));
            dimensionList.add(d);
            baseSum = baseSum.add(baseRatio);
            currentSum = currentSum.add(currentRatio);
        }
        BigDecimal avgBase = average(baseSum, dimensions.size());
        BigDecimal avgCurrent = average(currentSum, dimensions.size());
        BigDecimal diff = avgCurrent.subtract(avgBase);
        String trend;
        if (diff.compareTo(TREND_THRESHOLD) >= 0) {
            trend = "提高";
        } else if (diff.compareTo(TREND_THRESHOLD.negate()) <= 0) {
            trend = "下降";
        } else {
            trend = "持平";
        }

        JSONObject radar = new JSONObject();
        radar.set("base", baseRadar);
        radar.set("current", currentRadar);

        // 目标达成逐项（排除已取消目标）
        Map<Long, FocusStageReviewItem> reviewItemByGoal = new LinkedHashMap<>();
        for (FocusStageReviewItem item : reviewItems) {
            if (item.getGoalId() != null) {
                reviewItemByGoal.putIfAbsent(item.getGoalId(), item);
            }
        }
        List<FocusIepGoal> goals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getPlanId, plan.getId())
            .orderByAsc(FocusIepGoal::getSortOrder)
            .orderByAsc(FocusIepGoal::getId));
        Map<String, String> dimNameMap = new HashMap<>();
        for (FocusDimension dim : dimensions) {
            dimNameMap.put(dim.getDimensionCode(), dim.getDimensionName());
        }
        List<JSONObject> goalAchievements = new ArrayList<>();
        StringBuilder goalText = new StringBuilder();
        for (FocusIepGoal goal : goals) {
            if (FocusConstants.GOAL_STATUS_CANCELLED.equals(goal.getStatus())) {
                continue;
            }
            FocusStageReviewItem item = reviewItemByGoal.get(goal.getId());
            String level = item == null ? null : item.getAchieveLevel();
            String label = level == null ? "未评量" : ACHIEVE_LABELS.getOrDefault(level, "未评量");
            JSONObject g = new JSONObject();
            g.set("goalId", goal.getId());
            g.set("goalNo", goal.getGoalNo());
            g.set("goalType", goal.getGoalType());
            g.set("dimensionCode", goal.getDimensionCode());
            g.set("dimensionName", dimNameMap.get(goal.getDimensionCode()));
            g.set("goalDesc", goal.getGoalDesc());
            g.set("baselineValue", goal.getBaselineValue());
            g.set("targetValue", goal.getTargetValue());
            g.set("achieveLevel", level);
            g.set("achieveLabel", label);
            g.set("basis", item == null ? null : item.getBasis());
            g.set("suggestion", item == null ? null : item.getSuggestion());
            goalAchievements.add(g);
            if (goalText.length() > 0) {
                goalText.append("；");
            }
            goalText.append(StrUtil.blankToDefault(goal.getGoalNo(), "")).append(" ")
                .append(StrUtil.blankToDefault(goal.getGoalDesc(), "")).append("（").append(label).append("）");
        }

        // 训练统计（DS08）
        FocusTrainingPeriodSummaryVo agg = trainingDataAggregator.aggregate(childId, periodStart, periodEnd);
        JSONObject training = JSONUtil.parseObj(agg);
        training.set("sessions", agg.getSessionCount());
        training.set("totalMinutes", agg.getTotalMinutes());
        training.set("attendanceRate", agg.getAttendanceRate());

        // 周期内观察记录（最多保留 10 条摘要）
        List<FocusObservation> observations = observationMapper.selectList(Wrappers.<FocusObservation>lambdaQuery()
            .eq(FocusObservation::getTenantId, tenantId)
            .eq(FocusObservation::getChildId, childId)
            .ge(FocusObservation::getObsTime, fromStart)
            .lt(FocusObservation::getObsTime, toEnd)
            .orderByDesc(FocusObservation::getObsTime)
            .orderByDesc(FocusObservation::getId));
        List<JSONObject> observationList = new ArrayList<>();
        for (int i = 0; i < observations.size() && i < OBSERVATION_SNAPSHOT_MAX; i++) {
            FocusObservation obs = observations.get(i);
            JSONObject o = new JSONObject();
            o.set("id", obs.getId());
            o.set("scene", obs.getScene());
            o.set("tags", StrUtil.isBlank(obs.getTags()) ? List.of() : List.of(obs.getTags().split(",")));
            o.set("content", obs.getContent());
            o.set("obsTime", formatDate(obs.getObsTime()));
            o.set("dataSource", obs.getDataSource());
            observationList.add(o);
        }
        JSONObject observationSummary = new JSONObject();
        observationSummary.set("count", observations.size());
        observationSummary.set("items", observationList);

        // 来源标识
        Set<String> legend = new LinkedHashSet<>();
        for (FocusTrainingSession s : sessions) {
            legend.add(legendLabel(FocusConstants.DATA_SOURCE_REAL.equals(s.getDataSource()) ? "真实采集"
                : FocusConstants.DATA_SOURCE_DEMO.equals(s.getDataSource()) ? "演示模拟" : "人工录入"));
        }
        for (FocusObservation obs : observations) {
            legend.add(legendLabel(FocusConstants.OBS_DATA_SOURCE_DEVICE.equals(obs.getDataSource()) ? "真实采集"
                : FocusConstants.DATA_SOURCE_DEMO.equals(obs.getDataSource()) ? "演示模拟" : "专业观察"));
        }
        if (legend.isEmpty()) {
            legend.add("真实采集");
        }

        String suggestions = buildSuggestions(trend, avgBase, avgCurrent, goalText.toString());

        JSONObject childObj = new JSONObject();
        childObj.set("id", child.getId());
        childObj.set("name", child.getName());
        childObj.set("childNo", child.getChildNo());
        childObj.set("gender", child.getGender());
        childObj.set("birthDate", child.getBirthDate() == null ? null : child.getBirthDate().toString());

        JSONObject planObj = new JSONObject();
        planObj.set("id", plan.getId());
        planObj.set("planNo", plan.getPlanNo());
        planObj.set("planType", plan.getPlanType());
        planObj.set("versionNo", plan.getVersionNo());
        planObj.set("cycleStart", plan.getCycleStart() == null ? null : plan.getCycleStart().toString());
        planObj.set("cycleEnd", plan.getCycleEnd() == null ? null : plan.getCycleEnd().toString());

        JSONObject period = new JSONObject();
        period.set("start", periodStart.toString());
        period.set("end", periodEnd.toString());

        List<JSONObject> assessmentList = new ArrayList<>();
        assessmentList.add(assessmentSummary(base, "base"));
        if (current != null && !Objects.equals(current.getId(), base.getId())) {
            assessmentList.add(assessmentSummary(current, "current"));
        }

        JSONObject reviewObj = new JSONObject();
        reviewObj.set("id", review.getId());
        reviewObj.set("reviewNo", review.getReviewNo());
        reviewObj.set("reviewDate", review.getReviewDate() == null ? null : review.getReviewDate().toString());
        reviewObj.set("overallRate", review.getOverallRate());
        reviewObj.set("comment", review.getComment());
        reviewObj.set("itemCount", reviewItems.size());

        JSONObject trendDetail = new JSONObject();
        trendDetail.set("baseAvgRatio", avgBase);
        trendDetail.set("currentAvgRatio", avgCurrent);
        trendDetail.set("delta", diff.setScale(2, RoundingMode.HALF_UP));
        trendDetail.set("threshold", TREND_THRESHOLD);

        JSONObject snapshot = new JSONObject();
        snapshot.set("child", childObj);
        snapshot.set("plan", planObj);
        snapshot.set("period", period);
        snapshot.set("assessments", assessmentList);
        snapshot.set("radar", radar);
        snapshot.set("dimensions", dimensionList);
        snapshot.set("goalAchievement", goalAchievements);
        snapshot.set("training", training);
        snapshot.set("observations", observationSummary);
        snapshot.set("review", reviewObj);
        snapshot.set("trend", trend);
        snapshot.set("trendDetail", trendDetail);
        snapshot.set("suggestions", suggestions);
        snapshot.set("dataSourceLegend", new ArrayList<>(legend));
        snapshot.set("disclaimer", FocusConstants.REPORT_DISCLAIMER);
        snapshot.set("generatedAt", LocalDateTime.now().format(TIME_FMT));
        return snapshot;
    }

    /** 基线评估：优先计划引用的基线评估（须已完成），否则最早一份已完成评估。 */
    private FocusAssessment resolveBaseline(String tenantId, FocusIepPlan plan, List<FocusAssessment> completed) {
        if (plan != null && plan.getSourceAssessmentId() != null && plan.getSourceAssessmentId() > 0) {
            FocusAssessment referenced = assessmentMapper.selectById(plan.getSourceAssessmentId());
            if (referenced != null
                && FocusConstants.ASSESS_STATUS_DONE.equals(referenced.getStatus())
                && Objects.equals(referenced.getChildId(), plan.getChildId())) {
                return referenced;
            }
        }
        return completed.isEmpty() ? null : completed.get(0);
    }

    /** 当前评估：周期结束日前最近一份已完成评估（排除基线）。 */
    private FocusAssessment resolveCurrent(List<FocusAssessment> completed, FocusAssessment base) {
        if (completed == null || completed.isEmpty()) {
            return base;
        }
        for (int i = completed.size() - 1; i >= 0; i--) {
            FocusAssessment candidate = completed.get(i);
            if (base == null || !Objects.equals(candidate.getId(), base.getId())) {
                return candidate;
            }
        }
        return base;
    }

    private Map<String, BigDecimal> parseDimScores(String json) {
        Map<String, BigDecimal> map = new HashMap<>();
        if (StrUtil.isBlank(json)) {
            return map;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            for (String key : obj.keySet()) {
                Object raw = obj.get(key);
                if (raw == null) {
                    continue;
                }
                try {
                    map.put(key, new BigDecimal(String.valueOf(raw)));
                } catch (NumberFormatException ignored) {
                    map.put(key, BigDecimal.ZERO);
                }
            }
        } catch (Exception e) {
            log.warn("解析评估维度得分失败: {}", e.getMessage());
        }
        return map;
    }

    private BigDecimal ratio(BigDecimal score, BigDecimal max) {
        if (score == null || max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal value = score.multiply(HUNDRED).divide(max, 2, RoundingMode.HALF_UP);
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (value.compareTo(HUNDRED) > 0) {
            return HUNDRED.setScale(2, RoundingMode.HALF_UP);
        }
        return value;
    }

    private BigDecimal average(BigDecimal sum, int count) {
        if (count <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return sum.divide(new BigDecimal(count), 2, RoundingMode.HALF_UP);
    }

    private JSONObject assessmentSummary(FocusAssessment a, String role) {
        JSONObject obj = new JSONObject();
        obj.set("id", a.getId());
        obj.set("assessmentNo", a.getAssessmentNo());
        obj.set("assessType", a.getAssessType());
        obj.set("assessDate", a.getAssessDate() == null ? null : a.getAssessDate().toString());
        obj.set("totalScore", a.getTotalScore());
        obj.set("role", role);
        return obj;
    }

    private String buildSuggestions(String trend, BigDecimal avgBase, BigDecimal avgCurrent, String goalText) {
        StringBuilder sb = new StringBuilder();
        sb.append("一、总体情况：本周期能力平均表现由 ").append(avgBase).append("% 变化为 ")
            .append(avgCurrent).append("%（趋势：").append(trend).append("）。\n");
        sb.append("二、目标达成：").append(StrUtil.isBlank(goalText) ? "本周期暂无评量目标。" : goalText).append("。\n");
        if ("提高".equals(trend)) {
            sb.append("三、训练建议：继续保持当前训练强度与节奏，巩固已提升维度，并逐步增加任务难度。\n");
        } else if ("下降".equals(trend)) {
            sb.append("三、训练建议：建议复核训练计划与执行情况，适当提高薄弱维度训练频次，并增加专业观察记录。\n");
        } else {
            sb.append("三、训练建议：维持当前训练安排，结合目标达成情况适度调整任务难度与训练频次。\n");
        }
        sb.append("四、家园配合：请家长关注儿童日常表现，按训练计划完成家庭巩固活动，并定期与教师沟通反馈。");
        String text = sb.toString();
        return text.length() > SUGGESTION_MAX ? text.substring(0, SUGGESTION_MAX) : text;
    }

    private String legendLabel(String label) {
        return label;
    }

    private Date startOfDay(LocalDate date) {
        return Timestamp.valueOf(date.atStartOfDay());
    }

    private String formatDate(Date date) {
        if (date == null) {
            return null;
        }
        return LocalDateTime.ofInstant(date.toInstant(), java.time.ZoneId.systemDefault()).format(TIME_FMT);
    }
}
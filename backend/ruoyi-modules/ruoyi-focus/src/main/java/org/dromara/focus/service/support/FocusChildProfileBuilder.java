package org.dromara.focus.service.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.vo.FocusChildProfileVo;
import org.dromara.focus.domain.vo.FocusChildProfileVo.AssessmentPoint;
import org.dromara.focus.domain.vo.FocusChildProfileVo.DimensionProfile;
import org.dromara.focus.domain.vo.FocusChildProfileVo.GoalItem;
import org.dromara.focus.domain.vo.FocusChildProfileVo.ObservationItem;
import org.dromara.focus.domain.vo.FocusChildProfileVo.PlanProfile;
import org.dromara.focus.domain.vo.FocusChildProfileVo.RecentSession;
import org.dromara.focus.domain.vo.FocusChildProfileVo.ReviewItem;
import org.dromara.focus.domain.vo.FocusChildProfileVo.TimelineItem;
import org.dromara.focus.domain.vo.FocusChildProfileVo.TrainingWeekPoint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 儿童 360° 全景档案聚合构建器。
 *
 * <p>全部数据由当前租户下该儿童的真实业务记录聚合，不补造数据；缺失的模块返回空集合或空值，
 * 前端按「待补充」展示。</p>
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Component
public class FocusChildProfileBuilder {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MM/dd");

    private static final Map<String, String> ASSESS_TYPE_LABELS = Map.of(
        "1", "基线评估", "2", "阶段评估", "3", "复评");
    private static final Map<String, String> PLAN_TYPE_LABELS = Map.of(
        "1", "IEP 个别化教育计划", "2", "IRP 个别化康复计划", "3", "送教上门教育康复方案");
    private static final Map<String, String> PLAN_STATUS_LABELS = Map.of(
        "0", "草稿", "1", "待审议", "2", "待签字", "3", "已生效",
        "4", "执行中", "5", "待复评", "6", "已结案", "7", "已修订");
    private static final Map<String, String> GOAL_STATUS_LABELS = Map.of(
        "1", "未开始", "2", "进行中", "3", "已达成", "4", "未达成", "5", "已调整", "6", "已取消");
    private static final Map<String, String> ACHIEVE_LABELS = Map.of(
        "1", "达成", "2", "部分达成", "3", "未达成", "4", "不再适用");
    private static final Map<String, String> REVIEW_STATUS_LABELS = Map.of(
        "0", "待评", "1", "待复核", "2", "已确认", "3", "已作废");
    private static final Map<String, String> OBS_SCENE_LABELS = Map.of(
        "1", "课堂", "2", "训练", "3", "家庭");

    private final JdbcTemplate jdbcTemplate;

    public FocusChildProfileVo build(FocusChild child) {
        FocusChildProfileVo vo = new FocusChildProfileVo();
        Long childId = child.getId();
        String tenantId = StrUtil.blankToDefault(child.getTenantId(), "000000");
        vo.setChildId(childId);
        vo.setAgeMonths(ageMonths(child.getBirthDate(), LocalDate.now()));

        // ---------- 训练累计指标 ----------
        Map<String, Object> trainStats = jdbcTemplate.queryForMap(
            "select count(*) total_sessions, coalesce(sum(duration_sec), 0) total_sec, "
                + "count(distinct date(start_time)) training_days "
                + "from focus_training_session where tenant_id = ? and child_id = ? and status = '1'",
            tenantId, childId);
        int totalSessions = intVal(trainStats.get("total_sessions"));
        int totalSec = intVal(trainStats.get("total_sec"));
        vo.setTotalSessions(totalSessions);
        vo.setTotalMinutes((int) Math.round(totalSec / 60.0));
        vo.setTrainingDays(intVal(trainStats.get("training_days")));

        Map<String, Object> attempt = jdbcTemplate.queryForMap(
            "select coalesce(sum(case when status = '1' then 1 else 0 end), 0) done, "
                + "coalesce(sum(case when status = '2' then 1 else 0 end), 0) aborted "
                + "from focus_training_session where tenant_id = ? and child_id = ? and status in ('1', '2')",
            tenantId, childId);
        int done = intVal(attempt.get("done"));
        int aborted = intVal(attempt.get("aborted"));
        vo.setCompletionRate(done + aborted > 0 ? percent(done, done + aborted) : null);

        vo.setAssessmentCount(count(
            "select count(*) from focus_assessment where tenant_id = ? and child_id = ? and status = '3' and del_flag = '0'",
            tenantId, childId));
        vo.setObservationCount(count(
            "select count(*) from focus_observation where tenant_id = ? and child_id = ? and del_flag = '0'",
            tenantId, childId));
        vo.setReportCount(count(
            "select count(*) from focus_report where tenant_id = ? and child_id = ? and del_flag = '0'",
            tenantId, childId));

        // ---------- 维度与评估 ----------
        List<Map<String, Object>> dimensionRows = jdbcTemplate.queryForList(
            "select dimension_code, dimension_name from focus_dimension "
                + "where tenant_id = ? and status = '0' and del_flag = '0' order by sort_order, id",
            tenantId);
        Map<String, BigDecimal> maxScoreByCode = new HashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(
            "select dimension_code, coalesce(sum(weight), 0) max_score from focus_assess_task "
                + "where tenant_id = ? and del_flag = '0' group by dimension_code", tenantId)) {
            maxScoreByCode.put(str(row.get("dimension_code")), dec(row.get("max_score")));
        }
        Map<String, String> dimNameByCode = new LinkedHashMap<>();
        for (Map<String, Object> row : dimensionRows) {
            dimNameByCode.put(str(row.get("dimension_code")), str(row.get("dimension_name")));
        }

        List<Map<String, Object>> assessRows = jdbcTemplate.queryForList(
            "select id, assessment_no, assess_type, assess_date, total_score, dim_scores_json "
                + "from focus_assessment where tenant_id = ? and child_id = ? and status = '3' and del_flag = '0' "
                + "order by assess_date asc, id asc", tenantId, childId);
        List<AssessmentPoint> points = new ArrayList<>();
        List<Map<String, BigDecimal>> scoreMaps = new ArrayList<>();
        for (Map<String, Object> row : assessRows) {
            Map<String, BigDecimal> scores = parseScores(str(row.get("dim_scores_json")));
            scoreMaps.add(scores);
            AssessmentPoint point = new AssessmentPoint();
            point.setAssessmentId(longVal(row.get("id")));
            point.setAssessmentNo(str(row.get("assessment_no")));
            point.setAssessType(str(row.get("assess_type")));
            point.setAssessTypeLabel(label(ASSESS_TYPE_LABELS, point.getAssessType(), "评估"));
            point.setAssessDate(dateStr(row.get("assess_date")));
            point.setTotalScore(dec(row.get("total_score")));
            for (String code : dimNameByCode.keySet()) {
                point.getRatios().put(code, ratio(scores.get(code), maxScoreByCode.get(code)));
            }
            points.add(point);
        }
        vo.setAssessmentTrend(points);

        Map<String, BigDecimal> baseScores = scoreMaps.isEmpty() ? new HashMap<>() : scoreMaps.get(0);
        Map<String, BigDecimal> latestScores = scoreMaps.isEmpty() ? new HashMap<>() : scoreMaps.get(scoreMaps.size() - 1);
        if (!points.isEmpty()) {
            vo.setBaselineScore(points.get(0).getTotalScore());
            vo.setLatestScore(points.get(points.size() - 1).getTotalScore());
            if (vo.getBaselineScore() != null && vo.getLatestScore() != null) {
                vo.setScoreDelta(vo.getLatestScore().subtract(vo.getBaselineScore()).setScale(1, RoundingMode.HALF_UP));
            }
        }
        for (String code : dimNameByCode.keySet()) {
            DimensionProfile d = new DimensionProfile();
            d.setDimensionCode(code);
            d.setDimensionName(dimNameByCode.get(code));
            BigDecimal max = maxScoreByCode.getOrDefault(code, BigDecimal.ZERO);
            d.setMaxScore(scale1(max));
            BigDecimal baseScore = baseScores.getOrDefault(code, BigDecimal.ZERO);
            BigDecimal latestScore = latestScores.getOrDefault(code, BigDecimal.ZERO);
            d.setBaselineScore(scale1(baseScore));
            d.setLatestScore(scale1(latestScore));
            BigDecimal baseRatio = points.isEmpty() ? BigDecimal.ZERO : ratio(baseScore, max);
            BigDecimal latestRatio = points.isEmpty() ? BigDecimal.ZERO : ratio(latestScore, max);
            d.setBaselineRatio(baseRatio);
            d.setLatestRatio(latestRatio);
            d.setDelta(latestRatio.subtract(baseRatio).setScale(1, RoundingMode.HALF_UP));
            d.setLevelLabel(points.isEmpty() ? "待评估" : levelLabel(latestRatio));
            vo.getDimensions().add(d);
        }

        // ---------- 近 8 周训练趋势 ----------
        vo.setTrainingTrend(buildTrainingTrend(tenantId, childId));

        // ---------- 当前计划与目标 ----------
        PlanProfile plan = buildPlan(tenantId, childId);
        vo.setCurrentPlan(plan);
        if (plan != null) {
            buildGoals(tenantId, plan.getId(), dimNameByCode, vo);
        }

        // ---------- 阶段评量 ----------
        List<Map<String, Object>> reviewRows = jdbcTemplate.queryForList(
            "select r.id, r.review_no, r.plan_id, r.plan_version, r.review_date, r.status, r.overall_rate, r.comment, "
                + "p.plan_no from focus_stage_review r left join focus_iep_plan p on p.id = r.plan_id "
                + "where r.tenant_id = ? and r.child_id = ? and r.del_flag = '0' "
                + "order by r.review_date desc, r.id desc limit 5", tenantId, childId);
        BigDecimal latestConfirmedRate = null;
        for (Map<String, Object> row : reviewRows) {
            ReviewItem item = new ReviewItem();
            item.setId(longVal(row.get("id")));
            item.setReviewNo(str(row.get("review_no")));
            item.setPlanNo(str(row.get("plan_no")));
            item.setPlanVersion(intObj(row.get("plan_version")));
            item.setReviewDate(dateStr(row.get("review_date")));
            item.setStatus(str(row.get("status")));
            item.setStatusLabel(label(REVIEW_STATUS_LABELS, item.getStatus(), "—"));
            item.setOverallRate(dec(row.get("overall_rate")));
            item.setComment(str(row.get("comment")));
            vo.getReviews().add(item);
            if (latestConfirmedRate == null && "2".equals(item.getStatus()) && item.getOverallRate() != null) {
                latestConfirmedRate = item.getOverallRate();
            }
        }
        vo.setGoalRate(latestConfirmedRate);
        if (vo.getGoalRate() == null && vo.getTotalGoalCount() != null && vo.getTotalGoalCount() > 0) {
            vo.setGoalRate(percent(vo.getAchievedGoalCount(), vo.getTotalGoalCount()));
        }

        // ---------- 观察记录 ----------
        List<Map<String, Object>> obsRows = jdbcTemplate.queryForList(
            "select o.id, o.scene, o.content, o.obs_time, u.nick_name recorder_name "
                + "from focus_observation o left join sys_user u on u.user_id = o.recorder_id "
                + "where o.tenant_id = ? and o.child_id = ? and o.del_flag = '0' "
                + "order by o.obs_time desc, o.id desc limit 6", tenantId, childId);
        for (Map<String, Object> row : obsRows) {
            ObservationItem item = new ObservationItem();
            item.setId(longVal(row.get("id")));
            item.setScene(str(row.get("scene")));
            item.setSceneLabel(label(OBS_SCENE_LABELS, item.getScene(), "观察"));
            item.setContent(str(row.get("content")));
            item.setObsTime(dateTimeStr(row.get("obs_time")));
            item.setRecorderName(str(row.get("recorder_name")));
            vo.getObservations().add(item);
        }

        // ---------- 近期完成训练 ----------
        List<Map<String, Object>> sessionRows = jdbcTemplate.queryForList(
            "select s.id, s.start_time, s.duration_sec, s.metrics_json, l.level_name, tp.plan_item_no "
                + "from focus_training_session s "
                + "left join focus_level l on l.id = s.level_id "
                + "left join focus_training_plan tp on tp.id = s.plan_item_id "
                + "where s.tenant_id = ? and s.child_id = ? and s.status = '1' "
                + "order by s.start_time desc, s.id desc limit 6", tenantId, childId);
        for (Map<String, Object> row : sessionRows) {
            RecentSession item = new RecentSession();
            item.setId(longVal(row.get("id")));
            item.setStartTime(dateTimeStr(row.get("start_time")));
            item.setDurationSec(intObj(row.get("duration_sec")));
            item.setLevelName(str(row.get("level_name")));
            item.setPlanItemNo(str(row.get("plan_item_no")));
            parseSessionMetrics(str(row.get("metrics_json")), item);
            vo.getRecentSessions().add(item);
        }

        // ---------- 成长时间轴 ----------
        vo.setTimeline(buildTimeline(child, tenantId, points, vo, reviewRows));
        return vo;
    }

    private List<TrainingWeekPoint> buildTrainingTrend(String tenantId, Long childId) {
        LocalDate thisMonday = LocalDate.now().with(DayOfWeek.MONDAY);
        LocalDate startWeek = thisMonday.minusWeeks(7);
        Map<LocalDate, WeekBucket> buckets = new LinkedHashMap<>();
        for (int i = 0; i < 8; i++) {
            LocalDate week = startWeek.plusWeeks(i);
            buckets.put(week, new WeekBucket(week));
        }
        java.sql.Date from = java.sql.Date.valueOf(startWeek);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select date(start_time) d, status, count(*) n, coalesce(sum(duration_sec), 0) sec "
                + "from focus_training_session "
                + "where tenant_id = ? and child_id = ? and status in ('1', '2') and start_time >= ? "
                + "group by date(start_time), status order by date(start_time)", tenantId, childId, from);
        for (Map<String, Object> row : rows) {
            LocalDate d = localDate(row.get("d"));
            if (d == null) {
                continue;
            }
            LocalDate week = d.with(DayOfWeek.MONDAY);
            WeekBucket bucket = buckets.get(week);
            if (bucket == null) {
                continue;
            }
            int n = intVal(row.get("n"));
            if ("1".equals(str(row.get("status")))) {
                bucket.done += n;
                bucket.sec += intVal(row.get("sec"));
                bucket.days.add(d);
            } else {
                bucket.aborted += n;
            }
        }
        List<TrainingWeekPoint> result = new ArrayList<>();
        for (WeekBucket bucket : buckets.values()) {
            TrainingWeekPoint point = new TrainingWeekPoint();
            point.setWeekStart(bucket.week.toString());
            point.setLabel(bucket.week.format(MONTH_DAY));
            point.setSessionCount(bucket.done);
            point.setMinutes((int) Math.round(bucket.sec / 60.0));
            point.setDays(bucket.days.size());
            point.setCompletionRate(bucket.done + bucket.aborted > 0
                ? percent(bucket.done, bucket.done + bucket.aborted) : null);
            result.add(point);
        }
        return result;
    }

    private PlanProfile buildPlan(String tenantId, Long childId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id, plan_no, plan_type, version_no, status, cycle_start, cycle_end, next_review_date, "
                + "summary, effective_at, create_time from focus_iep_plan "
                + "where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "order by is_current desc, version_no desc, id desc limit 1", tenantId, childId);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        PlanProfile plan = new PlanProfile();
        plan.setId(longVal(row.get("id")));
        plan.setPlanNo(str(row.get("plan_no")));
        plan.setPlanType(str(row.get("plan_type")));
        plan.setPlanTypeLabel(label(PLAN_TYPE_LABELS, plan.getPlanType(), "个别化计划"));
        plan.setVersionNo(intObj(row.get("version_no")));
        plan.setStatus(str(row.get("status")));
        plan.setStatusLabel(label(PLAN_STATUS_LABELS, plan.getStatus(), "—"));
        plan.setCycleStart(dateStr(row.get("cycle_start")));
        plan.setCycleEnd(dateStr(row.get("cycle_end")));
        plan.setNextReviewDate(dateStr(row.get("next_review_date")));
        plan.setEffectiveAt(dateTimeStr(row.get("effective_at") != null ? row.get("effective_at") : row.get("create_time")));
        plan.setSummary(str(row.get("summary")));
        Map<String, Object> itemStats = jdbcTemplate.queryForMap(
            "select count(*) total_items, coalesce(sum(case when exec_status in ('1', '2') then 1 else 0 end), 0) running_items "
                + "from focus_training_plan where tenant_id = ? and plan_id = ? and del_flag = '0' and status = '1'",
            tenantId, plan.getId());
        plan.setItemCount(intVal(itemStats.get("total_items")));
        plan.setRunningItemCount(intVal(itemStats.get("running_items")));
        return plan;
    }

    private void buildGoals(String tenantId, Long planId, Map<String, String> dimNameByCode, FocusChildProfileVo vo) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select g.id, g.goal_no, g.goal_type, g.dimension_code, g.goal_desc, g.baseline_value, g.target_value, g.status, "
                + "(select i.achieve_level from focus_stage_review_item i "
                + " join focus_stage_review r on r.id = i.review_id "
                + " where i.goal_id = g.id and r.status = '2' and r.del_flag = '0' "
                + " order by r.review_date desc, r.id desc limit 1) achieve_level "
                + "from focus_iep_goal g where g.tenant_id = ? and g.plan_id = ? and g.del_flag = '0' "
                + "and g.status <> '6' order by g.sort_order, g.id", tenantId, planId);
        int achieved = 0;
        for (Map<String, Object> row : rows) {
            GoalItem g = new GoalItem();
            g.setId(longVal(row.get("id")));
            g.setGoalNo(str(row.get("goal_no")));
            g.setGoalType(str(row.get("goal_type")));
            g.setDimensionCode(str(row.get("dimension_code")));
            g.setDimensionName(dimNameByCode.get(g.getDimensionCode()));
            g.setGoalDesc(str(row.get("goal_desc")));
            g.setBaselineValue(str(row.get("baseline_value")));
            g.setTargetValue(str(row.get("target_value")));
            g.setStatus(str(row.get("status")));
            g.setStatusLabel(label(GOAL_STATUS_LABELS, g.getStatus(), "—"));
            g.setAchieveLevel(str(row.get("achieve_level")));
            g.setAchieveLabel(label(ACHIEVE_LABELS, g.getAchieveLevel(), null));
            if ("3".equals(g.getStatus())) {
                achieved++;
            }
            vo.getGoals().add(g);
        }
        vo.setTotalGoalCount(rows.size());
        vo.setAchievedGoalCount(achieved);
    }

    private List<TimelineItem> buildTimeline(FocusChild child, String tenantId,
                                             List<AssessmentPoint> points, FocusChildProfileVo vo,
                                             List<Map<String, Object>> reviewRows) {
        List<TimelineItem> timeline = new ArrayList<>();
        if (child.getIntakeDate() != null) {
            timeline.add(event(child.getIntakeDate() + " 00:00", "intake", "入训建档",
                "进入" + StrUtil.blankToDefault(child.getClassName(), "康教融合") + "开始个别化支持"));
        }
        for (AssessmentPoint point : points) {
            timeline.add(event(point.getAssessDate() + " 00:00", "assessment",
                point.getAssessTypeLabel() + "完成",
                point.getAssessmentNo() + " · 综合得分 " + fmt(point.getTotalScore())));
        }
        for (ReviewItem review : vo.getReviews()) {
            if ("2".equals(review.getStatus()) || "1".equals(review.getStatus())) {
                timeline.add(event(review.getReviewDate() + " 00:00", "review",
                    "阶段评量" + ("2".equals(review.getStatus()) ? "已确认" : "待复核"),
                    review.getReviewNo() + (review.getOverallRate() == null ? "" : " · 目标达成率 " + fmt(review.getOverallRate()) + "%")));
            }
        }
        if (vo.getCurrentPlan() != null) {
            PlanProfile plan = vo.getCurrentPlan();
            timeline.add(event(plan.getEffectiveAt(), "plan", "IEP 计划生效",
                plan.getPlanNo() + " · 第 " + plan.getVersionNo() + " 版 · " + plan.getStatusLabel()));
        }
        for (ObservationItem obs : vo.getObservations()) {
            timeline.add(event(obs.getObsTime(), "observation", "观察记录 · " + obs.getSceneLabel(),
                StrUtil.subPre(obs.getContent(), 48)));
        }
        List<Map<String, Object>> reports = jdbcTemplate.queryForList(
            "select report_no, status, period_start, period_end, signed_at, create_time from focus_report "
                + "where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "order by create_time desc, id desc limit 5", tenantId, child.getId());
        for (Map<String, Object> row : reports) {
            String status = str(row.get("status"));
            String when = dateTimeStr(row.get("signed_at") != null ? row.get("signed_at") : row.get("create_time"));
            String period = dateStr(row.get("period_start")) + " ~ " + dateStr(row.get("period_end"));
            timeline.add(event(when, "report", "2".equals(status) ? "阶段报告已签发" : "阶段报告已生成",
                str(row.get("report_no")) + " · " + period));
        }
        if (!vo.getRecentSessions().isEmpty() && vo.getTotalSessions() != null && vo.getTotalSessions() > 0) {
            RecentSession latest = vo.getRecentSessions().get(0);
            timeline.add(event(latest.getStartTime(), "training", "累计完成 " + vo.getTotalSessions() + " 次训练",
                "累计 " + vo.getTotalMinutes() + " 分钟 · 坚持 " + vo.getTrainingDays() + " 个训练日"));
        }
        timeline.sort(Comparator.comparing(TimelineItem::getOccurredAt,
            Comparator.nullsLast(Comparator.reverseOrder())));
        if (timeline.size() > 12) {
            return new ArrayList<>(timeline.subList(0, 12));
        }
        return timeline;
    }

    private TimelineItem event(String occurredAt, String type, String title, String description) {
        TimelineItem item = new TimelineItem();
        item.setOccurredAt(occurredAt);
        item.setType(type);
        item.setTitle(title);
        item.setDescription(description);
        return item;
    }

    private void parseSessionMetrics(String json, RecentSession item) {
        if (StrUtil.isBlank(json)) {
            return;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            BigDecimal accuracy = obj.getBigDecimal("accuracy");
            BigDecimal completion = obj.getBigDecimal("completion");
            if (accuracy != null) {
                item.setAccuracy(accuracy.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP));
            }
            if (completion != null) {
                item.setCompletion(completion.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP));
            }
        } catch (Exception ignored) {
            // 指标 JSON 异常不影响档案展示
        }
    }

    private Map<String, BigDecimal> parseScores(String json) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        if (StrUtil.isBlank(json)) {
            return map;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            for (String key : obj.keySet()) {
                BigDecimal value = obj.getBigDecimal(key);
                if (value != null) {
                    map.put(key, value);
                }
            }
        } catch (Exception ignored) {
            // 维度得分 JSON 异常时返回空映射
        }
        return map;
    }

    private static int ageMonths(LocalDate birthDate, LocalDate today) {
        if (birthDate == null || today.isBefore(birthDate)) {
            return 0;
        }
        return (int) Math.max(0, ChronoUnit.MONTHS.between(birthDate, today));
    }

    private static BigDecimal ratio(BigDecimal score, BigDecimal max) {
        if (score == null || max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        BigDecimal value = score.multiply(BigDecimal.valueOf(100))
            .divide(max, 1, RoundingMode.HALF_UP);
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        if (value.compareTo(BigDecimal.valueOf(100)) > 0) {
            return BigDecimal.valueOf(100).setScale(1, RoundingMode.HALF_UP);
        }
        return value;
    }

    private static BigDecimal percent(int part, int total) {
        if (total <= 0) {
            return null;
        }
        return BigDecimal.valueOf(part).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }

    private static BigDecimal scale1(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }

    private static String levelLabel(BigDecimal ratio) {
        if (ratio == null) {
            return "待评估";
        }
        if (ratio.compareTo(BigDecimal.valueOf(80)) >= 0) {
            return "优势表现";
        }
        if (ratio.compareTo(BigDecimal.valueOf(60)) >= 0) {
            return "稳步发展";
        }
        if (ratio.compareTo(BigDecimal.valueOf(40)) >= 0) {
            return "持续提升";
        }
        return "重点支持";
    }

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private static BigDecimal dec(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal b) {
            return b;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer intObj(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }

    private static int intVal(Object value) {
        Integer v = intObj(value);
        return v == null ? 0 : v;
    }

    private static Long longVal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String label(Map<String, String> labels, String key, String fallback) {
        if (key == null) {
            return fallback;
        }
        return labels.getOrDefault(key, fallback);
    }

    private static String fmt(BigDecimal value) {
        return value == null ? "—" : value.setScale(1, RoundingMode.HALF_UP).toPlainString();
    }

    private static String dateStr(Object value) {
        LocalDate d = localDate(value);
        return d == null ? null : d.toString();
    }

    private static LocalDate localDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate d) {
            return d;
        }
        if (value instanceof java.sql.Date d) {
            return d.toLocalDate();
        }
        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime().toLocalDate();
        }
        if (value instanceof LocalDateTime dt) {
            return dt.toLocalDate();
        }
        String text = String.valueOf(value);
        if (text.length() >= 10) {
            try {
                return LocalDate.parse(text.substring(0, 10));
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private static String dateTimeStr(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime().format(DATE_TIME);
        }
        if (value instanceof LocalDateTime dt) {
            return dt.format(DATE_TIME);
        }
        if (value instanceof Date d) {
            return new Timestamp(d.getTime()).toLocalDateTime().format(DATE_TIME);
        }
        String text = String.valueOf(value);
        if (text.length() >= 16) {
            return text.substring(0, 16);
        }
        if (text.length() == 10) {
            return text + " 00:00";
        }
        return text;
    }

    private static class WeekBucket {
        private final LocalDate week;
        private int done;
        private int aborted;
        private int sec;
        private final Set<LocalDate> days = new HashSet<>();

        private WeekBucket(LocalDate week) {
            this.week = week;
        }
    }
}
package org.dromara.focus.domain.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusStageReview;
import org.dromara.focus.domain.FocusStageReviewItem;
import org.dromara.focus.domain.FocusTrainingSession;
import org.dromara.focus.domain.vo.FocusSessionDimensionShareVo;
import org.dromara.focus.domain.vo.FocusSessionSummaryVo;
import org.dromara.focus.domain.vo.FocusTrainingGoalProgressVo;
import org.dromara.focus.domain.vo.FocusTrainingPeriodSummaryVo;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusStageReviewItemMapper;
import org.dromara.focus.mapper.FocusStageReviewMapper;
import org.dromara.focus.mapper.FocusTrainingSessionMapper;
import org.dromara.focus.service.IFocusTrainingSessionService;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 训练数据聚合领域服务实现（DS08，F7.3 / T20）。
 *
 * <p>口径：</p>
 * <ul>
 *   <li>训练次数与时长只统计 status=1 的完成场次；出勤率与维度占比沿用
 *       {@link IFocusTrainingSessionService#summary} 的统一口径；</li>
 *   <li>目标进度取当前版本且处于已生效 / 执行中 / 待复评状态的计划下未取消的短期目标，
 *       统计周期内关联该目标的完成场次与时长，并带出最近一次已确认阶段评量的达成程度；</li>
 *   <li>周周期为周一至周日（ISO 周），月周期为自然月 1 日至月末。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Component
@RequiredArgsConstructor
public class TrainingDataAggregatorImpl implements TrainingDataAggregator {

    private static final Set<String> RUNNING_PLAN_STATUSES = Set.of(FocusConstants.PLAN_STATUS_EFFECTIVE,
        FocusConstants.PLAN_STATUS_EXECUTING, FocusConstants.PLAN_STATUS_STAGE_REVIEW);

    private final IFocusTrainingSessionService sessionService;
    private final FocusTrainingSessionMapper sessionMapper;
    private final FocusIepPlanMapper planMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusStageReviewMapper stageReviewMapper;
    private final FocusStageReviewItemMapper stageReviewItemMapper;
    private final FocusDimensionMapper dimensionMapper;

    @Override
    public FocusTrainingPeriodSummaryVo aggregate(Long childId, LocalDate from, LocalDate to) {
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new ServiceException("开始日期不能晚于结束日期", 400);
        }
        String tenantId = tenantId();
        FocusSessionSummaryVo summary = sessionService.summary(childId,
            from == null ? null : from.format(DateTimeFormatter.ISO_LOCAL_DATE),
            to == null ? null : to.format(DateTimeFormatter.ISO_LOCAL_DATE));

        FocusTrainingPeriodSummaryVo vo = new FocusTrainingPeriodSummaryVo();
        vo.setChildId(summary.getChildId());
        vo.setChildNo(summary.getChildNo());
        vo.setChildName(summary.getChildName());
        vo.setFrom(from);
        vo.setTo(to);
        vo.setSessionCount(summary.getSessionCount());
        vo.setTotalDurationSec(summary.getTotalDurationSec());
        vo.setTotalMinutes(summary.getTotalMinutes());
        vo.setScheduleCount(summary.getScheduleCount());
        vo.setCheckedCount(summary.getCheckedCount());
        vo.setAttendedCount(summary.getAttendedCount());
        vo.setAttendanceRate(summary.getAttendanceRate());
        vo.setDimensionShares(summary.getDimensionShares() == null
            ? new ArrayList<>() : new ArrayList<>(summary.getDimensionShares()));
        vo.setGoalProgress(buildGoalProgress(tenantId, childId, from, to));
        return vo;
    }

    @Override
    public FocusTrainingPeriodSummaryVo periodSummary(Long childId, String periodType, String anchor) {
        String type = StrUtil.trimToNull(periodType);
        if (type == null) {
            throw new ServiceException("周期类型不能为空（week / month）", 400);
        }
        type = type.toLowerCase();
        LocalDate anchorDate = parseAnchor(anchor);
        LocalDate from;
        LocalDate to;
        if (FocusConstants.PERIOD_TYPE_WEEK.equals(type)) {
            from = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            to = from.plusDays(6);
        } else if (FocusConstants.PERIOD_TYPE_MONTH.equals(type)) {
            from = anchorDate.withDayOfMonth(1);
            to = anchorDate.with(TemporalAdjusters.lastDayOfMonth());
        } else {
            throw new ServiceException("周期类型不合法（week / month）", 400);
        }
        FocusTrainingPeriodSummaryVo vo = aggregate(childId, from, to);
        vo.setPeriodType(type);
        vo.setAnchorDate(anchorDate);
        return vo;
    }

    private List<FocusTrainingGoalProgressVo> buildGoalProgress(String tenantId, Long childId,
                                                                LocalDate from, LocalDate to) {
        List<FocusIepPlan> plans = planMapper.selectList(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getChildId, childId)
            .eq(FocusIepPlan::getIsCurrent, "1")
            .eq(FocusIepPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .in(FocusIepPlan::getStatus, RUNNING_PLAN_STATUSES)
            .orderByAsc(FocusIepPlan::getId));
        if (plans.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> planIds = plans.stream().map(FocusIepPlan::getId).toList();
        List<FocusIepGoal> goals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .in(FocusIepGoal::getPlanId, planIds)
            .eq(FocusIepGoal::getGoalType, FocusConstants.GOAL_TYPE_SHORT)
            .ne(FocusIepGoal::getStatus, FocusConstants.GOAL_STATUS_CANCELLED)
            .eq(FocusIepGoal::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .orderByAsc(FocusIepGoal::getPlanId)
            .orderByAsc(FocusIepGoal::getSortOrder)
            .orderByAsc(FocusIepGoal::getId));
        if (goals.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, String> dimNames = new HashMap<>();
        for (FocusDimension d : dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId))) {
            dimNames.putIfAbsent(d.getDimensionCode(), d.getDimensionName());
        }

        Date fromStart = from == null ? null : startOfDay(from);
        Date toEnd = to == null ? null : startOfDay(to.plusDays(1));
        List<FocusTrainingSession> sessions = sessionMapper.selectList(Wrappers.<FocusTrainingSession>lambdaQuery()
            .eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(FocusTrainingSession::getChildId, childId)
            .eq(FocusTrainingSession::getStatus, FocusConstants.SESSION_STATUS_FINISHED)
            .ge(from != null, FocusTrainingSession::getStartTime, fromStart)
            .lt(to != null, FocusTrainingSession::getStartTime, toEnd)
            .orderByAsc(FocusTrainingSession::getStartTime));
        Map<Long, GoalAccumulator> acc = new LinkedHashMap<>();
        for (FocusTrainingSession s : sessions) {
            if (s.getGoalId() == null) {
                continue;
            }
            GoalAccumulator a = acc.computeIfAbsent(s.getGoalId(), k -> new GoalAccumulator());
            a.count++;
            a.durationSec += s.getDurationSec() == null ? 0L : s.getDurationSec();
            if (a.lastSessionTime == null || (s.getStartTime() != null && s.getStartTime().after(a.lastSessionTime))) {
                a.lastSessionTime = s.getStartTime();
            }
        }

        // 最近一次已确认阶段评量达成程度
        Map<Long, ReviewSnapshot> latestAchieve = new HashMap<>();
        List<FocusStageReview> reviews = stageReviewMapper.selectList(Wrappers.<FocusStageReview>lambdaQuery()
            .eq(FocusStageReview::getTenantId, tenantId)
            .eq(FocusStageReview::getChildId, childId)
            .eq(FocusStageReview::getStatus, "2")
            .eq(FocusStageReview::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .orderByDesc(FocusStageReview::getReviewDate)
            .orderByDesc(FocusStageReview::getId));
        if (!reviews.isEmpty()) {
            Map<Long, LocalDate> reviewDates = new HashMap<>();
            Map<Long, Integer> reviewRank = new HashMap<>();
            List<Long> reviewIds = new ArrayList<>();
            for (FocusStageReview r : reviews) {
                reviewRank.put(r.getId(), reviewIds.size());
                reviewIds.add(r.getId());
                reviewDates.put(r.getId(), r.getReviewDate());
            }
            List<FocusStageReviewItem> items = new ArrayList<>(stageReviewItemMapper.selectList(
                Wrappers.<FocusStageReviewItem>lambdaQuery()
                    .eq(FocusStageReviewItem::getTenantId, tenantId)
                    .in(FocusStageReviewItem::getReviewId, reviewIds)
                    .orderByAsc(FocusStageReviewItem::getSortOrder)
                    .orderByAsc(FocusStageReviewItem::getId)));
            items.sort((x, y) -> Integer.compare(
                reviewRank.getOrDefault(x.getReviewId(), Integer.MAX_VALUE),
                reviewRank.getOrDefault(y.getReviewId(), Integer.MAX_VALUE)));
            for (FocusStageReviewItem item : items) {
                if (item.getGoalId() == null || latestAchieve.containsKey(item.getGoalId())) {
                    continue;
                }
                ReviewSnapshot snap = new ReviewSnapshot();
                snap.achieveLevel = item.getAchieveLevel();
                snap.reviewDate = reviewDates.get(item.getReviewId());
                latestAchieve.put(item.getGoalId(), snap);
            }
        }

        List<FocusTrainingGoalProgressVo> result = new ArrayList<>();
        for (FocusIepGoal g : goals) {
            FocusTrainingGoalProgressVo vo = new FocusTrainingGoalProgressVo();
            vo.setGoalId(g.getId());
            vo.setGoalNo(g.getGoalNo());
            vo.setGoalDesc(g.getGoalDesc());
            vo.setDimensionCode(g.getDimensionCode());
            vo.setDimensionName(StrUtil.isBlank(g.getDimensionCode()) ? null
                : StrUtil.blankToDefault(dimNames.get(g.getDimensionCode()), g.getDimensionCode()));
            vo.setGoalStatus(g.getStatus());
            vo.setBaselineValue(g.getBaselineValue());
            vo.setTargetValue(g.getTargetValue());
            vo.setMeasureMethod(g.getMeasureMethod());
            vo.setMeasureFreq(g.getMeasureFreq());
            vo.setStartDate(g.getStartDate());
            vo.setEndDate(g.getEndDate());
            GoalAccumulator a = acc.get(g.getId());
            long duration = a == null ? 0L : a.durationSec;
            vo.setSessionCount(a == null ? 0 : a.count);
            vo.setTotalDurationSec(duration);
            vo.setTotalMinutes(duration / 60);
            vo.setLastSessionTime(a == null ? null : a.lastSessionTime);
            ReviewSnapshot snap = latestAchieve.get(g.getId());
            if (snap != null) {
                vo.setLatestAchieveLevel(snap.achieveLevel);
                vo.setLatestReviewDate(snap.reviewDate);
            }
            result.add(vo);
        }
        return result;
    }

    private LocalDate parseAnchor(String raw) {
        String text = StrUtil.trimToNull(raw);
        if (text == null) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            throw new ServiceException("锚点日期格式不合法（yyyy-MM-dd）", 400);
        }
    }

    private Date startOfDay(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private String tenantId() {
        String tenantId = TenantHelper.getTenantId();
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("租户上下文缺失", 403);
        }
        return tenantId;
    }

    private static final class GoalAccumulator {
        private int count;
        private long durationSec;
        private Date lastSessionTime;
    }

    private static final class ReviewSnapshot {
        private String achieveLevel;
        private LocalDate reviewDate;
    }
}
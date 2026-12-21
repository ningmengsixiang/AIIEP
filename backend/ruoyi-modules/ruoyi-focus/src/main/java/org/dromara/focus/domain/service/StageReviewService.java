package org.dromara.focus.domain.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusStageReview;
import org.dromara.focus.domain.FocusStageReviewItem;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusStageReviewItemMapper;
import org.dromara.focus.mapper.FocusStageReviewMapper;
import org.dromara.focus.service.BizNoGenerator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 阶段评量领域服务（DS07 / T15 / F4.8 / AC-09）。
 *
 * <ul>
 *   <li>{@link #findActive(String, Long, Integer)}：同计划 + 版本唯一非作废评量校验；</li>
 *   <li>{@link #createDraft(FocusIepPlan, Long, LocalDate)}：快照全部短期目标生成待评评量表，
 *       若计划为已生效 / 执行中则推进为待复评（3/4 → 5）；</li>
 *   <li>{@link #computeOverallRate(List)}：达成率参考值 =（达成 + 0.5×部分达成）/ 应评数 × 100，
 *       应评数排除「不再适用」；</li>
 *   <li>{@link #goalStatusOf(String)}：将评量结果映射为目标状态。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StageReviewService {

    private static final DateTimeFormatter SNAP_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> ACTIVE_REVIEW_STATUSES = List.of(
        FocusConstants.REVIEW_STATUS_PENDING,
        FocusConstants.REVIEW_STATUS_REVIEWING,
        FocusConstants.REVIEW_STATUS_CONFIRMED);
    private static final List<String> REVIEWABLE_PLAN_STATUSES = List.of(
        FocusConstants.PLAN_STATUS_EFFECTIVE,
        FocusConstants.PLAN_STATUS_EXECUTING,
        FocusConstants.PLAN_STATUS_STAGE_REVIEW);

    private final FocusStageReviewMapper reviewMapper;
    private final FocusStageReviewItemMapper itemMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusIepPlanMapper planMapper;
    private final BizNoGenerator bizNoGenerator;
    private final JdbcTemplate jdbcTemplate;

    /** 查找同计划 + 版本的非作废评量（无则返回 null） */
    public FocusStageReview findActive(String tenantId, Long planId, Integer planVersion) {
        List<FocusStageReview> rows = reviewMapper.selectList(Wrappers.<FocusStageReview>lambdaQuery()
            .eq(FocusStageReview::getTenantId, tenantId)
            .eq(FocusStageReview::getPlanId, planId)
            .eq(FocusStageReview::getPlanVersion, planVersion == null ? 1 : planVersion)
            .in(FocusStageReview::getStatus, ACTIVE_REVIEW_STATUSES)
            .orderByDesc(FocusStageReview::getId)
            .last("limit 1"));
        return rows == null || rows.isEmpty() ? null : rows.get(0);
    }

    /** 统计同计划 + 版本指定状态评量数量（用于评量超期判断） */
    public long countByStatus(String tenantId, Long planId, Integer planVersion, String status) {
        Long n = reviewMapper.selectCount(Wrappers.<FocusStageReview>lambdaQuery()
            .eq(FocusStageReview::getTenantId, tenantId)
            .eq(FocusStageReview::getPlanId, planId)
            .eq(FocusStageReview::getPlanVersion, planVersion == null ? 1 : planVersion)
            .eq(FocusStageReview::getStatus, status));
        return n == null ? 0L : n;
    }

    /**
     * 为计划当前版本创建待评评量表并快照短期目标。
     *
     * <p>同一 plan_id + plan_version 已存在非作废评量时抛 40905；允许计划状态 3 已生效 / 4 执行中 /
     * 5 待复评（T18 训练执行前已生效计划也可按 AC-09 打开评量），并在 3/4 时同步推进计划为 5 待复评。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public FocusStageReview createDraft(FocusIepPlan plan, Long reviewerId, LocalDate reviewDate) {
        if (plan == null || plan.getId() == null) {
            throw new ServiceException("计划不能为空", 400);
        }
        String tenantId = plan.getTenantId();
        Integer version = plan.getVersionNo() == null ? 1 : plan.getVersionNo();
        if (!REVIEWABLE_PLAN_STATUSES.contains(plan.getStatus())) {
            throw new ServiceException("仅已生效 / 执行中 / 待复评的计划可发起阶段评量", 40904);
        }
        FocusStageReview existing = findActive(tenantId, plan.getId(), version);
        if (existing != null) {
            throw FocusErrorCode.REVIEW_EXISTS_FOR_VERSION.exception();
        }
        List<FocusIepGoal> goals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getPlanId, plan.getId())
            .eq(FocusIepGoal::getGoalType, FocusConstants.GOAL_TYPE_SHORT)
            .orderByAsc(FocusIepGoal::getSortOrder)
            .orderByAsc(FocusIepGoal::getId));
        if (goals == null || goals.isEmpty()) {
            throw new ServiceException("计划暂无短期目标，无法创建阶段评量", 400);
        }
        Date now = new Date();
        LocalDate date = reviewDate == null ? LocalDate.now() : reviewDate;
        FocusStageReview review = new FocusStageReview();
        review.setTenantId(tenantId);
        review.setReviewNo(bizNoGenerator.nextStageReviewNo());
        review.setPlanId(plan.getId());
        review.setPlanVersion(version);
        review.setChildId(plan.getChildId());
        review.setReviewDate(date);
        review.setReviewerId(reviewerId);
        review.setStatus(FocusConstants.REVIEW_STATUS_PENDING);
        review.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        review.setCreateTime(now);
        review.setUpdateTime(now);
        reviewMapper.insert(review);

        int seq = 1;
        for (FocusIepGoal goal : goals) {
            FocusStageReviewItem item = new FocusStageReviewItem();
            item.setTenantId(tenantId);
            item.setReviewId(review.getId());
            item.setGoalId(goal.getId());
            item.setGoalDesc(StrUtil.subPre(StrUtil.nullToEmpty(goal.getGoalDesc()), 500));
            item.setAchieveLevel(null);
            item.setDataSnapshotJson(buildSnapshot(tenantId, plan, goal, now).toString());
            item.setSortOrder(goal.getSortOrder() == null ? seq : goal.getSortOrder());
            item.setCreateTime(now);
            item.setUpdateTime(now);
            itemMapper.insert(item);
            seq++;
        }
        openPlanIfNeeded(plan, now);
        log.info("阶段评量已创建 tenantId={} reviewId={} reviewNo={} planId={} planVersion={} items={}",
            tenantId, review.getId(), review.getReviewNo(), plan.getId(), version, goals.size());
        return review;
    }

    private void openPlanIfNeeded(FocusIepPlan plan, Date now) {
        if (!FocusConstants.PLAN_STATUS_EFFECTIVE.equals(plan.getStatus())
            && !FocusConstants.PLAN_STATUS_EXECUTING.equals(plan.getStatus())) {
            return;
        }
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, plan.getId())
            .eq(FocusIepPlan::getTenantId, plan.getTenantId())
            .eq(FocusIepPlan::getIsCurrent, "1")
            .in(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_EFFECTIVE,
                FocusConstants.PLAN_STATUS_EXECUTING)
            .set(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_STAGE_REVIEW)
            .set(FocusIepPlan::getUpdateTime, now);
        int rows = planMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("计划状态已变化，请刷新后重试", 40904);
        }
        plan.setStatus(FocusConstants.PLAN_STATUS_STAGE_REVIEW);
    }

    private JSONObject buildSnapshot(String tenantId, FocusIepPlan plan, FocusIepGoal goal, Date now) {
        JSONObject snap = JSONUtil.createObj();
        snap.set("goalNo", goal.getGoalNo());
        snap.set("baselineValue", goal.getBaselineValue());
        snap.set("targetValue", goal.getTargetValue());
        snap.set("measureMethod", goal.getMeasureMethod());
        snap.set("measureFreq", goal.getMeasureFreq());
        snap.set("goalStartDate", goal.getStartDate() == null ? null : goal.getStartDate().toString());
        snap.set("goalEndDate", goal.getEndDate() == null ? null : goal.getEndDate().toString());
        snap.set("snapshotAt", SNAP_FMT.format(java.time.LocalDateTime.now()));
        Long count = jdbcTemplate.queryForObject(
            "select count(*) from focus_training_session where tenant_id = ? and goal_id = ? and status = '1'",
            Long.class, tenantId, goal.getId());
        Long durationSec = jdbcTemplate.queryForObject(
            "select coalesce(sum(duration_sec), 0) from focus_training_session "
                + "where tenant_id = ? and goal_id = ? and status = '1'",
            Long.class, tenantId, goal.getId());
        long sessions = count == null ? 0L : count;
        long minutes = (durationSec == null ? 0L : durationSec) / 60;
        snap.set("trainingCount", sessions);
        snap.set("trainingMinutes", minutes);
        snap.set("planId", plan.getId());
        snap.set("planVersion", plan.getVersionNo() == null ? 1 : plan.getVersionNo());
        return snap;
    }

    /**
     * 达成率参考值（%）：（达成数 + 0.5 × 部分达成数）/ 应评数 × 100，保留 2 位小数；
     * 应评数排除「不再适用」；无应评项时返回 0.00。
     */
    public static BigDecimal computeOverallRate(List<FocusStageReviewItem> items) {
        if (items == null || items.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        int achieved = 0;
        int partial = 0;
        int applicable = 0;
        for (FocusStageReviewItem item : items) {
            String level = item.getAchieveLevel();
            if (FocusConstants.ACHIEVE_LEVEL_NOT_APPLICABLE.equals(level)) {
                continue;
            }
            if (StrUtil.isBlank(level)) {
                continue;
            }
            applicable++;
            if (FocusConstants.ACHIEVE_LEVEL_ACHIEVED.equals(level)) {
                achieved++;
            } else if (FocusConstants.ACHIEVE_LEVEL_PARTIAL.equals(level)) {
                partial++;
            }
        }
        if (applicable == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal numerator = BigDecimal.valueOf(achieved)
            .add(BigDecimal.valueOf(partial).multiply(new BigDecimal("0.5")));
        return numerator.multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(applicable), 2, RoundingMode.HALF_UP);
    }

    /** 评量结果 → 目标状态：达成→3 已达成；部分达成→2 进行中；未达成→4 未达成；不再适用→6 已取消 */
    public static String goalStatusOf(String achieveLevel) {
        if (FocusConstants.ACHIEVE_LEVEL_ACHIEVED.equals(achieveLevel)) {
            return FocusConstants.GOAL_STATUS_ACHIEVED;
        }
        if (FocusConstants.ACHIEVE_LEVEL_PARTIAL.equals(achieveLevel)) {
            return FocusConstants.GOAL_STATUS_IN_PROGRESS;
        }
        if (FocusConstants.ACHIEVE_LEVEL_NOT_ACHIEVED.equals(achieveLevel)) {
            return FocusConstants.GOAL_STATUS_NOT_ACHIEVED;
        }
        if (FocusConstants.ACHIEVE_LEVEL_NOT_APPLICABLE.equals(achieveLevel)) {
            return FocusConstants.GOAL_STATUS_CANCELLED;
        }
        return null;
    }

    /** 读取某评量的全部评量项（按 sort_order, id） */
    public List<FocusStageReviewItem> listItems(String tenantId, Long reviewId) {
        List<FocusStageReviewItem> rows = itemMapper.selectList(Wrappers.<FocusStageReviewItem>lambdaQuery()
            .eq(FocusStageReviewItem::getTenantId, tenantId)
            .eq(FocusStageReviewItem::getReviewId, reviewId)
            .orderByAsc(FocusStageReviewItem::getSortOrder)
            .orderByAsc(FocusStageReviewItem::getId));
        return rows == null ? new ArrayList<>() : rows;
    }
}
package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusStageReview;
import org.dromara.focus.domain.event.PlanDueSoonEvent;
import org.dromara.focus.domain.service.StageReviewService;
import org.dromara.focus.domain.vo.FocusExpiryScanVo;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusExpiryService;
import org.dromara.system.service.ISysConfigService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 计划到期扫描服务（F4.10 / R16 / UC-26 / T15）。
 *
 * <p>每日任务（focusExpiryReminderJobExecutor）按租户事务执行：</p>
 * <ol>
 *   <li>计划周期到期（cycle_end ≤ 今天）且状态 3/4/5：置为 5 待复评，并自动生成待评评量表（无有效评量时）；</li>
 *   <li>计划到期前 14 天内（可配 focus.plan.due.remind.days）：发布 {@link PlanDueSoonEvent} 并计数；</li>
 *   <li>短期目标到期前 7 天内（可配 focus.goal.due.remind.days）：计数；</li>
 *   <li>评量超期（next_review_date 已过且无已确认评量）：计数。</li>
 * </ol>
 * <p>幂等：重复执行不会重复创建同版本有效评量、不会重复推进状态。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusExpiryServiceImpl implements IFocusExpiryService {

    private static final int AUDIT_JSON_MAX = 2000;

    private final FocusIepPlanMapper planMapper;
    private final StageReviewService stageReviewService;
    private final AuditRecorder auditRecorder;
    private final ISysConfigService sysConfigService;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher eventPublisher;
    private final PlatformTransactionManager transactionManager;

    @Override
    public FocusExpiryScanVo scanAllTenants() {
        FocusExpiryScanVo total = new FocusExpiryScanVo();
        List<String> tenants = jdbcTemplate.queryForList(
            "select distinct tenant_id from focus_iep_plan where del_flag = '0' "
                + "and is_current = '1' and status in ('3','4','5') order by tenant_id",
            String.class);
        for (String tenantId : tenants) {
            try {
                FocusExpiryScanVo one = scanTenant(tenantId);
                one.setTenants(1);
                total.add(one);
            } catch (Exception e) {
                log.error("计划到期扫描失败 tenantId={}", tenantId, e);
            }
        }
        return total;
    }

    @Override
    public FocusExpiryScanVo scanTenant(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("租户编号不能为空", 400);
        }
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        if (tenantId.equals(TenantHelper.getTenantId())) {
            FocusExpiryScanVo vo = txTemplate.execute(status -> scan(tenantId, LocalDate.now()));
            if (vo == null) {
                vo = new FocusExpiryScanVo();
            }
            vo.setTenants(1);
            return vo;
        }
        return TenantHelper.dynamic(tenantId, () -> {
            FocusExpiryScanVo vo = txTemplate.execute(status -> scan(tenantId, LocalDate.now()));
            if (vo == null) {
                vo = new FocusExpiryScanVo();
            }
            vo.setTenants(1);
            return vo;
        });
    }

    private FocusExpiryScanVo scan(String tenantId, LocalDate today) {
        FocusExpiryScanVo vo = new FocusExpiryScanVo();
        int planDays = configDays(FocusConstants.CONFIG_PLAN_DUE_REMIND_DAYS,
            FocusConstants.DEFAULT_PLAN_DUE_REMIND_DAYS);
        int goalDays = configDays(FocusConstants.CONFIG_GOAL_DUE_REMIND_DAYS,
            FocusConstants.DEFAULT_GOAL_DUE_REMIND_DAYS);
        LocalDate planHorizon = today.plusDays(planDays);
        LocalDate goalHorizon = today.plusDays(goalDays);

        List<PlanRow> plans = jdbcTemplate.query(
            "select id, plan_no, version_no, child_id, status, cycle_end, next_review_date "
                + "from focus_iep_plan where tenant_id = ? and del_flag = '0' "
                + "and is_current = '1' and status in ('3','4','5') order by id",
            (rs, rowNum) -> {
                java.sql.Date cycleEnd = rs.getDate("cycle_end");
                java.sql.Date nextReview = rs.getDate("next_review_date");
                return new PlanRow(rs.getLong("id"), rs.getString("plan_no"), rs.getInt("version_no"),
                    rs.getLong("child_id"), rs.getString("status"),
                    cycleEnd == null ? null : cycleEnd.toLocalDate(),
                    nextReview == null ? null : nextReview.toLocalDate());
            }, tenantId);

        for (PlanRow row : plans) {
            if (row.cycleEnd() != null && !row.cycleEnd().isAfter(today)) {
                handlePlanDue(tenantId, row, today, vo);
            } else if (row.cycleEnd() != null && !row.cycleEnd().isAfter(planHorizon)) {
                eventPublisher.publishEvent(new PlanDueSoonEvent(tenantId, row.id(), row.planNo(),
                    row.childId(), row.cycleEnd()));
                vo.setPlanDueReminders(vo.getPlanDueReminders() + 1);
                log.info("计划到期前提醒 tenantId={} planId={} planNo={} cycleEnd={} 剩余天数={}",
                    tenantId, row.id(), row.planNo(), row.cycleEnd(),
                    java.time.temporal.ChronoUnit.DAYS.between(today, row.cycleEnd()));
            }
            if (row.nextReviewDate() != null && row.nextReviewDate().isBefore(today)) {
                long confirmed = stageReviewService.countByStatus(tenantId, row.id(), row.versionNo(),
                    FocusConstants.REVIEW_STATUS_CONFIRMED);
                if (confirmed == 0) {
                    vo.setReviewOverdueReminders(vo.getReviewOverdueReminders() + 1);
                    log.info("评量超期提醒 tenantId={} planId={} planNo={} nextReviewDate={}",
                        tenantId, row.id(), row.planNo(), row.nextReviewDate());
                }
            }
        }

        Integer goalDue = jdbcTemplate.queryForObject(
            "select count(*) from focus_iep_goal g "
                + "join focus_iep_plan p on p.id = g.plan_id and p.tenant_id = g.tenant_id "
                + "where g.tenant_id = ? and g.del_flag = '0' and g.goal_type = '2' and g.status in ('1','2') "
                + "and g.end_date is not null and g.end_date between ? and ? "
                + "and p.del_flag = '0' and p.is_current = '1' and p.status in ('3','4','5')",
            Integer.class, tenantId, today, goalHorizon);
        vo.setGoalDueReminders(goalDue == null ? 0 : goalDue);
        return vo;
    }

    private void handlePlanDue(String tenantId, PlanRow row, LocalDate today, FocusExpiryScanVo vo) {
        FocusIepPlan plan = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getId, row.id()));
        if (plan == null) {
            return;
        }
        boolean openedNow = false;
        if (FocusConstants.PLAN_STATUS_EFFECTIVE.equals(plan.getStatus())
            || FocusConstants.PLAN_STATUS_EXECUTING.equals(plan.getStatus())) {
            String beforeStatus = plan.getStatus();
            Date now = new Date();
            LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
            uw.eq(FocusIepPlan::getId, plan.getId())
                .eq(FocusIepPlan::getTenantId, tenantId)
                .eq(FocusIepPlan::getIsCurrent, "1")
                .in(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_EFFECTIVE,
                    FocusConstants.PLAN_STATUS_EXECUTING)
                .set(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_STAGE_REVIEW)
                .set(FocusIepPlan::getUpdateTime, now);
            int rows = planMapper.update(null, uw);
            if (rows > 0) {
                vo.setPlanOpened(vo.getPlanOpened() + 1);
                openedNow = true;
                plan.setStatus(FocusConstants.PLAN_STATUS_STAGE_REVIEW);
                plan.setUpdateTime(now);
                log.info("计划周期到期自动进入待复评 tenantId={} planId={} beforeStatus={}",
                    tenantId, plan.getId(), beforeStatus);
            } else {
                FocusIepPlan refreshed = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
                    .eq(FocusIepPlan::getTenantId, tenantId)
                    .eq(FocusIepPlan::getId, row.id()));
                if (refreshed != null) {
                    plan = refreshed;
                }
            }
        }
        FocusStageReview active = stageReviewService.findActive(tenantId, plan.getId(),
            plan.getVersionNo() == null ? 1 : plan.getVersionNo());
        FocusStageReview created = null;
        if (active == null) {
            try {
                created = stageReviewService.createDraft(plan, null, today);
                vo.setReviewsCreated(vo.getReviewsCreated() + 1);
                auditAutoReview(tenantId, created);
                TenantHelper.setDynamic(tenantId);
                log.info("计划到期自动生成阶段评量 tenantId={} planId={} reviewId={} reviewNo={}",
                    tenantId, plan.getId(), created.getId(), created.getReviewNo());
            } catch (ServiceException e) {
                if (e.getCode() == 40905) {
                    log.info("计划到期扫描跳过重复评量 tenantId={} planId={}", tenantId, plan.getId());
                } else {
                    log.warn("计划到期自动生成评量失败 tenantId={} planId={} msg={}",
                        tenantId, plan.getId(), e.getMessage());
                }
            }
        }
        if (openedNow) {
            auditPlanOpenReview(tenantId, plan, created == null ? active : created);
        }
        // AuditRecorder 内部使用 TenantHelper.dynamic 写审计后会清理线程租户，续跑前恢复
        TenantHelper.setDynamic(tenantId);
    }

    private void auditAutoReview(String tenantId, FocusStageReview review) {
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("reviewNo", review.getReviewNo());
        after.put("planId", review.getPlanId());
        after.put("planVersion", review.getPlanVersion());
        after.put("childId", review.getChildId());
        after.put("reviewDate", review.getReviewDate());
        after.put("status", review.getStatus());
        after.put("source", "expiry_job");
        auditRecorder.record(tenantId, "review", "add", "review", String.valueOf(review.getId()),
            StrUtil.subPre(StrUtil.blankToDefault(review.getReviewNo(), ""), 100), null,
            truncate(JSONUtil.toJsonStr(after)), "1", null);
    }

    private void auditPlanOpenReview(String tenantId, FocusIepPlan plan, FocusStageReview review) {
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("subAction", "auto_open_review");
        after.put("status", plan.getStatus());
        if (review != null) {
            after.put("reviewId", review.getId());
            after.put("reviewNo", review.getReviewNo());
        }
        auditRecorder.record(tenantId, "plan", "edit", "plan", String.valueOf(plan.getId()),
            StrUtil.subPre(StrUtil.blankToDefault(plan.getPlanNo(), ""), 100), null,
            truncate(JSONUtil.toJsonStr(after)), "1", null);
    }

    private int configDays(String key, int defaultDays) {
        try {
            String value = sysConfigService.selectConfigByKey(key);
            if (StrUtil.isNotBlank(value)) {
                int n = Integer.parseInt(value.trim());
                if (n >= 0) {
                    return n;
                }
            }
        } catch (Exception e) {
            log.warn("读取参数 {} 失败，使用默认 {}", key, defaultDays, e);
        }
        return defaultDays;
    }

    private static String truncate(String json) {
        return json != null && json.length() > AUDIT_JSON_MAX ? json.substring(0, AUDIT_JSON_MAX) : json;
    }

    private record PlanRow(Long id, String planNo, Integer versionNo, Long childId, String status,
                           LocalDate cycleEnd, LocalDate nextReviewDate) {
    }
}
package org.dromara.focus.domain.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusIepService;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusIepServiceMapper;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * 计划版本服务（DS06，R05 / R06 / AC-07）。
 *
 * <p>修订时深拷贝计划 + 目标 + 服务生成 vN+1 草稿，旧版本记录保留可查；
 * 新版本签字生效后由 {@link #supersedeOld(FocusIepPlan)} 将旧版本标记为 7 已修订。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlanVersionService {

    private final FocusIepPlanMapper planMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusIepServiceMapper serviceMapper;

    /**
     * 草稿可编辑性校验（R05）：仅 status=0 草稿可改。
     */
    public void assertEditable(FocusIepPlan plan) {
        if (plan == null || !FocusConstants.PLAN_STATUS_DRAFT.equals(plan.getStatus())) {
            throw new org.dromara.common.core.exception.ServiceException("计划已提交 / 生效，不可直接编辑；如需修改请发起修订", 40904);
        }
    }

    /**
     * 深拷贝生成修订草稿：version_no+1、parent_plan_id=旧 id、is_current=1、旧记录 is_current=0、新记录 status=0。
     *
     * @return 新生成的草稿计划（已落库，目标 / 服务同步复制）
     */
    public FocusIepPlan copyForRevision(FocusIepPlan oldPlan, String reason, String newPlanNo) {
        String tenantId = oldPlan.getTenantId();
        Date now = new Date();
        int nextVersion = oldPlan.getVersionNo() == null ? 1 : oldPlan.getVersionNo() + 1;

        // 旧版本仅置非当前版本，状态保持原状态（3/4/5），待新版本生效时 supersede 为 7
        LambdaUpdateWrapper<FocusIepPlan> oldUpdate = Wrappers.lambdaUpdate();
        oldUpdate.eq(FocusIepPlan::getId, oldPlan.getId())
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getIsCurrent, "1")
            .set(FocusIepPlan::getIsCurrent, "0")
            .set(FocusIepPlan::getUpdateTime, now);
        int rows = planMapper.update(null, oldUpdate);
        if (rows == 0) {
            throw new org.dromara.common.core.exception.ServiceException("计划版本已变化，请刷新后重试", 40904);
        }

        FocusIepPlan draft = new FocusIepPlan();
        draft.setTenantId(tenantId);
        draft.setPlanNo(newPlanNo);
        draft.setChildId(oldPlan.getChildId());
        draft.setPlanType(oldPlan.getPlanType());
        draft.setVersionNo(nextVersion);
        draft.setParentPlanId(oldPlan.getId());
        draft.setIsCurrent("1");
        draft.setCycleStart(oldPlan.getCycleStart());
        draft.setCycleEnd(oldPlan.getCycleEnd());
        draft.setStatus(FocusConstants.PLAN_STATUS_DRAFT);
        draft.setSourceAssessmentId(oldPlan.getSourceAssessmentId());
        draft.setSummary(oldPlan.getSummary());
        draft.setNextReviewDate(oldPlan.getNextReviewDate());
        draft.setReviseReason(reason);
        draft.setRemark(oldPlan.getRemark());
        draft.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        planMapper.insert(draft);

        List<FocusIepGoal> goals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getPlanId, oldPlan.getId())
            .orderByAsc(FocusIepGoal::getSortOrder)
            .orderByAsc(FocusIepGoal::getId));
        if (goals != null) {
            for (FocusIepGoal source : goals) {
                FocusIepGoal copy = new FocusIepGoal();
                copy.setTenantId(tenantId);
                copy.setPlanId(draft.getId());
                copy.setGoalNo(source.getGoalNo());
                copy.setGoalType(source.getGoalType());
                copy.setDimensionCode(source.getDimensionCode());
                copy.setGoalDesc(source.getGoalDesc());
                copy.setBaselineValue(source.getBaselineValue());
                copy.setTargetValue(source.getTargetValue());
                copy.setMeasureMethod(source.getMeasureMethod());
                copy.setMeasureFreq(source.getMeasureFreq());
                copy.setStartDate(source.getStartDate());
                copy.setEndDate(source.getEndDate());
                copy.setOwnerUserId(source.getOwnerUserId());
                copy.setStatus(source.getStatus() == null ? FocusConstants.GOAL_STATUS_NOT_STARTED : source.getStatus());
                copy.setSortOrder(source.getSortOrder());
                copy.setRemark(source.getRemark());
                copy.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
                goalMapper.insert(copy);
            }
        }

        List<FocusIepService> services = serviceMapper.selectList(Wrappers.<FocusIepService>lambdaQuery()
            .eq(FocusIepService::getTenantId, tenantId)
            .eq(FocusIepService::getPlanId, oldPlan.getId())
            .orderByAsc(FocusIepService::getId));
        if (services != null) {
            for (FocusIepService source : services) {
                FocusIepService copy = new FocusIepService();
                copy.setTenantId(tenantId);
                copy.setPlanId(draft.getId());
                copy.setServiceType(source.getServiceType());
                copy.setServiceName(source.getServiceName());
                copy.setFreqDesc(source.getFreqDesc());
                copy.setDurationMin(source.getDurationMin());
                copy.setProvider(source.getProvider());
                copy.setPlace(source.getPlace());
                copy.setStartDate(source.getStartDate());
                copy.setEndDate(source.getEndDate());
                copy.setRemark(source.getRemark());
                copy.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
                serviceMapper.insert(copy);
            }
        }
        oldPlan.setIsCurrent("0");
        log.info("计划修订复制完成 tenantId={} oldPlanId={} newPlanId={} versionNo={}",
            tenantId, oldPlan.getId(), draft.getId(), nextVersion);
        return draft;
    }

    /**
     * 新版本生效后旧版本标记 7 已修订（状态机表：3/4/5 → 7；覆盖 AC-07 已生效未执行即修订的场景）。
     */
    public int supersedeOld(FocusIepPlan newPlan) {
        if (newPlan == null || newPlan.getParentPlanId() == null) {
            return 0;
        }
        String tenantId = newPlan.getTenantId();
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, newPlan.getParentPlanId())
            .eq(FocusIepPlan::getTenantId, tenantId)
            .in(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_EFFECTIVE,
                FocusConstants.PLAN_STATUS_EXECUTING, FocusConstants.PLAN_STATUS_STAGE_REVIEW)
            .set(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_REVISED)
            .set(FocusIepPlan::getIsCurrent, "0")
            .set(FocusIepPlan::getUpdateTime, new Date());
        return planMapper.update(null, uw);
    }
}
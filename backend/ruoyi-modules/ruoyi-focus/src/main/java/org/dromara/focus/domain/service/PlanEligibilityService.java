package org.dromara.focus.domain.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusAssessment;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.mapper.FocusAssessmentMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 计划准入领域服务（DS04，R03 / R04）。
 *
 * @author aiep-focus
 */
@Component
public class PlanEligibilityService {

    private static final List<String> ACTIVE_STATUSES = List.of(
        FocusConstants.PLAN_STATUS_EFFECTIVE,
        FocusConstants.PLAN_STATUS_EXECUTING,
        FocusConstants.PLAN_STATUS_STAGE_REVIEW);

    private final FocusAssessmentMapper assessmentMapper;
    private final FocusIepPlanMapper planMapper;

    public PlanEligibilityService(FocusAssessmentMapper assessmentMapper, FocusIepPlanMapper planMapper) {
        this.assessmentMapper = assessmentMapper;
        this.planMapper = planMapper;
    }

    /**
     * 可引用评估校验（R03）：评估必须存在、属于该儿童且状态为 3 已完成复核，否则 40902。
     */
    public FocusAssessment assertCanReferenceAssessment(String tenantId, Long assessmentId, Long childId) {
        if (assessmentId == null) {
            throw new ServiceException("引用评估不能为空", 400);
        }
        FocusAssessment assessment = assessmentMapper.selectOne(Wrappers.<FocusAssessment>lambdaQuery()
            .eq(FocusAssessment::getTenantId, tenantId)
            .eq(FocusAssessment::getId, assessmentId));
        if (assessment == null) {
            throw new ServiceException("引用的评估不存在", 404);
        }
        if (childId != null && !childId.equals(assessment.getChildId())) {
            throw new ServiceException("引用的评估不属于该儿童", 400);
        }
        if (!FocusConstants.ASSESS_STATUS_DONE.equals(assessment.getStatus())) {
            throw FocusErrorCode.ASSESS_NOT_REVIEWED.exception();
        }
        return assessment;
    }

    /**
     * 同童同计划类型唯一性（R04）：不得存在 status ∈ {3已生效, 4执行中, 5待复评} 的记录，否则 40903。
     */
    public void assertNoActiveSameType(String tenantId, Long childId, String planType, Long excludeId) {
        var lqw = Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getChildId, childId)
            .eq(FocusIepPlan::getPlanType, planType)
            .in(FocusIepPlan::getStatus, ACTIVE_STATUSES);
        if (excludeId != null) {
            lqw.ne(FocusIepPlan::getId, excludeId);
        }
        Long count = planMapper.selectCount(lqw);
        if (count != null && count > 0) {
            throw FocusErrorCode.PLAN_RUNNING_EXISTS.exception();
        }
    }

    /**
     * 提交时复核来源评估仍为已完成（R03）。
     */
    public void assertSourceAssessmentUnchanged(FocusIepPlan plan) {
        if (plan == null || plan.getSourceAssessmentId() == null) {
            throw FocusErrorCode.ASSESS_NOT_REVIEWED.exception();
        }
        assertCanReferenceAssessment(plan.getTenantId(), plan.getSourceAssessmentId(), plan.getChildId());
    }

    /**
     * 按计划类型映射业务编号前缀。
     */
    public String prefixOf(String planType) {
        if (FocusConstants.PLAN_TYPE_IEP.equals(planType)) {
            return FocusConstants.PREFIX_PLAN_IEP;
        }
        if (FocusConstants.PLAN_TYPE_IRP.equals(planType)) {
            return FocusConstants.PREFIX_PLAN_IRP;
        }
        if (FocusConstants.PLAN_TYPE_SJ.equals(planType)) {
            return FocusConstants.PREFIX_PLAN_SJ;
        }
        throw new ServiceException("计划类型不合法: " + StrUtil.nullToEmpty(planType), 400);
    }
}
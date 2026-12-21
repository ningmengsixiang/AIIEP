package org.dromara.focus.listener;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.event.StageReviewConfirmedEvent;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * 阶段评量领域事件监听（T15 / E10）。
 *
 * <p>复核通过后：确保计划处于「待复评」状态（3/4 → 5 幂等），并预留阶段报告生成入口（S3 后续 / T16 报告消费）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StageReviewEventListener {

    private final FocusIepPlanMapper planMapper;

    @EventListener
    public void onStageReviewConfirmed(StageReviewConfirmedEvent event) {
        if (event == null || event.planId() == null) {
            return;
        }
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, event.planId())
            .eq(FocusIepPlan::getTenantId, event.tenantId())
            .eq(FocusIepPlan::getIsCurrent, "1")
            .in(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_EFFECTIVE,
                FocusConstants.PLAN_STATUS_EXECUTING)
            .set(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_STAGE_REVIEW)
            .set(FocusIepPlan::getUpdateTime, new Date());
        int updated = planMapper.update(null, uw);
        log.info("阶段评量已确认 tenantId={} reviewId={} planId={} overallRate={} planStatusEnsured={}；"
                + "阶段报告生成可消费此事件（后续切片接入）",
            event.tenantId(), event.reviewId(), event.planId(), event.overallRate(), updated);
    }
}
package org.dromara.focus.listener;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.event.PlanEffectiveEvent;
import org.dromara.focus.domain.event.PlanRevisedEvent;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.service.PlanVersionService;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.service.IFocusTrainingPlanService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 个别化计划领域事件监听（T14 / 示例 2）。
 *
 * <ul>
 *   <li>{@link PlanEffectiveEvent}：若 parent_plan_id 非空，旧版本 3/4/5 → 7 已修订，
 *       并将旧版本关联短期目标且未完成的生效训练计划项标记 {@code change_flag=1}（需目标变更确认，T17）。</li>
 *   <li>{@link PlanRevisedEvent}：记录修订事件日志，后续阶段评量 / 训练项联动在 T15 / S4 接入。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlanEventListener {

    private final FocusIepPlanMapper planMapper;
    private final PlanVersionService planVersionService;
    private final IFocusTrainingPlanService trainingPlanService;

    @EventListener
    public void onPlanEffective(PlanEffectiveEvent event) {
        if (event == null || event.planId() == null) {
            return;
        }
        FocusIepPlan newPlan = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, event.tenantId())
            .eq(FocusIepPlan::getId, event.planId()));
        if (newPlan == null) {
            log.warn("计划生效事件未找到计划 tenantId={} planId={}", event.tenantId(), event.planId());
            return;
        }
        int superseded = planVersionService.supersedeOld(newPlan);
        if (newPlan.getParentPlanId() != null) {
            FocusIepPlan oldPlan = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
                .eq(FocusIepPlan::getTenantId, event.tenantId())
                .eq(FocusIepPlan::getId, newPlan.getParentPlanId()));
            Integer oldVersion = oldPlan == null ? null : oldPlan.getVersionNo();
            if (oldVersion == null && newPlan.getVersionNo() != null && newPlan.getVersionNo() > 1) {
                oldVersion = newPlan.getVersionNo() - 1;
            }
            final Integer versionForMark = oldVersion;
            int marked = TenantHelper.dynamic(event.tenantId(),
                () -> trainingPlanService.markChangedByPlan(newPlan.getParentPlanId(), versionForMark));
            log.info("计划修订版生效 tenantId={} newPlanId={} versionNo={} oldPlanId={} supersededRows={} markedChangedItems={}",
                event.tenantId(), event.planId(), event.versionNo(), newPlan.getParentPlanId(), superseded, marked);
        }
    }

    @EventListener
    public void onPlanRevised(PlanRevisedEvent event) {
        if (event == null) {
            return;
        }
        log.info("计划修订草稿生成 tenantId={} oldPlanId={} newPlanId={} versionNo={} reason={}",
            event.tenantId(), event.oldPlanId(), event.newPlanId(), event.versionNo(), event.reason());
    }
}
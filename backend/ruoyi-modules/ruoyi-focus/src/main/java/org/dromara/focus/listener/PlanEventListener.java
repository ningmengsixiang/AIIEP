package org.dromara.focus.listener;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.event.PlanEffectiveEvent;
import org.dromara.focus.domain.event.PlanRevisedEvent;
import org.dromara.focus.domain.service.PlanVersionService;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 个别化计划领域事件监听（T14 / 示例 2）。
 *
 * <ul>
 *   <li>{@link PlanEffectiveEvent}：若 parent_plan_id 非空，旧版本 3/4/5 → 7 已修订；
 *       S4 的 {@code TrainingPlanItemRepository.markChangedByPlan(oldPlanId, oldVersion)} 先留 TODO（见验收记录）。</li>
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
        // TODO(S4/T17): TrainingPlanItemRepository.markChangedByPlan(oldPlanId, oldVersion) 标记关联未执行训练项「需确认」
        if (newPlan.getParentPlanId() != null) {
            log.info("计划修订版生效 tenantId={} newPlanId={} versionNo={} oldPlanId={} supersededRows={}；"
                    + "TrainingPlanItemRepository.markChangedByPlan 待 S4 实现",
                event.tenantId(), event.planId(), event.versionNo(), newPlan.getParentPlanId(), superseded);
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
package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusLevel;
import org.dromara.focus.domain.FocusTrainingPlan;
import org.dromara.focus.domain.bo.FocusTrainingPlanBo;
import org.dromara.focus.domain.bo.FocusTrainingPlanResolveBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.service.GoalQuantifyValidator;
import org.dromara.focus.domain.vo.FocusTrainingPlanVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusLevelMapper;
import org.dromara.focus.mapper.FocusTrainingPlanMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusTrainingPlanService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 训练计划项服务实现（F5.1 / R08 / R09 / AC-08 / T17）。
 *
 * <p>核心约束：</p>
 * <ul>
 *   <li>仅当前生效（3）/ 执行中（4）计划可新增；目标必须是同计划版本的短期目标，或由管理员标记
 *       {@code goalId=0} 并填写活动说明的非目标类活动；</li>
 *   <li>创建须通过儿童数据范围与 {@link ConsentGuard}（评估与训练数据，scope bit 1）；</li>
 *   <li>仅 {@code status=1} 且 {@code change_flag=0} 的生效项可修改 / 停用；</li>
 *   <li>计划修订版生效时 {@link #markChangedByPlan} 将旧版本关联目标的未完成项标记需确认；
 *       教师通过 keep / replace / void 明确处置。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusTrainingPlanServiceImpl implements IFocusTrainingPlanService {

    private static final Set<String> STATUSES = Set.of(FocusConstants.TRAINING_PLAN_STATUS_ACTIVE,
        FocusConstants.TRAINING_PLAN_STATUS_DISABLED, FocusConstants.TRAINING_PLAN_STATUS_VOID);
    private static final Set<String> EXEC_STATUSES = Set.of(FocusConstants.EXEC_STATUS_NOT_STARTED,
        FocusConstants.EXEC_STATUS_IN_PROGRESS, FocusConstants.EXEC_STATUS_COMPLETED);
    private static final Set<String> CHANGE_FLAGS = Set.of(FocusConstants.CHANGE_FLAG_NO,
        FocusConstants.CHANGE_FLAG_YES);
    private static final Set<String> ACTIVE_PLAN_STATUSES = Set.of(FocusConstants.PLAN_STATUS_EFFECTIVE,
        FocusConstants.PLAN_STATUS_EXECUTING);
    private static final Set<String> NEW_PLAN_STATUSES = Set.of(FocusConstants.PLAN_STATUS_EFFECTIVE,
        FocusConstants.PLAN_STATUS_EXECUTING, FocusConstants.PLAN_STATUS_STAGE_REVIEW);
    private static final int AUDIT_JSON_MAX = 2000;

    private final FocusTrainingPlanMapper trainingPlanMapper;
    private final FocusIepPlanMapper planMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusLevelMapper levelMapper;
    private final FocusChildMapper childMapper;
    private final ChildScopeService scopeService;
    private final ConsentGuard consentGuard;
    private final GoalQuantifyValidator goalQuantifyValidator;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;
    private final JdbcTemplate jdbcTemplate;

    // ==================== 列表 ====================

    @Override
    public TableDataInfo<FocusTrainingPlanVo> queryPageList(Long childId, Long planId, String status,
                                                            String execStatus, String changeFlag, String keyword,
                                                            Long implementerId, PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 20) : pageQuery;
        String tenantId = tenantId();
        String st = StrUtil.trimToNull(status);
        String es = StrUtil.trimToNull(execStatus);
        String cf = StrUtil.trimToNull(changeFlag);
        if (st != null && !STATUSES.contains(st)) {
            throw new ServiceException("训练计划项状态不合法（1生效 / 2停用 / 3已作废）", 400);
        }
        if (es != null && !EXEC_STATUSES.contains(es)) {
            throw new ServiceException("执行状态不合法（0未开始 / 1进行中 / 2已完成）", 400);
        }
        if (cf != null && !CHANGE_FLAGS.contains(cf)) {
            throw new ServiceException("目标变更标记不合法（0否 / 1是）", 400);
        }
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
        }
        if (childId != null && visible != null && !visible.contains(childId)) {
            return emptyPage(pq);
        }
        String kw = StrUtil.trimToNull(keyword);
        LambdaQueryWrapper<FocusTrainingPlan> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusTrainingPlan::getTenantId, tenantId)
            .eq(FocusTrainingPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(childId != null, FocusTrainingPlan::getChildId, childId)
            .eq(planId != null, FocusTrainingPlan::getPlanId, planId)
            .eq(st != null, FocusTrainingPlan::getStatus, st)
            .eq(es != null, FocusTrainingPlan::getExecStatus, es)
            .eq(cf != null, FocusTrainingPlan::getChangeFlag, cf)
            .eq(implementerId != null, FocusTrainingPlan::getImplementerId, implementerId)
            .and(kw != null, w -> w.like(FocusTrainingPlan::getPlanItemNo, kw)
                .or().like(FocusTrainingPlan::getActivityDesc, kw)
                .or().like(FocusTrainingPlan::getPlace, kw));
        if (childId == null && visible != null) {
            lqw.in(FocusTrainingPlan::getChildId, visible);
        }
        lqw.orderByDesc(FocusTrainingPlan::getCreateTime).orderByDesc(FocusTrainingPlan::getId);
        Page<FocusTrainingPlan> page = trainingPlanMapper.selectPage(pq.build(), lqw);
        Page<FocusTrainingPlanVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(convertList(tenantId, page.getRecords()));
        return TableDataInfo.build(voPage);
    }

    // ==================== 新增 / 修改 / 停用 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addTrainingPlan(FocusTrainingPlanBo bo) {
        String tenantId = tenantId();
        if (bo == null) {
            throw new ServiceException("训练计划项信息不能为空", 400);
        }
        FocusIepPlan plan = requireActivePlan(tenantId, bo.getPlanId());
        FocusChild child = requireChild(plan.getChildId(), tenantId);
        scopeService.assertAccess(child);
        consentGuard.check(child.getId(), FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);

        NormalizedPlanItem n = normalizePlanItem(tenantId, bo, plan, null, true);
        Date now = new Date();
        FocusTrainingPlan entity = new FocusTrainingPlan();
        entity.setTenantId(tenantId);
        entity.setPlanItemNo(bizNoGenerator.nextTrainingItemNo());
        entity.setPlanId(plan.getId());
        entity.setPlanVersion(plan.getVersionNo() == null ? 1 : plan.getVersionNo());
        entity.setGoalId(n.goalId);
        entity.setActivityDesc(n.activityDesc);
        entity.setChildId(plan.getChildId());
        entity.setLevelId(n.levelId);
        entity.setWeeklyTimes(n.weeklyTimes);
        entity.setMinutes(n.minutes);
        entity.setImplementerId(n.implementerId);
        entity.setPlace(n.place);
        entity.setStartDate(n.startDate);
        entity.setEndDate(n.endDate);
        entity.setStatus(FocusConstants.TRAINING_PLAN_STATUS_ACTIVE);
        entity.setExecStatus(FocusConstants.EXEC_STATUS_NOT_STARTED);
        entity.setChangeFlag(FocusConstants.CHANGE_FLAG_NO);
        entity.setRemark(n.remark);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        trainingPlanMapper.insert(entity);

        auditRecorder.record(tenantId, "training", "add", "training_plan", String.valueOf(entity.getId()),
            StrUtil.subPre(entity.getPlanItemNo(), 100), null, snapshotJson(entity), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editTrainingPlan(FocusTrainingPlanBo bo) {
        String tenantId = tenantId();
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("训练计划项ID不能为空", 400);
        }
        FocusTrainingPlan existing = requirePlanItem(tenantId, bo.getId());
        FocusChild child = requireChild(existing.getChildId(), tenantId);
        scopeService.assertAccess(child);
        assertEditable(existing);
        FocusIepPlan plan = requireActivePlan(tenantId, existing.getPlanId());
        if (bo.getPlanId() != null && !Objects.equals(bo.getPlanId(), existing.getPlanId())) {
            throw new ServiceException("所属计划不可修改", 400);
        }
        NormalizedPlanItem n = normalizePlanItem(tenantId, bo, plan, existing, false);
        String beforeJson = snapshotJson(existing);
        Date now = new Date();

        int rows = trainingPlanMapper.update(new FocusTrainingPlan(), Wrappers.<FocusTrainingPlan>lambdaUpdate()
            .eq(FocusTrainingPlan::getId, existing.getId())
            .eq(FocusTrainingPlan::getTenantId, tenantId)
            .eq(FocusTrainingPlan::getStatus, FocusConstants.TRAINING_PLAN_STATUS_ACTIVE)
            .eq(FocusTrainingPlan::getChangeFlag, FocusConstants.CHANGE_FLAG_NO)
            .eq(FocusTrainingPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusTrainingPlan::getGoalId, n.goalId)
            .set(FocusTrainingPlan::getActivityDesc, n.activityDesc)
            .set(FocusTrainingPlan::getLevelId, n.levelId)
            .set(FocusTrainingPlan::getWeeklyTimes, n.weeklyTimes)
            .set(FocusTrainingPlan::getMinutes, n.minutes)
            .set(FocusTrainingPlan::getImplementerId, n.implementerId)
            .set(FocusTrainingPlan::getPlace, n.place)
            .set(FocusTrainingPlan::getStartDate, n.startDate)
            .set(FocusTrainingPlan::getEndDate, n.endDate)
            .set(FocusTrainingPlan::getRemark, n.remark)
            .set(FocusTrainingPlan::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("计划项状态已变化，请刷新后重试", 40904);
        }
        existing.setGoalId(n.goalId);
        existing.setActivityDesc(n.activityDesc);
        existing.setLevelId(n.levelId);
        existing.setWeeklyTimes(n.weeklyTimes);
        existing.setMinutes(n.minutes);
        existing.setImplementerId(n.implementerId);
        existing.setPlace(n.place);
        existing.setStartDate(n.startDate);
        existing.setEndDate(n.endDate);
        existing.setRemark(n.remark);
        existing.setUpdateTime(now);
        auditRecorder.record(tenantId, "training", "edit", "training_plan", String.valueOf(existing.getId()),
            StrUtil.subPre(existing.getPlanItemNo(), 100), truncateJson(beforeJson), snapshotJson(existing),
            "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableTrainingPlan(Long id) {
        String tenantId = tenantId();
        if (id == null) {
            throw new ServiceException("训练计划项ID不能为空", 400);
        }
        FocusTrainingPlan existing = requirePlanItem(tenantId, id);
        FocusChild child = requireChild(existing.getChildId(), tenantId);
        scopeService.assertAccess(child);
        if (!FocusConstants.TRAINING_PLAN_STATUS_ACTIVE.equals(existing.getStatus())) {
            throw new ServiceException("仅生效的训练计划项可停用", 40904);
        }
        if (FocusConstants.CHANGE_FLAG_YES.equals(existing.getChangeFlag())) {
            throw new ServiceException("目标变更待确认，请先处理目标变更确认", 40904);
        }
        String beforeJson = snapshotJson(existing);
        Date now = new Date();
        int rows = trainingPlanMapper.update(new FocusTrainingPlan(), Wrappers.<FocusTrainingPlan>lambdaUpdate()
            .eq(FocusTrainingPlan::getId, id)
            .eq(FocusTrainingPlan::getTenantId, tenantId)
            .eq(FocusTrainingPlan::getStatus, FocusConstants.TRAINING_PLAN_STATUS_ACTIVE)
            .eq(FocusTrainingPlan::getChangeFlag, FocusConstants.CHANGE_FLAG_NO)
            .eq(FocusTrainingPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusTrainingPlan::getStatus, FocusConstants.TRAINING_PLAN_STATUS_DISABLED)
            .set(FocusTrainingPlan::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("计划项状态已变化，请刷新后重试", 40904);
        }
        existing.setStatus(FocusConstants.TRAINING_PLAN_STATUS_DISABLED);
        existing.setUpdateTime(now);
        auditRecorder.record(tenantId, "training", "disable", "training_plan", String.valueOf(id),
            StrUtil.subPre(existing.getPlanItemNo(), 100), truncateJson(beforeJson), snapshotJson(existing),
            "1", null);
    }

    // ==================== 目标变更确认 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolveChange(Long id, FocusTrainingPlanResolveBo bo) {
        String tenantId = tenantId();
        if (id == null) {
            throw new ServiceException("训练计划项ID不能为空", 400);
        }
        FocusTrainingPlan existing = requirePlanItem(tenantId, id);
        FocusChild child = requireChild(existing.getChildId(), tenantId);
        scopeService.assertAccess(child);
        if (!FocusConstants.TRAINING_PLAN_STATUS_ACTIVE.equals(existing.getStatus())
            || !FocusConstants.CHANGE_FLAG_YES.equals(existing.getChangeFlag())) {
            throw new ServiceException("当前计划项无需确认目标变更", 40904);
        }
        String action = normalizeAction(bo == null ? null : bo.getAction());
        FocusIepPlan newPlan = newPlanOf(tenantId, existing.getPlanId());
        if (newPlan == null) {
            throw new ServiceException("未找到新版本计划，无法处理目标变更", 40904);
        }
        String beforeJson = snapshotJson(existing);
        Date now = new Date();

        if ("void".equals(action)) {
            int rows = trainingPlanMapper.update(new FocusTrainingPlan(), Wrappers.<FocusTrainingPlan>lambdaUpdate()
                .eq(FocusTrainingPlan::getId, id)
                .eq(FocusTrainingPlan::getTenantId, tenantId)
                .eq(FocusTrainingPlan::getStatus, FocusConstants.TRAINING_PLAN_STATUS_ACTIVE)
                .eq(FocusTrainingPlan::getChangeFlag, FocusConstants.CHANGE_FLAG_YES)
                .set(FocusTrainingPlan::getStatus, FocusConstants.TRAINING_PLAN_STATUS_VOID)
                .set(FocusTrainingPlan::getChangeFlag, FocusConstants.CHANGE_FLAG_NO)
                .set(FocusTrainingPlan::getUpdateTime, now));
            if (rows == 0) {
                throw new ServiceException("计划项状态已变化，请刷新后重试", 40904);
            }
            existing.setStatus(FocusConstants.TRAINING_PLAN_STATUS_VOID);
            existing.setChangeFlag(FocusConstants.CHANGE_FLAG_NO);
            existing.setUpdateTime(now);
            auditRecorder.record(tenantId, "training", "resolve", "training_plan", String.valueOf(id),
                StrUtil.subPre(existing.getPlanItemNo(), 100), truncateJson(beforeJson), snapshotJson(existing),
                "1", null);
            return;
        }

        FocusIepGoal targetGoal;
        if ("replace".equals(action)) {
            if (bo.getNewGoalId() == null) {
                throw new ServiceException("替换目标时请指定新目标", 400);
            }
            targetGoal = requireTargetGoal(tenantId, newPlan, bo.getNewGoalId());
        } else {
            if (bo.getNewGoalId() != null) {
                targetGoal = requireTargetGoal(tenantId, newPlan, bo.getNewGoalId());
            } else {
                targetGoal = autoMatchGoal(tenantId, existing, newPlan);
                if (targetGoal == null) {
                    throw new ServiceException("新版本计划中未找到对应短期目标，请指定新目标", 400);
                }
            }
        }

        Long levelId = bo.getLevelId() == null ? existing.getLevelId() : bo.getLevelId();
        FocusLevel level = requireLevel(tenantId, levelId);
        boolean levelChanged = !Objects.equals(level.getId(), existing.getLevelId());
        if (levelChanged && !FocusConstants.LEVEL_STATUS_ON.equals(level.getStatus())) {
            throw new ServiceException("关卡已下架，不可切换到该关卡", 400);
        }
        Integer weeklyTimes = bo.getWeeklyTimes() == null ? existing.getWeeklyTimes() : bo.getWeeklyTimes();
        Integer minutes = bo.getMinutes() == null ? existing.getMinutes() : bo.getMinutes();
        validateWeeklyTimes(weeklyTimes);
        validateMinutes(minutes);
        Long implementerId = bo.getImplementerId() == null ? existing.getImplementerId() : bo.getImplementerId();
        validateImplementer(tenantId, implementerId);
        String place = bo.getPlace() == null ? existing.getPlace() : trimSize(bo.getPlace(), "场所", 50);
        String remark = bo.getRemark() == null ? existing.getRemark() : trimSize(bo.getRemark(), "备注", 200);
        LocalDate startDate = bo.getStartDate() == null ? existing.getStartDate() : bo.getStartDate();
        LocalDate endDate = bo.getEndDate() == null ? existing.getEndDate() : bo.getEndDate();
        validateDateRange(planDateStart(newPlan, startDate), endDate, newPlan);
        goalQuantifyValidator.assertTextClean(place, remark);

        int rows = trainingPlanMapper.update(new FocusTrainingPlan(), Wrappers.<FocusTrainingPlan>lambdaUpdate()
            .eq(FocusTrainingPlan::getId, id)
            .eq(FocusTrainingPlan::getTenantId, tenantId)
            .eq(FocusTrainingPlan::getStatus, FocusConstants.TRAINING_PLAN_STATUS_ACTIVE)
            .eq(FocusTrainingPlan::getChangeFlag, FocusConstants.CHANGE_FLAG_YES)
            .set(FocusTrainingPlan::getPlanId, newPlan.getId())
            .set(FocusTrainingPlan::getPlanVersion, newPlan.getVersionNo() == null ? 1 : newPlan.getVersionNo())
            .set(FocusTrainingPlan::getGoalId, targetGoal.getId())
            .set(FocusTrainingPlan::getActivityDesc, null)
            .set(FocusTrainingPlan::getLevelId, levelId)
            .set(FocusTrainingPlan::getWeeklyTimes, weeklyTimes)
            .set(FocusTrainingPlan::getMinutes, minutes)
            .set(FocusTrainingPlan::getImplementerId, implementerId)
            .set(FocusTrainingPlan::getPlace, place)
            .set(FocusTrainingPlan::getStartDate, startDate)
            .set(FocusTrainingPlan::getEndDate, endDate)
            .set(FocusTrainingPlan::getRemark, remark)
            .set(FocusTrainingPlan::getChangeFlag, FocusConstants.CHANGE_FLAG_NO)
            .set(FocusTrainingPlan::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("计划项状态已变化，请刷新后重试", 40904);
        }
        existing.setPlanId(newPlan.getId());
        existing.setPlanVersion(newPlan.getVersionNo() == null ? 1 : newPlan.getVersionNo());
        existing.setGoalId(targetGoal.getId());
        existing.setActivityDesc(null);
        existing.setLevelId(levelId);
        existing.setWeeklyTimes(weeklyTimes);
        existing.setMinutes(minutes);
        existing.setImplementerId(implementerId);
        existing.setPlace(place);
        existing.setStartDate(startDate);
        existing.setEndDate(endDate);
        existing.setRemark(remark);
        existing.setChangeFlag(FocusConstants.CHANGE_FLAG_NO);
        existing.setUpdateTime(now);
        auditRecorder.record(tenantId, "training", "resolve", "training_plan", String.valueOf(id),
            StrUtil.subPre(existing.getPlanItemNo(), 100), truncateJson(beforeJson), snapshotJson(existing),
            "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markChangedByPlan(Long oldPlanId, Integer oldVersion) {
        if (oldPlanId == null) {
            return 0;
        }
        String tenantId = tenantId();
        Date now = new Date();
        int rows = trainingPlanMapper.update(new FocusTrainingPlan(), Wrappers.<FocusTrainingPlan>lambdaUpdate()
            .eq(FocusTrainingPlan::getTenantId, tenantId)
            .eq(FocusTrainingPlan::getPlanId, oldPlanId)
            .eq(oldVersion != null, FocusTrainingPlan::getPlanVersion, oldVersion)
            .eq(FocusTrainingPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(FocusTrainingPlan::getStatus, FocusConstants.TRAINING_PLAN_STATUS_ACTIVE)
            .gt(FocusTrainingPlan::getGoalId, 0L)
            .in(FocusTrainingPlan::getExecStatus, FocusConstants.EXEC_STATUS_NOT_STARTED,
                FocusConstants.EXEC_STATUS_IN_PROGRESS)
            .set(FocusTrainingPlan::getChangeFlag, FocusConstants.CHANGE_FLAG_YES)
            .set(FocusTrainingPlan::getUpdateTime, now));
        log.info("计划修订版生效标记训练计划项目标变更 tenantId={} oldPlanId={} oldVersion={} marked={}",
            tenantId, oldPlanId, oldVersion, rows);
        return rows;
    }

    // ==================== 校验与规范化 ====================

    private NormalizedPlanItem normalizePlanItem(String tenantId, FocusTrainingPlanBo bo, FocusIepPlan plan,
                                                 FocusTrainingPlan existing, boolean creating) {
        NormalizedPlanItem n = new NormalizedPlanItem();
        Long goalId = bo.getGoalId() == null ? (existing == null ? null : existing.getGoalId()) : bo.getGoalId();
        if (goalId == null) {
            throw new ServiceException("关联目标不能为空（非目标活动请传 0）", 400);
        }
        String activityDesc = bo.getActivityDesc() == null
            ? (existing == null ? null : existing.getActivityDesc()) : trimSize(bo.getActivityDesc(), "活动说明", 200);
        if (goalId == 0L) {
            if (!scopeService.isAdmin()) {
                throw new ServiceException("仅管理员可创建或调整非目标类活动", 403);
            }
            if (StrUtil.isBlank(activityDesc)) {
                throw new ServiceException("非目标类活动须填写活动说明", 400);
            }
            n.goalId = 0L;
            n.activityDesc = activityDesc;
        } else {
            requireTargetGoal(tenantId, plan, goalId);
            n.goalId = goalId;
            n.activityDesc = null;
        }

        Long levelId = bo.getLevelId() == null ? (existing == null ? null : existing.getLevelId()) : bo.getLevelId();
        if (levelId == null) {
            throw new ServiceException("关卡不能为空", 400);
        }
        FocusLevel level = requireLevel(tenantId, levelId);
        boolean levelChanged = existing == null || !Objects.equals(level.getId(), existing.getLevelId());
        if (levelChanged && !FocusConstants.LEVEL_STATUS_ON.equals(level.getStatus())) {
            throw new ServiceException("关卡已下架，不可选择", 400);
        }
        n.levelId = level.getId();

        Integer weeklyTimes = bo.getWeeklyTimes() == null
            ? (existing == null ? null : existing.getWeeklyTimes()) : bo.getWeeklyTimes();
        validateWeeklyTimes(weeklyTimes);
        n.weeklyTimes = weeklyTimes;
        Integer minutes = bo.getMinutes() == null
            ? (existing == null ? null : existing.getMinutes()) : bo.getMinutes();
        validateMinutes(minutes);
        n.minutes = minutes;

        Long implementerId = bo.getImplementerId() == null
            ? (existing == null ? null : existing.getImplementerId()) : bo.getImplementerId();
        validateImplementer(tenantId, implementerId);
        n.implementerId = implementerId;
        n.place = bo.getPlace() == null
            ? (existing == null ? null : existing.getPlace()) : trimSize(bo.getPlace(), "场所", 50);
        n.remark = bo.getRemark() == null
            ? (existing == null ? null : existing.getRemark()) : trimSize(bo.getRemark(), "备注", 200);
        LocalDate startDate = bo.getStartDate() == null
            ? (existing == null ? null : existing.getStartDate()) : bo.getStartDate();
        LocalDate endDate = bo.getEndDate() == null
            ? (existing == null ? null : existing.getEndDate()) : bo.getEndDate();
        if (startDate == null) {
            throw new ServiceException("开始日期不能为空", 400);
        }
        if (endDate == null) {
            throw new ServiceException("结束日期不能为空", 400);
        }
        if (endDate.isBefore(startDate)) {
            throw new ServiceException("结束日期不能早于开始日期", 400);
        }
        validateDateRange(startDate, endDate, plan);
        n.startDate = startDate;
        n.endDate = endDate;
        goalQuantifyValidator.assertTextClean(n.activityDesc, n.place, n.remark);
        if (creating && n.goalId == 0L && StrUtil.isBlank(n.activityDesc)) {
            throw new ServiceException("非目标类活动须填写活动说明", 400);
        }
        return n;
    }

    private void validateWeeklyTimes(Integer weeklyTimes) {
        if (weeklyTimes == null) {
            throw new ServiceException("每周次数不能为空", 400);
        }
        if (weeklyTimes < 1 || weeklyTimes > 14) {
            throw new ServiceException("每周次数须在 1–14 之间", 400);
        }
    }

    private void validateMinutes(Integer minutes) {
        if (minutes == null) {
            throw new ServiceException("单次时长不能为空", 400);
        }
        if (minutes < 1 || minutes > 30) {
            throw new ServiceException("单次时长须在 1–30 分钟之间", 400);
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate, FocusIepPlan plan) {
        if (plan.getCycleStart() != null && startDate.isBefore(plan.getCycleStart())) {
            throw new ServiceException("训练开始日期不能早于计划周期开始日期", 400);
        }
        if (plan.getCycleEnd() != null && endDate.isAfter(plan.getCycleEnd())) {
            throw new ServiceException("训练结束日期不能晚于计划周期结束日期", 400);
        }
    }

    private void validateImplementer(String tenantId, Long implementerId) {
        if (implementerId == null) {
            return;
        }
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from sys_user where tenant_id = ? and user_id = ? and del_flag = '0'",
            Integer.class, tenantId, implementerId);
        if (count == null || count == 0) {
            throw new ServiceException("实施人不存在", 400);
        }
    }

    private FocusIepPlan requireActivePlan(String tenantId, Long planId) {
        if (planId == null) {
            throw new ServiceException("所属计划不能为空", 400);
        }
        FocusIepPlan plan = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getId, planId));
        if (plan == null) {
            throw new ServiceException("所属计划不存在", 404);
        }
        if (!"1".equals(plan.getIsCurrent()) || !ACTIVE_PLAN_STATUSES.contains(plan.getStatus())) {
            throw new ServiceException("仅当前生效或执行中的计划可维护训练计划项", 40904);
        }
        return plan;
    }

    private FocusChild requireChild(Long childId, String tenantId) {
        if (childId == null) {
            throw new ServiceException("儿童档案不存在", 404);
        }
        FocusChild child = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId));
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        return child;
    }

    private FocusTrainingPlan requirePlanItem(String tenantId, Long id) {
        FocusTrainingPlan item = trainingPlanMapper.selectOne(Wrappers.<FocusTrainingPlan>lambdaQuery()
            .eq(FocusTrainingPlan::getTenantId, tenantId)
            .eq(FocusTrainingPlan::getId, id)
            .eq(FocusTrainingPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (item == null) {
            throw new ServiceException("训练计划项不存在", 404);
        }
        return item;
    }

    private void assertEditable(FocusTrainingPlan item) {
        if (!FocusConstants.TRAINING_PLAN_STATUS_ACTIVE.equals(item.getStatus())) {
            throw new ServiceException("仅生效的训练计划项可修改", 40904);
        }
        if (FocusConstants.CHANGE_FLAG_YES.equals(item.getChangeFlag())) {
            throw new ServiceException("目标变更待确认，请先处理目标变更确认", 40904);
        }
    }

    private FocusLevel requireLevel(String tenantId, Long levelId) {
        if (levelId == null) {
            throw new ServiceException("关卡不能为空", 400);
        }
        FocusLevel level = levelMapper.selectOne(Wrappers.<FocusLevel>lambdaQuery()
            .eq(FocusLevel::getTenantId, tenantId)
            .eq(FocusLevel::getId, levelId)
            .eq(FocusLevel::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (level == null) {
            throw new ServiceException("关卡不存在", 404);
        }
        return level;
    }

    private FocusIepGoal requireTargetGoal(String tenantId, FocusIepPlan plan, Long goalId) {
        if (goalId == null) {
            throw new ServiceException("关联目标不能为空", 400);
        }
        FocusIepGoal goal = goalMapper.selectOne(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getId, goalId)
            .eq(FocusIepGoal::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (goal == null) {
            throw new ServiceException("目标不存在", 404);
        }
        if (!Objects.equals(goal.getPlanId(), plan.getId())) {
            throw new ServiceException("目标不属于当前计划版本", 400);
        }
        if (!FocusConstants.GOAL_TYPE_SHORT.equals(goal.getGoalType())) {
            throw new ServiceException("训练计划项仅可关联短期目标", 400);
        }
        if (FocusConstants.GOAL_STATUS_CANCELLED.equals(goal.getStatus())) {
            throw new ServiceException("目标已取消，不可关联", 400);
        }
        return goal;
    }

    private FocusIepPlan newPlanOf(String tenantId, Long oldPlanId) {
        List<FocusIepPlan> plans = planMapper.selectList(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getParentPlanId, oldPlanId)
            .eq(FocusIepPlan::getIsCurrent, "1")
            .in(FocusIepPlan::getStatus, NEW_PLAN_STATUSES)
            .orderByDesc(FocusIepPlan::getVersionNo)
            .orderByDesc(FocusIepPlan::getId));
        return CollUtil.isEmpty(plans) ? null : plans.get(0);
    }

    private FocusIepGoal autoMatchGoal(String tenantId, FocusTrainingPlan item, FocusIepPlan newPlan) {
        FocusIepGoal loadedOldGoal = null;
        if (item.getGoalId() != null && item.getGoalId() > 0) {
            loadedOldGoal = goalMapper.selectOne(Wrappers.<FocusIepGoal>lambdaQuery()
                .eq(FocusIepGoal::getTenantId, tenantId)
                .eq(FocusIepGoal::getId, item.getGoalId())
                .eq(FocusIepGoal::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        }
        final FocusIepGoal oldGoal = loadedOldGoal;
        List<FocusIepGoal> goals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getPlanId, newPlan.getId())
            .eq(FocusIepGoal::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(FocusIepGoal::getGoalType, FocusConstants.GOAL_TYPE_SHORT)
            .ne(FocusIepGoal::getStatus, FocusConstants.GOAL_STATUS_CANCELLED)
            .orderByAsc(FocusIepGoal::getSortOrder)
            .orderByAsc(FocusIepGoal::getId));
        if (CollUtil.isEmpty(goals)) {
            return null;
        }
        if (oldGoal != null && StrUtil.isNotBlank(oldGoal.getGoalNo())) {
            List<FocusIepGoal> sameNo = goals.stream()
                .filter(g -> Objects.equals(g.getGoalNo(), oldGoal.getGoalNo()))
                .collect(Collectors.toList());
            if (sameNo.size() == 1) {
                return sameNo.get(0);
            }
            if (!sameNo.isEmpty()) {
                FocusIepGoal exact = pickByDescAndDimension(sameNo, oldGoal);
                if (exact != null) {
                    return exact;
                }
            }
        }
        if (oldGoal != null && StrUtil.isNotBlank(oldGoal.getGoalDesc())) {
            List<FocusIepGoal> sameDesc = goals.stream()
                .filter(g -> Objects.equals(g.getGoalDesc(), oldGoal.getGoalDesc()))
                .collect(Collectors.toList());
            if (sameDesc.size() == 1) {
                return sameDesc.get(0);
            }
            if (!sameDesc.isEmpty()) {
                return pickByDescAndDimension(sameDesc, oldGoal);
            }
        }
        return null;
    }

    private FocusIepGoal pickByDescAndDimension(List<FocusIepGoal> candidates, FocusIepGoal oldGoal) {
        FocusIepGoal match = candidates.stream()
            .filter(g -> Objects.equals(g.getGoalDesc(), oldGoal.getGoalDesc()))
            .filter(g -> Objects.equals(g.getDimensionCode(), oldGoal.getDimensionCode()))
            .findFirst().orElse(null);
        if (match != null) {
            return match;
        }
        return candidates.size() == 1 ? candidates.get(0) : null;
    }

    private String normalizeAction(String raw) {
        String action = StrUtil.trimToNull(raw);
        if (action == null) {
            throw new ServiceException("处置动作不能为空（keep / replace / void）", 400);
        }
        String normalized = action.toLowerCase();
        if ("1".equals(normalized)) {
            normalized = "keep";
        } else if ("2".equals(normalized)) {
            normalized = "replace";
        } else if ("3".equals(normalized)) {
            normalized = "void";
        }
        if (!Set.of("keep", "replace", "void").contains(normalized)) {
            throw new ServiceException("处置动作只能为 keep 保留 / replace 替换 / void 作废", 400);
        }
        return normalized;
    }

    private LocalDate planDateStart(FocusIepPlan plan, LocalDate startDate) {
        if (startDate == null) {
            return plan.getCycleStart();
        }
        return startDate;
    }

    // ==================== 视图组装 ====================

    private List<FocusTrainingPlanVo> convertList(String tenantId, List<FocusTrainingPlan> items) {
        if (CollUtil.isEmpty(items)) {
            return new ArrayList<>();
        }
        Set<Long> planIds = items.stream().map(FocusTrainingPlan::getPlanId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> childIds = items.stream().map(FocusTrainingPlan::getChildId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> levelIds = items.stream().map(FocusTrainingPlan::getLevelId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> goalIds = items.stream().map(FocusTrainingPlan::getGoalId)
            .filter(id -> id != null && id > 0).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> userIds = items.stream().map(FocusTrainingPlan::getImplementerId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<Long, FocusIepPlan> planMap = planIds.isEmpty() ? Map.of() : planMapper.selectList(
                Wrappers.<FocusIepPlan>lambdaQuery()
                    .eq(FocusIepPlan::getTenantId, tenantId)
                    .in(FocusIepPlan::getId, planIds))
            .stream().collect(Collectors.toMap(FocusIepPlan::getId, p -> p, (a, b) -> a));
        Map<Long, FocusChild> childMap = childIds.isEmpty() ? Map.of() : childMapper.selectList(
                Wrappers.<FocusChild>lambdaQuery()
                    .eq(FocusChild::getTenantId, tenantId)
                    .in(FocusChild::getId, childIds))
            .stream().collect(Collectors.toMap(FocusChild::getId, c -> c, (a, b) -> a));
        Map<Long, FocusLevel> levelMap = levelIds.isEmpty() ? Map.of() : levelMapper.selectList(
                Wrappers.<FocusLevel>lambdaQuery()
                    .eq(FocusLevel::getTenantId, tenantId)
                    .in(FocusLevel::getId, levelIds))
            .stream().collect(Collectors.toMap(FocusLevel::getId, l -> l, (a, b) -> a));
        Map<Long, FocusIepGoal> goalMap = goalIds.isEmpty() ? Map.of() : goalMapper.selectList(
                Wrappers.<FocusIepGoal>lambdaQuery()
                    .eq(FocusIepGoal::getTenantId, tenantId)
                    .in(FocusIepGoal::getId, goalIds))
            .stream().collect(Collectors.toMap(FocusIepGoal::getId, g -> g, (a, b) -> a));
        Map<Long, String> userNames = userNames(tenantId, userIds);

        List<FocusTrainingPlanVo> result = new ArrayList<>();
        for (FocusTrainingPlan item : items) {
            FocusTrainingPlanVo vo = BeanUtil.copyProperties(item, FocusTrainingPlanVo.class);
            FocusIepPlan plan = planMap.get(item.getPlanId());
            if (plan != null) {
                vo.setPlanNo(plan.getPlanNo());
                vo.setPlanType(plan.getPlanType());
                if (vo.getPlanVersion() == null) {
                    vo.setPlanVersion(plan.getVersionNo());
                }
            }
            FocusChild child = childMap.get(item.getChildId());
            if (child != null) {
                vo.setChildNo(child.getChildNo());
                vo.setChildName(child.getName());
            }
            FocusLevel level = levelMap.get(item.getLevelId());
            if (level != null) {
                vo.setLevelCode(level.getLevelCode());
                vo.setLevelName(level.getLevelName());
            }
            if (item.getGoalId() != null && item.getGoalId() > 0) {
                FocusIepGoal goal = goalMap.get(item.getGoalId());
                if (goal != null) {
                    vo.setGoalDesc(goal.getGoalDesc());
                    vo.setGoalType(goal.getGoalType());
                }
            }
            vo.setImplementerName(userNames.get(item.getImplementerId()));
            result.add(vo);
        }
        return result;
    }

    private Map<Long, String> userNames(String tenantId, Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (CollUtil.isEmpty(ids)) {
            return map;
        }
        String in = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.addAll(ids);
        jdbcTemplate.query("select user_id, user_name, nick_name from sys_user "
                + "where tenant_id = ? and user_id in (" + in + ")",
            rs -> {
                String nick = rs.getString("nick_name");
                String userName = rs.getString("user_name");
                map.put(rs.getLong("user_id"), StrUtil.blankToDefault(nick, userName));
            }, args.toArray());
        return map;
    }

    private String trimSize(String value, String label, int maxLen) {
        String text = StrUtil.trimToNull(value);
        if (text != null && text.length() > maxLen) {
            throw new ServiceException(label + "不能超过 " + maxLen + " 字", 400);
        }
        return text;
    }

    private String snapshotJson(Object value) {
        return truncateJson(JSONUtil.toJsonStr(value));
    }

    private String truncateJson(String json) {
        return StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return t;
    }

    private static <T> TableDataInfo<T> emptyPage(PageQuery pq) {
        Page<T> page = new Page<>(pq.getPageNum(), pq.getPageSize(), 0);
        return TableDataInfo.build(page);
    }

    private static final class NormalizedPlanItem {
        private Long goalId;
        private String activityDesc;
        private Long levelId;
        private Integer weeklyTimes;
        private Integer minutes;
        private Long implementerId;
        private String place;
        private LocalDate startDate;
        private LocalDate endDate;
        private String remark;
    }
}
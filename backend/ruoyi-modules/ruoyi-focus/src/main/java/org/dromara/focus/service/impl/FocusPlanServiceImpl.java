package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusAssessment;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusIepService;
import org.dromara.focus.domain.bo.FocusPlanBo;
import org.dromara.focus.domain.bo.FocusPlanCloseBo;
import org.dromara.focus.domain.bo.FocusPlanCreateBo;
import org.dromara.focus.domain.bo.FocusPlanGoalBo;
import org.dromara.focus.domain.bo.FocusPlanReviewBo;
import org.dromara.focus.domain.bo.FocusPlanReviseBo;
import org.dromara.focus.domain.bo.FocusPlanServiceBo;
import org.dromara.focus.domain.bo.FocusPlanSignBo;
import org.dromara.focus.domain.bo.FocusPlanUpdateBo;
import org.dromara.focus.domain.event.PlanEffectiveEvent;
import org.dromara.focus.domain.event.PlanRevisedEvent;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.GoalQuantifyValidator;
import org.dromara.focus.domain.service.PlanEligibilityService;
import org.dromara.focus.domain.service.PlanVersionService;
import org.dromara.focus.domain.vo.FocusPlanBoardVo;
import org.dromara.focus.domain.vo.FocusPlanCompareFieldVo;
import org.dromara.focus.domain.vo.FocusPlanCompareItemVo;
import org.dromara.focus.domain.vo.FocusPlanCompareVo;
import org.dromara.focus.domain.vo.FocusPlanDetailVo;
import org.dromara.focus.domain.vo.FocusPlanGoalVo;
import org.dromara.focus.domain.vo.FocusPlanMeetingVo;
import org.dromara.focus.domain.vo.FocusPlanReviewVo;
import org.dromara.focus.domain.vo.FocusPlanServiceVo;
import org.dromara.focus.domain.vo.FocusPlanSignVo;
import org.dromara.focus.domain.vo.FocusPlanVersionVo;
import org.dromara.focus.domain.vo.FocusPlanVo;
import org.dromara.focus.mapper.FocusAssessmentMapper;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusIepServiceMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusPlanService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 个别化计划聚合服务实现（IepPlan，T14；F4.1–F4.11 / R03–R07 / AC-06–AC-08）。
 *
 * <p>状态机：草稿 0 →提交→ 待审议 1 →审核通过→ 待签字 2 →监护人签字 + 机构签发→ 已生效 3
 * →首场训练→ 执行中 4 →打开评量→ 待复评 5 →结案→ 6；修订生成 vN+1 草稿，新版生效后旧版 3/4/5→7。
 * 所有查询 / 写操作按儿童数据范围过滤，关键操作写入审计（module=plan）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusPlanServiceImpl implements IFocusPlanService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final String OBJ_TYPE = "plan";
    private static final Pattern GOAL_NO_PATTERN = Pattern.compile("^G-(\\d+)$");
    private static final List<String> ACTIVE_PLAN_STATUSES = List.of(
        FocusConstants.PLAN_STATUS_EFFECTIVE,
        FocusConstants.PLAN_STATUS_EXECUTING,
        FocusConstants.PLAN_STATUS_STAGE_REVIEW);
    private static final List<String> GOAL_STATUS_CODES = List.of("1", "2", "3", "4", "5", "6");
    private static final Map<String, String> GOAL_TYPE_LABELS = Map.of("1", "长期", "2", "短期");
    private static final Map<String, String> MEASURE_LABELS = Map.of(
        "1", "观察量表", "2", "次数记录", "3", "测试", "4", "其他");
    private static final Map<String, String> SERVICE_TYPE_LABELS = Map.of(
        "1", "教育训练", "2", "康复训练", "3", "康复医疗", "4", "辅助器具",
        "5", "心理支持", "6", "家庭支持", "7", "其他");

    private final FocusIepPlanMapper baseMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusIepServiceMapper serviceMapper;
    private final FocusChildMapper childMapper;
    private final FocusAssessmentMapper assessmentMapper;
    private final PlanEligibilityService eligibilityService;
    private final GoalQuantifyValidator goalValidator;
    private final PlanVersionService planVersionService;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final JdbcTemplate jdbcTemplate;

    // ==================== 列表 / 详情 ====================

    @Override
    public TableDataInfo<FocusPlanVo> queryPageList(FocusPlanBo bo, PageQuery pageQuery) {
        FocusPlanBo q = bo == null ? new FocusPlanBo() : bo;
        PageQuery pq = pageQuery == null ? new PageQuery(1, 20) : pageQuery;
        String tenantId = tenantId();
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
        }
        Set<Long> nameMatched = null;
        String childName = StrUtil.trimToNull(q.getChildName());
        if (childName != null) {
            nameMatched = new HashSet<>(jdbcTemplate.queryForList(
                "select id from focus_child where tenant_id = ? and del_flag = '0' and name like ?",
                Long.class, tenantId, "%" + childName + "%"));
            if (nameMatched.isEmpty()) {
                return emptyPage(pq);
            }
        }
        LambdaQueryWrapper<FocusIepPlan> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusIepPlan::getTenantId, tenantId)
            .like(StrUtil.isNotBlank(q.getPlanNo()), FocusIepPlan::getPlanNo, StrUtil.trimToNull(q.getPlanNo()))
            .eq(q.getChildId() != null, FocusIepPlan::getChildId, q.getChildId())
            .eq(StrUtil.isNotBlank(q.getPlanType()), FocusIepPlan::getPlanType, StrUtil.trimToNull(q.getPlanType()))
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusIepPlan::getStatus, StrUtil.trimToNull(q.getStatus()))
            .eq(StrUtil.isNotBlank(q.getIsCurrent()), FocusIepPlan::getIsCurrent, StrUtil.trimToNull(q.getIsCurrent()));
        if (q.getDueSoon() != null) {
            int days = Math.max(0, Math.min(q.getDueSoon(), 365));
            LocalDate today = LocalDate.now();
            lqw.in(FocusIepPlan::getStatus, ACTIVE_PLAN_STATUSES)
                .ge(FocusIepPlan::getCycleEnd, today)
                .le(FocusIepPlan::getCycleEnd, today.plusDays(days));
        }
        if (q.getChildId() != null) {
            if (visible != null && !visible.contains(q.getChildId())) {
                return emptyPage(pq);
            }
            if (nameMatched != null && !nameMatched.contains(q.getChildId())) {
                return emptyPage(pq);
            }
        } else {
            if (visible != null) {
                if (nameMatched != null) {
                    visible.retainAll(nameMatched);
                    if (visible.isEmpty()) {
                        return emptyPage(pq);
                    }
                }
                lqw.in(FocusIepPlan::getChildId, visible);
            } else if (nameMatched != null) {
                lqw.in(FocusIepPlan::getChildId, nameMatched);
            }
        }
        lqw.orderByDesc(FocusIepPlan::getCreateTime).orderByDesc(FocusIepPlan::getId);
        var page = baseMapper.selectPage(pq.build(), lqw);
        List<FocusPlanVo> vos = convertList(tenantId, page.getRecords());
        var voPage = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<FocusPlanVo>(
            page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusPlanDetailVo queryDetail(Long id) {
        FocusIepPlan plan = requirePlanWithAccess(id);
        String tenantId = tenantId();
        FocusPlanDetailVo vo = new FocusPlanDetailVo();
        List<FocusPlanVo> summaries = convertList(tenantId, List.of(plan));
        if (!summaries.isEmpty()) {
            BeanUtil.copyProperties(summaries.get(0), vo);
        }
        ChildInfo child = childMap(tenantId, List.of(plan.getChildId())).get(plan.getChildId());
        if (child != null) {
            vo.setChildGender(child.gender());
            vo.setChildBirthDate(child.birthDate());
        }
        fillSourceAssessment(vo, plan, tenantId);
        vo.setGoals(toGoalVos(tenantId, loadGoals(plan), LocalDate.now()));
        vo.setServices(loadServices(plan).stream()
            .map(s -> BeanUtil.copyProperties(s, FocusPlanServiceVo.class))
            .collect(Collectors.toList()));
        vo.setVersions(buildVersions(plan, tenantId));
        vo.setMeetings(loadMeetings(tenantId, plan.getId()));
        vo.setReviews(loadReviews(tenantId, plan.getId()));
        vo.setSignRecord(parseSignRecord(plan.getSignRecordJson()));
        return vo;
    }

    // ==================== 草稿 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDraft(FocusPlanCreateBo bo) {
        String tenantId = tenantId();
        FocusChild child = requireChildForWrite(tenantId, bo.getChildId());
        scopeService.assertAccess(child);
        validateCycle(bo.getCycleStart(), bo.getCycleEnd());
        goalValidator.assertTextClean(bo.getSummary(), bo.getRemark());
        eligibilityService.assertCanReferenceAssessment(tenantId, bo.getSourceAssessmentId(), child.getId());
        eligibilityService.assertNoActiveSameType(tenantId, child.getId(), bo.getPlanType(), null);
        Date now = new Date();
        FocusIepPlan plan = new FocusIepPlan();
        plan.setTenantId(tenantId);
        plan.setPlanNo(bizNoGenerator.nextPlanNo(eligibilityService.prefixOf(bo.getPlanType())));
        plan.setChildId(child.getId());
        plan.setPlanType(bo.getPlanType());
        plan.setVersionNo(1);
        plan.setParentPlanId(null);
        plan.setIsCurrent("1");
        plan.setCycleStart(bo.getCycleStart());
        plan.setCycleEnd(bo.getCycleEnd());
        plan.setStatus(FocusConstants.PLAN_STATUS_DRAFT);
        plan.setSourceAssessmentId(bo.getSourceAssessmentId());
        plan.setSummary(StrUtil.trimToNull(bo.getSummary()));
        plan.setNextReviewDate(bo.getNextReviewDate());
        plan.setRemark(StrUtil.trimToNull(bo.getRemark()));
        plan.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        plan.setCreateTime(now);
        plan.setUpdateTime(now);
        baseMapper.insert(plan);
        auditPlan(plan, "add", null, planSnapshot(plan), child.getName());
        return plan.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDraft(FocusPlanUpdateBo bo) {
        String tenantId = tenantId();
        FocusIepPlan plan = requirePlanWithAccess(bo.getId());
        planVersionService.assertEditable(plan);
        validateCycle(bo.getCycleStart(), bo.getCycleEnd());
        goalValidator.assertTextClean(bo.getSummary(), bo.getRemark());
        eligibilityService.assertCanReferenceAssessment(tenantId, bo.getSourceAssessmentId(), plan.getChildId());
        Map<String, Object> before = planSnapshot(plan);
        Date now = new Date();
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, plan.getId())
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_DRAFT)
            .set(FocusIepPlan::getCycleStart, bo.getCycleStart())
            .set(FocusIepPlan::getCycleEnd, bo.getCycleEnd())
            .set(FocusIepPlan::getSourceAssessmentId, bo.getSourceAssessmentId())
            .set(FocusIepPlan::getSummary, StrUtil.trimToNull(bo.getSummary()))
            .set(FocusIepPlan::getNextReviewDate, bo.getNextReviewDate())
            .set(FocusIepPlan::getRemark, StrUtil.trimToNull(bo.getRemark()))
            .set(FocusIepPlan::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("计划状态已变化，请刷新后重试", 40904);
        }
        plan.setCycleStart(bo.getCycleStart());
        plan.setCycleEnd(bo.getCycleEnd());
        plan.setSourceAssessmentId(bo.getSourceAssessmentId());
        plan.setSummary(StrUtil.trimToNull(bo.getSummary()));
        plan.setNextReviewDate(bo.getNextReviewDate());
        plan.setRemark(StrUtil.trimToNull(bo.getRemark()));
        plan.setUpdateTime(now);
        auditPlan(plan, "edit", before, planSnapshot(plan), null);
    }

    // ==================== 目标 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addGoal(FocusPlanGoalBo bo) {
        String tenantId = tenantId();
        if (bo == null || bo.getPlanId() == null) {
            throw new ServiceException("计划ID不能为空", 400);
        }
        FocusIepPlan plan = requirePlanWithAccess(bo.getPlanId());
        planVersionService.assertEditable(plan);
        FocusIepGoal goal = new FocusIepGoal();
        goal.setTenantId(tenantId);
        goal.setPlanId(plan.getId());
        goal.setGoalNo(nextGoalNo(plan.getId()));
        applyGoalFields(goal, bo);
        goal.setStatus(FocusConstants.GOAL_STATUS_NOT_STARTED);
        goal.setSortOrder(bo.getSortOrder() != null ? bo.getSortOrder() : nextGoalSortOrder(plan.getId()));
        goal.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        goalValidator.validateDraft(goal);
        Date now = new Date();
        goal.setCreateTime(now);
        goal.setUpdateTime(now);
        goalMapper.insert(goal);
        auditSubEdit(plan, "goal_add", null, goalSnapshot(goal));
        return goal.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGoal(FocusPlanGoalBo bo) {
        String tenantId = tenantId();
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("目标ID不能为空", 400);
        }
        FocusIepGoal goal = requireGoal(tenantId, bo.getId());
        if (bo.getPlanId() != null && !Objects.equals(bo.getPlanId(), goal.getPlanId())) {
            throw new ServiceException("目标不属于该计划", 400);
        }
        FocusIepPlan plan = requirePlanWithAccess(goal.getPlanId());
        planVersionService.assertEditable(plan);
        Map<String, Object> before = goalSnapshot(goal);
        applyGoalFields(goal, bo);
        if (bo.getSortOrder() != null) {
            goal.setSortOrder(bo.getSortOrder());
        }
        goalValidator.validateDraft(goal);
        Date now = new Date();
        LambdaUpdateWrapper<FocusIepGoal> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepGoal::getId, goal.getId())
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getPlanId, plan.getId())
            .set(FocusIepGoal::getGoalType, goal.getGoalType())
            .set(FocusIepGoal::getDimensionCode, goal.getDimensionCode())
            .set(FocusIepGoal::getGoalDesc, goal.getGoalDesc())
            .set(FocusIepGoal::getBaselineValue, goal.getBaselineValue())
            .set(FocusIepGoal::getTargetValue, goal.getTargetValue())
            .set(FocusIepGoal::getMeasureMethod, goal.getMeasureMethod())
            .set(FocusIepGoal::getMeasureFreq, goal.getMeasureFreq())
            .set(FocusIepGoal::getStartDate, goal.getStartDate())
            .set(FocusIepGoal::getEndDate, goal.getEndDate())
            .set(FocusIepGoal::getOwnerUserId, goal.getOwnerUserId())
            .set(FocusIepGoal::getSortOrder, goal.getSortOrder())
            .set(FocusIepGoal::getRemark, goal.getRemark())
            .set(FocusIepGoal::getUpdateTime, now);
        int rows = goalMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("目标不存在或已删除", 404);
        }
        goal.setUpdateTime(now);
        auditSubEdit(plan, "goal_edit", before, goalSnapshot(goal));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteGoal(Long goalId) {
        String tenantId = tenantId();
        FocusIepGoal goal = requireGoal(tenantId, goalId);
        FocusIepPlan plan = requirePlanWithAccess(goal.getPlanId());
        planVersionService.assertEditable(plan);
        Map<String, Object> before = goalSnapshot(goal);
        int rows = goalMapper.delete(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getId, goal.getId())
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getPlanId, plan.getId()));
        if (rows == 0) {
            throw new ServiceException("目标不存在或已删除", 404);
        }
        auditSubEdit(plan, "goal_remove", before, null);
    }

    // ==================== 支持服务 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addService(FocusPlanServiceBo bo) {
        String tenantId = tenantId();
        if (bo == null || bo.getPlanId() == null) {
            throw new ServiceException("计划ID不能为空", 400);
        }
        FocusIepPlan plan = requirePlanWithAccess(bo.getPlanId());
        planVersionService.assertEditable(plan);
        FocusIepService service = new FocusIepService();
        service.setTenantId(tenantId);
        service.setPlanId(plan.getId());
        applyServiceFields(service, bo);
        service.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        validateService(service);
        Date now = new Date();
        service.setCreateTime(now);
        service.setUpdateTime(now);
        serviceMapper.insert(service);
        auditSubEdit(plan, "service_add", null, serviceSnapshot(service));
        return service.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateService(FocusPlanServiceBo bo) {
        String tenantId = tenantId();
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("服务ID不能为空", 400);
        }
        FocusIepService service = requireService(tenantId, bo.getId());
        if (bo.getPlanId() != null && !Objects.equals(bo.getPlanId(), service.getPlanId())) {
            throw new ServiceException("服务不属于该计划", 400);
        }
        FocusIepPlan plan = requirePlanWithAccess(service.getPlanId());
        planVersionService.assertEditable(plan);
        Map<String, Object> before = serviceSnapshot(service);
        applyServiceFields(service, bo);
        validateService(service);
        Date now = new Date();
        LambdaUpdateWrapper<FocusIepService> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepService::getId, service.getId())
            .eq(FocusIepService::getTenantId, tenantId)
            .eq(FocusIepService::getPlanId, plan.getId())
            .set(FocusIepService::getServiceType, service.getServiceType())
            .set(FocusIepService::getServiceName, service.getServiceName())
            .set(FocusIepService::getFreqDesc, service.getFreqDesc())
            .set(FocusIepService::getDurationMin, service.getDurationMin())
            .set(FocusIepService::getProvider, service.getProvider())
            .set(FocusIepService::getPlace, service.getPlace())
            .set(FocusIepService::getStartDate, service.getStartDate())
            .set(FocusIepService::getEndDate, service.getEndDate())
            .set(FocusIepService::getRemark, service.getRemark())
            .set(FocusIepService::getUpdateTime, now);
        int rows = serviceMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("服务不存在或已删除", 404);
        }
        service.setUpdateTime(now);
        auditSubEdit(plan, "service_edit", before, serviceSnapshot(service));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteService(Long serviceId) {
        String tenantId = tenantId();
        FocusIepService service = requireService(tenantId, serviceId);
        FocusIepPlan plan = requirePlanWithAccess(service.getPlanId());
        planVersionService.assertEditable(plan);
        Map<String, Object> before = serviceSnapshot(service);
        int rows = serviceMapper.delete(Wrappers.<FocusIepService>lambdaQuery()
            .eq(FocusIepService::getId, service.getId())
            .eq(FocusIepService::getTenantId, tenantId)
            .eq(FocusIepService::getPlanId, plan.getId()));
        if (rows == 0) {
            throw new ServiceException("服务不存在或已删除", 404);
        }
        auditSubEdit(plan, "service_remove", before, null);
    }

    // ==================== 提交 / 审核 / 签字 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long id) {
        String tenantId = tenantId();
        FocusIepPlan plan = requirePlanWithAccess(id);
        if (!FocusConstants.PLAN_STATUS_DRAFT.equals(plan.getStatus())) {
            throw new ServiceException("仅「草稿」计划可提交审议", 40904);
        }
        List<FocusIepGoal> goals = loadGoals(plan);
        boolean hasLong = goals.stream().anyMatch(g -> FocusConstants.GOAL_TYPE_LONG.equals(g.getGoalType()));
        boolean hasShort = goals.stream().anyMatch(g -> FocusConstants.GOAL_TYPE_SHORT.equals(g.getGoalType()));
        if (!hasLong || !hasShort) {
            throw new ServiceException("提交审议前须至少包含 1 个长期目标和 1 个短期目标", 400);
        }
        goalValidator.assertTextClean(plan.getSummary());
        for (FocusIepGoal goal : goals) {
            goalValidator.validateForSubmit(goal);
        }
        List<FocusIepService> services = loadServices(plan);
        for (FocusIepService service : services) {
            goalValidator.assertTextClean(service.getServiceName(), service.getFreqDesc(),
                service.getProvider(), service.getPlace(), service.getRemark());
        }
        eligibilityService.assertSourceAssessmentUnchanged(plan);
        Map<String, Object> before = planSnapshot(plan);
        Date now = new Date();
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, plan.getId())
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_DRAFT)
            .set(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_REVIEW)
            .set(FocusIepPlan::getRejectReason, null)
            .set(FocusIepPlan::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("计划状态已变化，请刷新后重试", 40904);
        }
        plan.setStatus(FocusConstants.PLAN_STATUS_REVIEW);
        plan.setRejectReason(null);
        plan.setUpdateTime(now);
        auditPlan(plan, "submit", before, planSnapshot(plan), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, FocusPlanReviewBo bo) {
        String tenantId = tenantId();
        FocusIepPlan plan = requirePlanWithAccess(id);
        if (!FocusConstants.PLAN_STATUS_REVIEW.equals(plan.getStatus())) {
            throw new ServiceException("仅「待审议」计划可审核", 40904);
        }
        if (bo == null || bo.getPass() == null) {
            throw new ServiceException("审核结果不能为空", 400);
        }
        boolean pass = Boolean.TRUE.equals(bo.getPass());
        String comment = StrUtil.trimToNull(bo.getComment());
        if (!pass && comment == null) {
            throw new ServiceException("退回草稿须填写审核原因", 400);
        }
        if (comment != null) {
            goalValidator.assertTextClean(comment);
        }
        String newStatus = pass ? FocusConstants.PLAN_STATUS_SIGN : FocusConstants.PLAN_STATUS_DRAFT;
        Map<String, Object> before = planSnapshot(plan);
        Date now = new Date();
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, plan.getId())
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_REVIEW)
            .set(FocusIepPlan::getStatus, newStatus)
            .set(FocusIepPlan::getRejectReason, pass ? null : comment)
            .set(FocusIepPlan::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("计划状态已变化，请刷新后重试", 40904);
        }
        plan.setStatus(newStatus);
        plan.setRejectReason(pass ? null : comment);
        plan.setUpdateTime(now);
        Map<String, Object> after = planSnapshot(plan);
        after.put("pass", pass);
        after.put("comment", comment);
        auditPlan(plan, "review", before, after, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusPlanSignVo sign(Long id, FocusPlanSignBo bo) {
        String tenantId = tenantId();
        FocusIepPlan plan = requirePlanWithAccess(id);
        if (!FocusConstants.PLAN_STATUS_SIGN.equals(plan.getStatus())) {
            throw new ServiceException("仅「待签字」计划可签字生效", 40904);
        }
        assertSignComplete(bo);
        String guardianName = StrUtil.trimToNull(bo.getGuardianSign().getName());
        String guardianRelation = StrUtil.trimToNull(bo.getGuardianSign().getRelation());
        String guardianTime = StrUtil.trimToNull(bo.getGuardianSign().getTime());
        Long attachmentId = bo.getGuardianSign().getAttachmentId();
        String orgName = StrUtil.trimToNull(bo.getOrgSign().getName());
        String orgTime = StrUtil.trimToNull(bo.getOrgSign().getTime());
        goalValidator.assertTextClean(guardianName, guardianRelation, orgName);

        Map<String, Object> guardian = new LinkedHashMap<>();
        guardian.put("name", guardianName);
        guardian.put("relation", guardianRelation);
        guardian.put("time", guardianTime);
        guardian.put("attachmentId", attachmentId);
        Map<String, Object> org = new LinkedHashMap<>();
        org.put("name", orgName);
        org.put("time", orgTime);
        Map<String, Object> signRecord = new LinkedHashMap<>();
        if (StrUtil.isNotBlank(plan.getSignRecordJson())) {
            try {
                cn.hutool.json.JSONObject existed = JSONUtil.parseObj(plan.getSignRecordJson());
                if (existed.containsKey("parentSign") && existed.get("parentSign") != null) {
                    signRecord.put("parentSign", existed.get("parentSign"));
                }
            } catch (Exception ignored) {
            }
        }
        signRecord.put("guardianSign", guardian);
        signRecord.put("orgSign", org);
        String signJson = JSONUtil.toJsonStr(signRecord);

        Map<String, Object> before = planSnapshot(plan);
        Date now = new Date();
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, plan.getId())
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_SIGN)
            .set(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_EFFECTIVE)
            .set(FocusIepPlan::getEffectiveAt, now)
            .set(FocusIepPlan::getSignRecordJson, signJson)
            .set(FocusIepPlan::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("计划状态已变化，请刷新后重试", 40904);
        }
        plan.setStatus(FocusConstants.PLAN_STATUS_EFFECTIVE);
        plan.setEffectiveAt(now);
        plan.setSignRecordJson(signJson);
        plan.setUpdateTime(now);
        Map<String, Object> after = planSnapshot(plan);
        after.put("guardianSign", guardian);
        after.put("orgSign", org);
        auditPlan(plan, "sign", before, after, null);

        eventPublisher.publishEvent(new PlanEffectiveEvent(tenantId, plan.getId(), plan.getParentPlanId(),
            plan.getChildId(), plan.getPlanType(), plan.getVersionNo()));

        FocusPlanSignVo vo = new FocusPlanSignVo();
        vo.setPlanId(plan.getId());
        vo.setVersionNo(plan.getVersionNo());
        vo.setStatus(FocusConstants.PLAN_STATUS_EFFECTIVE);
        vo.setEffectiveAt(now);
        return vo;
    }

    // ==================== 修订 / 结案 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long revise(Long id, FocusPlanReviseBo bo) {
        String tenantId = tenantId();
        FocusIepPlan plan = requirePlanWithAccess(id);
        if (!ACTIVE_PLAN_STATUSES.contains(plan.getStatus())) {
            throw new ServiceException("仅已生效 / 执行中 / 待复评的计划可发起修订", 40904);
        }
        if (!"1".equals(plan.getIsCurrent())) {
            throw new ServiceException("仅当前版本可发起修订", 40904);
        }
        String reason = StrUtil.trimToNull(bo == null ? null : bo.getReason());
        if (reason == null) {
            throw new ServiceException("修订原因不能为空", 400);
        }
        goalValidator.assertTextClean(reason);
        eligibilityService.assertSourceAssessmentUnchanged(plan);
        Map<String, Object> before = planSnapshot(plan);
        String newPlanNo = bizNoGenerator.nextPlanNo(eligibilityService.prefixOf(plan.getPlanType()));
        FocusIepPlan draft = planVersionService.copyForRevision(plan, reason, newPlanNo);
        Map<String, Object> after = planSnapshot(draft);
        after.put("oldPlanId", plan.getId());
        after.put("reason", reason);
        auditPlan(draft, "revise", before, after, null);
        eventPublisher.publishEvent(new PlanRevisedEvent(tenantId, plan.getId(), draft.getId(),
            draft.getChildId(), draft.getPlanType(), draft.getVersionNo(), reason));
        return draft.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void close(Long id, FocusPlanCloseBo bo) {
        String tenantId = tenantId();
        FocusIepPlan plan = requirePlanWithAccess(id);
        if (!FocusConstants.PLAN_STATUS_EXECUTING.equals(plan.getStatus())
            && !FocusConstants.PLAN_STATUS_STAGE_REVIEW.equals(plan.getStatus())) {
            throw new ServiceException("仅「执行中」或「待复评」计划可结案", 40904);
        }
        String summary = StrUtil.trimToNull(bo == null ? null : bo.getCloseSummary());
        if (summary == null) {
            throw new ServiceException("结案总结不能为空", 400);
        }
        goalValidator.assertTextClean(summary);
        Map<String, Object> before = planSnapshot(plan);
        Date now = new Date();
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, plan.getId())
            .eq(FocusIepPlan::getTenantId, tenantId)
            .in(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_EXECUTING,
                FocusConstants.PLAN_STATUS_STAGE_REVIEW)
            .set(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_CLOSED)
            .set(FocusIepPlan::getCloseSummary, summary)
            .set(FocusIepPlan::getCloseTime, now)
            .set(FocusIepPlan::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("计划状态已变化，请刷新后重试", 40904);
        }
        plan.setStatus(FocusConstants.PLAN_STATUS_CLOSED);
        plan.setCloseSummary(summary);
        plan.setCloseTime(now);
        plan.setUpdateTime(now);
        auditPlan(plan, "close", before, planSnapshot(plan), null);
    }

    // ==================== 版本链 / 对比 / 看板 ====================

    @Override
    public List<FocusPlanVersionVo> versions(Long id) {
        FocusIepPlan plan = requirePlanWithAccess(id);
        return buildVersions(plan, tenantId());
    }

    @Override
    public FocusPlanCompareVo compare(Long oldId, Long newId) {
        if (oldId == null || newId == null) {
            throw new ServiceException("请选择要对比的两个版本", 400);
        }
        if (Objects.equals(oldId, newId)) {
            throw new ServiceException("请选择两个不同版本进行对比", 400);
        }
        FocusIepPlan oldPlan = requirePlanWithAccess(oldId);
        FocusIepPlan newPlan = requirePlanWithAccess(newId);
        if (!Objects.equals(oldPlan.getChildId(), newPlan.getChildId())
            || !Objects.equals(oldPlan.getPlanType(), newPlan.getPlanType())) {
            throw new ServiceException("仅支持对比同一儿童同一计划类型的版本", 400);
        }
        String tenantId = tenantId();
        if (!sameVersionChain(oldPlan, newPlan, tenantId)) {
            throw new ServiceException("仅支持同一版本链的两个版本对比", 400);
        }
        FocusPlanCompareVo vo = new FocusPlanCompareVo();
        vo.setOldId(oldPlan.getId());
        vo.setNewId(newPlan.getId());
        vo.setOldPlanNo(oldPlan.getPlanNo());
        vo.setNewPlanNo(newPlan.getPlanNo());
        vo.setOldVersionNo(oldPlan.getVersionNo());
        vo.setNewVersionNo(newPlan.getVersionNo());
        vo.setOldStatus(oldPlan.getStatus());
        vo.setNewStatus(newPlan.getStatus());
        vo.setPlanType(oldPlan.getPlanType());
        ChildInfo child = childMap(tenantId, List.of(oldPlan.getChildId())).get(oldPlan.getChildId());
        vo.setChildName(child == null ? null : child.name());

        Map<Long, String> assessmentNos = new HashMap<>();
        Set<Long> assessmentIds = new LinkedHashSet<>();
        if (oldPlan.getSourceAssessmentId() != null) {
            assessmentIds.add(oldPlan.getSourceAssessmentId());
        }
        if (newPlan.getSourceAssessmentId() != null) {
            assessmentIds.add(newPlan.getSourceAssessmentId());
        }
        if (!assessmentIds.isEmpty()) {
            for (FocusAssessment a : assessmentMapper.selectBatchIds(assessmentIds)) {
                assessmentNos.put(a.getId(), a.getAssessmentNo());
            }
        }
        List<FocusPlanCompareFieldVo> basic = new ArrayList<>();
        addDiff(basic, "cycleStart", "周期开始", str(oldPlan.getCycleStart()), str(newPlan.getCycleStart()));
        addDiff(basic, "cycleEnd", "周期结束", str(oldPlan.getCycleEnd()), str(newPlan.getCycleEnd()));
        addDiff(basic, "sourceAssessment", "评估依据",
            sourceAssessmentLabel(oldPlan, assessmentNos), sourceAssessmentLabel(newPlan, assessmentNos));
        addDiff(basic, "summary", "现状与需求摘要", oldPlan.getSummary(), newPlan.getSummary());
        addDiff(basic, "nextReviewDate", "下次评量日期", str(oldPlan.getNextReviewDate()), str(newPlan.getNextReviewDate()));
        addDiff(basic, "remark", "备注", oldPlan.getRemark(), newPlan.getRemark());
        vo.setBasicDiffs(basic);
        vo.setBasicChangedCount((int) basic.stream().filter(f -> Boolean.TRUE.equals(f.getChanged())).count());

        List<FocusPlanCompareItemVo> goalDiffs = diffGoals(oldPlan, newPlan, tenantId);
        List<FocusPlanCompareItemVo> serviceDiffs = diffServices(oldPlan, newPlan);
        vo.setGoalDiffs(goalDiffs);
        vo.setServiceDiffs(serviceDiffs);
        vo.setGoalAddedCount(countChange(goalDiffs, "added"));
        vo.setGoalRemovedCount(countChange(goalDiffs, "removed"));
        vo.setGoalChangedCount(countChange(goalDiffs, "changed"));
        vo.setServiceAddedCount(countChange(serviceDiffs, "added"));
        vo.setServiceRemovedCount(countChange(serviceDiffs, "removed"));
        vo.setServiceChangedCount(countChange(serviceDiffs, "changed"));
        return vo;
    }

    @Override
    public FocusPlanBoardVo board(Long id) {
        String tenantId = tenantId();
        FocusIepPlan plan = requirePlanWithAccess(id);
        LocalDate today = LocalDate.now();
        List<FocusPlanGoalVo> goals = toGoalVos(tenantId, loadGoals(plan), today);
        FocusPlanBoardVo vo = new FocusPlanBoardVo();
        vo.setPlanId(plan.getId());
        vo.setPlanNo(plan.getPlanNo());
        vo.setVersionNo(plan.getVersionNo());
        vo.setStatus(plan.getStatus());
        vo.setCycleStart(plan.getCycleStart());
        vo.setCycleEnd(plan.getCycleEnd());
        vo.setNextReviewDate(plan.getNextReviewDate());
        vo.setGoals(goals);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String code : GOAL_STATUS_CODES) {
            counts.put(code, 0);
        }
        List<FocusPlanGoalVo> overdueGoals = new ArrayList<>();
        List<String> tips = new ArrayList<>();
        for (FocusPlanGoalVo goal : goals) {
            counts.merge(StrUtil.blankToDefault(goal.getStatus(), "1"), 1, Integer::sum);
            if (Boolean.TRUE.equals(goal.getOverdue())) {
                overdueGoals.add(goal);
                String type = GOAL_TYPE_LABELS.getOrDefault(goal.getGoalType(), "目标");
                tips.add(type + "目标 " + StrUtil.blankToDefault(goal.getGoalNo(), "")
                    + "「" + StrUtil.blankToDefault(goal.getGoalDesc(), "") + "」已超期 "
                    + goal.getOverdueDays() + " 天（结束日期 " + goal.getEndDate() + "）");
            }
        }
        vo.setGoalStatusCounts(counts);
        vo.setOverdueGoals(overdueGoals);
        vo.setOverdueTips(tips);

        Long sessions = jdbcTemplate.queryForObject(
            "select count(*) from focus_training_session where tenant_id = ? and plan_id = ? and status = '1'",
            Long.class, tenantId, plan.getId());
        Long durationSec = jdbcTemplate.queryForObject(
            "select coalesce(sum(duration_sec), 0) from focus_training_session "
                + "where tenant_id = ? and plan_id = ? and status = '1'",
            Long.class, tenantId, plan.getId());
        vo.setTrainingSessionCount(sessions == null ? 0L : sessions);
        vo.setTrainingMinutes(durationSec == null ? 0L : durationSec / 60);

        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        List<Long> itemIds = jdbcTemplate.queryForList(
            "select id from focus_training_plan where tenant_id = ? and plan_id = ? and plan_version = ? "
                + "and del_flag = '0'", Long.class, tenantId, plan.getId(), plan.getVersionNo());
        int planned = 0;
        int completed = 0;
        if (CollUtil.isNotEmpty(itemIds)) {
            String in = itemIds.stream().map(i -> "?").collect(Collectors.joining(","));
            List<Object> args = new ArrayList<>();
            args.add(tenantId);
            args.addAll(itemIds);
            args.add(weekStart);
            args.add(weekEnd);
            Integer p = jdbcTemplate.queryForObject(
                "select count(*) from focus_schedule where tenant_id = ? and del_flag = '0' "
                    + "and plan_item_id in (" + in + ") and plan_date between ? and ?",
                Integer.class, args.toArray());
            List<Object> completedArgs = new ArrayList<>(args);
            Integer c = jdbcTemplate.queryForObject(
                "select count(*) from focus_schedule where tenant_id = ? and del_flag = '0' "
                    + "and attendance in ('1','2') and plan_item_id in (" + in + ") and plan_date between ? and ?",
                Integer.class, completedArgs.toArray());
            planned = p == null ? 0 : p;
            completed = c == null ? 0 : c;
        }
        vo.setWeeklyPlannedCount(planned);
        vo.setWeeklyCompletedCount(completed);
        if (planned > 0) {
            vo.setWeeklyPlanCompletionRate(BigDecimal.valueOf(completed * 100L)
                .divide(BigDecimal.valueOf(planned), 2, RoundingMode.HALF_UP));
        }
        vo.setGeneratedAt(new Date());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markExecuting(Long planId) {
        if (planId == null) {
            return false;
        }
        String tenantId = tenantId();
        FocusIepPlan plan = baseMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getId, planId)
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (plan == null) {
            return false;
        }
        if (!FocusConstants.PLAN_STATUS_EFFECTIVE.equals(plan.getStatus())
            || !"1".equals(plan.getIsCurrent())) {
            return false;
        }
        Map<String, Object> before = planSnapshot(plan);
        Date now = new Date();
        LambdaUpdateWrapper<FocusIepPlan> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusIepPlan::getId, plan.getId())
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_EFFECTIVE)
            .eq(FocusIepPlan::getIsCurrent, "1")
            .eq(FocusIepPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusIepPlan::getStatus, FocusConstants.PLAN_STATUS_EXECUTING)
            .set(FocusIepPlan::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            return false;
        }
        plan.setStatus(FocusConstants.PLAN_STATUS_EXECUTING);
        plan.setUpdateTime(now);
        Map<String, Object> after = planSnapshot(plan);
        after.put("trigger", "training_session_completed");
        auditSubEdit(plan, "mark_executing", before, after);
        return true;
    }

    // ==================== 私有辅助：数据访问与权限 ====================

    private FocusIepPlan requirePlanWithAccess(Long id) {
        if (id == null) {
            throw new ServiceException("计划ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusIepPlan plan = baseMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getId, id));
        if (plan == null) {
            throw new ServiceException("计划不存在", 404);
        }
        assertPlanAccess(plan);
        return plan;
    }

    private void assertPlanAccess(FocusIepPlan plan) {
        String tenantId = tenantId();
        FocusChild child = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, plan.getChildId()));
        if (child == null) {
            scopeService.recordDenied(plan.getChildId(), "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        scopeService.assertAccess(child);
    }

    private FocusChild requireChildForWrite(String tenantId, Long childId) {
        FocusChild child = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId));
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        return child;
    }

    private FocusIepGoal requireGoal(String tenantId, Long goalId) {
        if (goalId == null) {
            throw new ServiceException("目标ID不能为空", 400);
        }
        FocusIepGoal goal = goalMapper.selectOne(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getId, goalId));
        if (goal == null) {
            throw new ServiceException("目标不存在", 404);
        }
        return goal;
    }

    private FocusIepService requireService(String tenantId, Long serviceId) {
        if (serviceId == null) {
            throw new ServiceException("服务ID不能为空", 400);
        }
        FocusIepService service = serviceMapper.selectOne(Wrappers.<FocusIepService>lambdaQuery()
            .eq(FocusIepService::getTenantId, tenantId)
            .eq(FocusIepService::getId, serviceId));
        if (service == null) {
            throw new ServiceException("服务不存在", 404);
        }
        return service;
    }

    private List<FocusIepGoal> loadGoals(FocusIepPlan plan) {
        List<FocusIepGoal> list = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, plan.getTenantId())
            .eq(FocusIepGoal::getPlanId, plan.getId())
            .orderByAsc(FocusIepGoal::getSortOrder)
            .orderByAsc(FocusIepGoal::getId));
        return list == null ? new ArrayList<>() : list;
    }

    private List<FocusIepService> loadServices(FocusIepPlan plan) {
        List<FocusIepService> list = serviceMapper.selectList(Wrappers.<FocusIepService>lambdaQuery()
            .eq(FocusIepService::getTenantId, plan.getTenantId())
            .eq(FocusIepService::getPlanId, plan.getId())
            .orderByAsc(FocusIepService::getId));
        return list == null ? new ArrayList<>() : list;
    }

    private List<FocusPlanVo> convertList(String tenantId, List<FocusIepPlan> plans) {
        if (CollUtil.isEmpty(plans)) {
            return new ArrayList<>();
        }
        Set<Long> childIds = plans.stream().map(FocusIepPlan::getChildId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, ChildInfo> children = childMap(tenantId, childIds);
        Set<Long> assessmentIds = plans.stream().map(FocusIepPlan::getSourceAssessmentId)
            .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> assessmentNos = new HashMap<>();
        if (!assessmentIds.isEmpty()) {
            for (FocusAssessment a : assessmentMapper.selectBatchIds(assessmentIds)) {
                assessmentNos.put(a.getId(), a.getAssessmentNo());
            }
        }
        Set<Long> planIds = plans.stream().map(FocusIepPlan::getId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, List<FocusIepGoal>> goalsByPlan = new HashMap<>();
        if (!planIds.isEmpty()) {
            List<FocusIepGoal> goals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
                .eq(FocusIepGoal::getTenantId, tenantId)
                .in(FocusIepGoal::getPlanId, planIds));
            if (goals != null) {
                goalsByPlan = goals.stream().collect(Collectors.groupingBy(FocusIepGoal::getPlanId));
            }
        }
        Map<Long, Long> serviceCounts = new HashMap<>();
        if (!planIds.isEmpty()) {
            List<FocusIepService> services = serviceMapper.selectList(Wrappers.<FocusIepService>lambdaQuery()
                .eq(FocusIepService::getTenantId, tenantId)
                .in(FocusIepService::getPlanId, planIds));
            if (services != null) {
                serviceCounts = services.stream()
                    .collect(Collectors.groupingBy(FocusIepService::getPlanId, Collectors.counting()));
            }
        }
        List<FocusPlanVo> vos = new ArrayList<>();
        for (FocusIepPlan plan : plans) {
            FocusPlanVo vo = BeanUtil.copyProperties(plan, FocusPlanVo.class);
            ChildInfo child = children.get(plan.getChildId());
            if (child != null) {
                vo.setChildNo(child.childNo());
                vo.setChildName(child.name());
            }
            vo.setSourceAssessmentNo(assessmentNos.get(plan.getSourceAssessmentId()));
            List<FocusIepGoal> goals = goalsByPlan.getOrDefault(plan.getId(), List.of());
            vo.setGoalCount(goals.size());
            vo.setLongGoalCount((int) goals.stream()
                .filter(g -> FocusConstants.GOAL_TYPE_LONG.equals(g.getGoalType())).count());
            vo.setShortGoalCount((int) goals.stream()
                .filter(g -> FocusConstants.GOAL_TYPE_SHORT.equals(g.getGoalType())).count());
            vo.setServiceCount(serviceCounts.getOrDefault(plan.getId(), 0L).intValue());
            vos.add(vo);
        }
        return vos;
    }

    private List<FocusPlanGoalVo> toGoalVos(String tenantId, List<FocusIepGoal> goals, LocalDate today) {
        Set<Long> ownerIds = goals.stream().map(FocusIepGoal::getOwnerUserId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> names = userNames(tenantId, ownerIds);
        List<FocusPlanGoalVo> vos = new ArrayList<>();
        for (FocusIepGoal goal : goals) {
            FocusPlanGoalVo vo = BeanUtil.copyProperties(goal, FocusPlanGoalVo.class);
            vo.setOwnerName(names.get(goal.getOwnerUserId()));
            boolean overdue = goal.getEndDate() != null && goal.getEndDate().isBefore(today)
                && (FocusConstants.GOAL_STATUS_NOT_STARTED.equals(goal.getStatus())
                || "2".equals(goal.getStatus()));
            vo.setOverdue(overdue);
            vo.setOverdueDays(overdue ? ChronoUnit.DAYS.between(goal.getEndDate(), today) : 0L);
            vos.add(vo);
        }
        return vos;
    }

    private void fillSourceAssessment(FocusPlanDetailVo vo, FocusIepPlan plan, String tenantId) {
        if (plan.getSourceAssessmentId() == null) {
            return;
        }
        FocusAssessment a = assessmentMapper.selectOne(Wrappers.<FocusAssessment>lambdaQuery()
            .eq(FocusAssessment::getTenantId, tenantId)
            .eq(FocusAssessment::getId, plan.getSourceAssessmentId()));
        if (a == null) {
            return;
        }
        vo.setSourceAssessmentNo(a.getAssessmentNo());
        vo.setSourceAssessmentDate(a.getAssessDate());
        vo.setSourceAssessmentType(a.getAssessType());
        vo.setSourceAssessmentTotalScore(a.getTotalScore());
        vo.setSourceDimScores(parseDimScores(a.getDimScoresJson()));
        vo.setSourceStrengths(a.getStrengths());
        vo.setSourceConcerns(a.getConcerns());
    }

    private List<FocusPlanVersionVo> buildVersions(FocusIepPlan plan, String tenantId) {
        List<FocusIepPlan> all = baseMapper.selectList(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getChildId, plan.getChildId())
            .eq(FocusIepPlan::getPlanType, plan.getPlanType())
            .orderByAsc(FocusIepPlan::getVersionNo)
            .orderByAsc(FocusIepPlan::getId));
        if (all == null) {
            all = new ArrayList<>();
        }
        Map<Long, FocusIepPlan> byId = new LinkedHashMap<>();
        for (FocusIepPlan p : all) {
            byId.put(p.getId(), p);
        }
        if (!byId.containsKey(plan.getId())) {
            byId.put(plan.getId(), plan);
        }
        Long rootId = plan.getId();
        Set<Long> guard = new HashSet<>();
        FocusIepPlan cur = plan;
        while (cur != null && cur.getParentPlanId() != null && guard.add(cur.getId())) {
            rootId = cur.getParentPlanId();
            cur = byId.get(rootId);
        }
        Set<Long> chain = new LinkedHashSet<>();
        chain.add(rootId);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (FocusIepPlan p : byId.values()) {
                if (p.getParentPlanId() != null && chain.contains(p.getParentPlanId()) && chain.add(p.getId())) {
                    changed = true;
                }
            }
        }
        List<FocusIepPlan> chainPlans = byId.values().stream()
            .filter(p -> chain.contains(p.getId()))
            .sorted(Comparator.comparing(p -> p.getVersionNo() == null ? 0 : p.getVersionNo()))
            .collect(Collectors.toList());
        return chainPlans.stream().map(p -> {
            FocusPlanVersionVo vo = new FocusPlanVersionVo();
            BeanUtil.copyProperties(p, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    private boolean sameVersionChain(FocusIepPlan a, FocusIepPlan b, String tenantId) {
        Set<Long> aChain = buildVersions(a, tenantId).stream().map(FocusPlanVersionVo::getId)
            .collect(Collectors.toSet());
        return buildVersions(b, tenantId).stream().anyMatch(v -> aChain.contains(v.getId()));
    }

    private List<FocusPlanCompareItemVo> diffGoals(FocusIepPlan oldPlan, FocusIepPlan newPlan, String tenantId) {
        List<FocusIepGoal> oldGoals = loadGoals(oldPlan);
        List<FocusIepGoal> newGoals = loadGoals(newPlan);
        Set<Long> ownerIds = new HashSet<>();
        for (FocusIepGoal g : oldGoals) {
            if (g.getOwnerUserId() != null) {
                ownerIds.add(g.getOwnerUserId());
            }
        }
        for (FocusIepGoal g : newGoals) {
            if (g.getOwnerUserId() != null) {
                ownerIds.add(g.getOwnerUserId());
            }
        }
        Map<Long, String> names = userNames(tenantId, ownerIds);
        Map<String, FocusIepGoal> oldMap = keyedGoals(oldGoals);
        Map<String, FocusIepGoal> newMap = keyedGoals(newGoals);
        List<FocusPlanCompareItemVo> diffs = new ArrayList<>();
        for (Map.Entry<String, FocusIepGoal> entry : oldMap.entrySet()) {
            FocusIepGoal oldGoal = entry.getValue();
            FocusIepGoal newGoal = newMap.get(entry.getKey());
            if (newGoal == null) {
                FocusPlanCompareItemVo item = new FocusPlanCompareItemVo();
                item.setChangeType("removed");
                item.setItemKey(entry.getKey());
                item.setTitle(goalTitle(oldGoal));
                item.setSummary(goalSummary(oldGoal));
                item.setChanges(goalFieldDiffs(oldGoal, null, names));
                diffs.add(item);
            } else {
                List<FocusPlanCompareFieldVo> changes = goalFieldDiffs(oldGoal, newGoal, names);
                if (changes.stream().anyMatch(f -> Boolean.TRUE.equals(f.getChanged()))) {
                    FocusPlanCompareItemVo item = new FocusPlanCompareItemVo();
                    item.setChangeType("changed");
                    item.setItemKey(entry.getKey());
                    item.setTitle(goalTitle(newGoal));
                    item.setSummary(goalSummary(newGoal));
                    item.setChanges(changes);
                    diffs.add(item);
                }
            }
        }
        for (Map.Entry<String, FocusIepGoal> entry : newMap.entrySet()) {
            if (!oldMap.containsKey(entry.getKey())) {
                FocusIepGoal newGoal = entry.getValue();
                FocusPlanCompareItemVo item = new FocusPlanCompareItemVo();
                item.setChangeType("added");
                item.setItemKey(entry.getKey());
                item.setTitle(goalTitle(newGoal));
                item.setSummary(goalSummary(newGoal));
                item.setChanges(goalFieldDiffs(null, newGoal, names));
                diffs.add(item);
            }
        }
        return diffs;
    }

    private Map<String, FocusIepGoal> keyedGoals(List<FocusIepGoal> goals) {
        Map<String, FocusIepGoal> map = new LinkedHashMap<>();
        int seq = 1;
        for (FocusIepGoal g : goals) {
            String key = StrUtil.isNotBlank(g.getGoalNo()) ? g.getGoalNo() : "ID-" + g.getId();
            if (map.containsKey(key)) {
                key = key + "#" + seq;
            }
            seq++;
            map.put(key, g);
        }
        return map;
    }

    private List<FocusPlanCompareFieldVo> goalFieldDiffs(FocusIepGoal a, FocusIepGoal b, Map<Long, String> names) {
        List<FocusPlanCompareFieldVo> list = new ArrayList<>();
        addDiff(list, "goalType", "类型",
            a == null ? null : labelOf(GOAL_TYPE_LABELS, a.getGoalType()),
            b == null ? null : labelOf(GOAL_TYPE_LABELS, b.getGoalType()));
        addDiff(list, "dimensionCode", "维度", a == null ? null : a.getDimensionCode(), b == null ? null : b.getDimensionCode());
        addDiff(list, "goalDesc", "目标描述", a == null ? null : a.getGoalDesc(), b == null ? null : b.getGoalDesc());
        addDiff(list, "baselineValue", "基线值", a == null ? null : a.getBaselineValue(), b == null ? null : b.getBaselineValue());
        addDiff(list, "targetValue", "目标值", a == null ? null : a.getTargetValue(), b == null ? null : b.getTargetValue());
        addDiff(list, "measureMethod", "测量方式",
            a == null ? null : labelOf(MEASURE_LABELS, a.getMeasureMethod()),
            b == null ? null : labelOf(MEASURE_LABELS, b.getMeasureMethod()));
        addDiff(list, "measureFreq", "评量频次", a == null ? null : a.getMeasureFreq(), b == null ? null : b.getMeasureFreq());
        addDiff(list, "startDate", "开始日期", a == null ? null : str(a.getStartDate()),
            b == null ? null : str(b.getStartDate()));
        addDiff(list, "endDate", "结束日期", a == null ? null : str(a.getEndDate()), b == null ? null : str(b.getEndDate()));
        addDiff(list, "owner", "责任人",
            a == null ? null : names.getOrDefault(a.getOwnerUserId(), str(a.getOwnerUserId())),
            b == null ? null : names.getOrDefault(b.getOwnerUserId(), str(b.getOwnerUserId())));
        addDiff(list, "remark", "备注", a == null ? null : a.getRemark(), b == null ? null : b.getRemark());
        return list;
    }

    private List<FocusPlanCompareItemVo> diffServices(FocusIepPlan oldPlan, FocusIepPlan newPlan) {
        Map<String, FocusIepService> oldMap = keyedServices(loadServices(oldPlan));
        Map<String, FocusIepService> newMap = keyedServices(loadServices(newPlan));
        List<FocusPlanCompareItemVo> diffs = new ArrayList<>();
        for (Map.Entry<String, FocusIepService> entry : oldMap.entrySet()) {
            FocusIepService oldS = entry.getValue();
            FocusIepService newS = newMap.get(entry.getKey());
            if (newS == null) {
                FocusPlanCompareItemVo item = new FocusPlanCompareItemVo();
                item.setChangeType("removed");
                item.setItemKey(entry.getKey());
                item.setTitle(oldS.getServiceName());
                item.setSummary(serviceSummary(oldS));
                item.setChanges(serviceFieldDiffs(oldS, null));
                diffs.add(item);
            } else {
                List<FocusPlanCompareFieldVo> changes = serviceFieldDiffs(oldS, newS);
                if (changes.stream().anyMatch(f -> Boolean.TRUE.equals(f.getChanged()))) {
                    FocusPlanCompareItemVo item = new FocusPlanCompareItemVo();
                    item.setChangeType("changed");
                    item.setItemKey(entry.getKey());
                    item.setTitle(newS.getServiceName());
                    item.setSummary(serviceSummary(newS));
                    item.setChanges(changes);
                    diffs.add(item);
                }
            }
        }
        for (Map.Entry<String, FocusIepService> entry : newMap.entrySet()) {
            if (!oldMap.containsKey(entry.getKey())) {
                FocusIepService newS = entry.getValue();
                FocusPlanCompareItemVo item = new FocusPlanCompareItemVo();
                item.setChangeType("added");
                item.setItemKey(entry.getKey());
                item.setTitle(newS.getServiceName());
                item.setSummary(serviceSummary(newS));
                item.setChanges(serviceFieldDiffs(null, newS));
                diffs.add(item);
            }
        }
        return diffs;
    }

    private Map<String, FocusIepService> keyedServices(List<FocusIepService> services) {
        Map<String, FocusIepService> map = new LinkedHashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        for (FocusIepService s : services) {
            String base = s.getServiceType() + "|" + StrUtil.blankToDefault(s.getServiceName(), "");
            int n = counts.merge(base, 1, Integer::sum);
            map.put(base + "#" + n, s);
        }
        return map;
    }

    private List<FocusPlanCompareFieldVo> serviceFieldDiffs(FocusIepService a, FocusIepService b) {
        List<FocusPlanCompareFieldVo> list = new ArrayList<>();
        addDiff(list, "serviceType", "服务类型",
            a == null ? null : SERVICE_TYPE_LABELS.getOrDefault(a.getServiceType(), a.getServiceType()),
            b == null ? null : SERVICE_TYPE_LABELS.getOrDefault(b.getServiceType(), b.getServiceType()));
        addDiff(list, "serviceName", "服务名称", a == null ? null : a.getServiceName(), b == null ? null : b.getServiceName());
        addDiff(list, "freqDesc", "频次", a == null ? null : a.getFreqDesc(), b == null ? null : b.getFreqDesc());
        addDiff(list, "durationMin", "单次时长（分钟）",
            a == null ? null : str(a.getDurationMin()), b == null ? null : str(b.getDurationMin()));
        addDiff(list, "provider", "提供方", a == null ? null : a.getProvider(), b == null ? null : b.getProvider());
        addDiff(list, "place", "场所", a == null ? null : a.getPlace(), b == null ? null : b.getPlace());
        addDiff(list, "startDate", "开始日期", a == null ? null : str(a.getStartDate()), b == null ? null : str(b.getStartDate()));
        addDiff(list, "endDate", "结束日期", a == null ? null : str(a.getEndDate()), b == null ? null : str(b.getEndDate()));
        addDiff(list, "remark", "备注", a == null ? null : a.getRemark(), b == null ? null : b.getRemark());
        return list;
    }

    private void addDiff(List<FocusPlanCompareFieldVo> list, String field, String label, String oldValue, String newValue) {
        FocusPlanCompareFieldVo vo = new FocusPlanCompareFieldVo();
        vo.setField(field);
        vo.setLabel(label);
        vo.setOldValue(oldValue);
        vo.setNewValue(newValue);
        vo.setChanged(!Objects.equals(oldValue, newValue));
        list.add(vo);
    }

    private int countChange(List<FocusPlanCompareItemVo> items, String changeType) {
        return (int) items.stream().filter(i -> changeType.equals(i.getChangeType())).count();
    }

    private String labelOf(Map<String, String> labels, String code) {
        if (code == null) {
            return null;
        }
        return labels.getOrDefault(code, code);
    }

    private String sourceAssessmentLabel(FocusIepPlan plan, Map<Long, String> assessmentNos) {
        if (plan.getSourceAssessmentId() == null) {
            return null;
        }
        return assessmentNos.getOrDefault(plan.getSourceAssessmentId(), String.valueOf(plan.getSourceAssessmentId()));
    }

    private String goalTitle(FocusIepGoal goal) {
        return StrUtil.blankToDefault(goal.getGoalNo(), "") + " " + StrUtil.blankToDefault(goal.getGoalDesc(), "");
    }

    private String goalSummary(FocusIepGoal goal) {
        return GOAL_TYPE_LABELS.getOrDefault(goal.getGoalType(), "目标") + " · 目标值 "
            + StrUtil.blankToDefault(goal.getTargetValue(), "未填") + " · 责任人 "
            + (goal.getOwnerUserId() == null ? "未填" : String.valueOf(goal.getOwnerUserId()));
    }

    private String serviceSummary(FocusIepService service) {
        return SERVICE_TYPE_LABELS.getOrDefault(service.getServiceType(), "服务") + " · "
            + StrUtil.blankToDefault(service.getFreqDesc(), "频次未填");
    }

    private List<FocusPlanMeetingVo> loadMeetings(String tenantId, Long planId) {
        return jdbcTemplate.query(
            "select m.id, m.meeting_no, m.plan_id, m.plan_version, m.meeting_time, m.place, "
                + "u.nick_name host_name, m.guardian_attended, m.decision, m.status, m.create_time "
                + "from focus_team_meeting m left join sys_user u on u.user_id = m.host_user_id "
                + "and u.tenant_id = m.tenant_id where m.tenant_id = ? and m.plan_id = ? and m.del_flag = '0' "
                + "order by m.meeting_time desc, m.id desc",
            (rs, rowNum) -> {
                FocusPlanMeetingVo vo = new FocusPlanMeetingVo();
                vo.setId(rs.getLong("id"));
                vo.setMeetingNo(rs.getString("meeting_no"));
                vo.setPlanId(rs.getLong("plan_id"));
                vo.setPlanVersion((Integer) rs.getObject("plan_version"));
                vo.setMeetingTime(toDate(rs.getTimestamp("meeting_time")));
                vo.setPlace(rs.getString("place"));
                vo.setHostName(rs.getString("host_name"));
                vo.setGuardianAttended(rs.getString("guardian_attended"));
                vo.setDecision(rs.getString("decision"));
                vo.setStatus(rs.getString("status"));
                vo.setCreateTime(toDate(rs.getTimestamp("create_time")));
                return vo;
            }, tenantId, planId);
    }

    private List<FocusPlanReviewVo> loadReviews(String tenantId, Long planId) {
        return jdbcTemplate.query(
            "select s.id, s.review_no, s.plan_id, s.plan_version, s.review_date, u.nick_name reviewer_name, "
                + "s.status, s.overall_rate, s.comment, s.audit_time from focus_stage_review s "
                + "left join sys_user u on u.user_id = s.reviewer_id and u.tenant_id = s.tenant_id "
                + "where s.tenant_id = ? and s.plan_id = ? and s.del_flag = '0' "
                + "order by s.review_date desc, s.id desc",
            (rs, rowNum) -> {
                FocusPlanReviewVo vo = new FocusPlanReviewVo();
                vo.setId(rs.getLong("id"));
                vo.setReviewNo(rs.getString("review_no"));
                vo.setPlanId(rs.getLong("plan_id"));
                vo.setPlanVersion((Integer) rs.getObject("plan_version"));
                vo.setReviewDate(toLocalDate(rs.getDate("review_date")));
                vo.setReviewerName(rs.getString("reviewer_name"));
                vo.setStatus(rs.getString("status"));
                vo.setOverallRate(rs.getBigDecimal("overall_rate"));
                vo.setComment(rs.getString("comment"));
                vo.setAuditTime(toDate(rs.getTimestamp("audit_time")));
                return vo;
            }, tenantId, planId);
    }

    private Map<String, Object> parseSignRecord(String json) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (StrUtil.isBlank(json)) {
            return map;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            for (String key : obj.keySet()) {
                map.put(key, obj.get(key));
            }
        } catch (Exception e) {
            log.warn("解析计划签字记录失败 json={}", json, e);
        }
        return map;
    }

    // ==================== 私有辅助：字段应用与校验 ====================

    private void applyGoalFields(FocusIepGoal goal, FocusPlanGoalBo bo) {
        goal.setGoalType(bo.getGoalType());
        goal.setDimensionCode(StrUtil.trimToNull(bo.getDimensionCode()));
        goal.setGoalDesc(StrUtil.trimToNull(bo.getGoalDesc()));
        goal.setBaselineValue(StrUtil.trimToNull(bo.getBaselineValue()));
        goal.setTargetValue(StrUtil.trimToNull(bo.getTargetValue()));
        goal.setMeasureMethod(StrUtil.trimToNull(bo.getMeasureMethod()));
        goal.setMeasureFreq(StrUtil.trimToNull(bo.getMeasureFreq()));
        goal.setStartDate(bo.getStartDate());
        goal.setEndDate(bo.getEndDate());
        goal.setOwnerUserId(bo.getOwnerUserId());
        goal.setRemark(StrUtil.trimToNull(bo.getRemark()));
    }

    private void applyServiceFields(FocusIepService service, FocusPlanServiceBo bo) {
        service.setServiceType(bo.getServiceType());
        service.setServiceName(StrUtil.trimToNull(bo.getServiceName()));
        service.setFreqDesc(StrUtil.trimToNull(bo.getFreqDesc()));
        service.setDurationMin(bo.getDurationMin());
        service.setProvider(StrUtil.trimToNull(bo.getProvider()));
        service.setPlace(StrUtil.trimToNull(bo.getPlace()));
        service.setStartDate(bo.getStartDate());
        service.setEndDate(bo.getEndDate());
        service.setRemark(StrUtil.trimToNull(bo.getRemark()));
    }

    private void validateService(FocusIepService service) {
        goalValidator.assertTextClean(service.getServiceName(), service.getFreqDesc(),
            service.getProvider(), service.getPlace(), service.getRemark());
        if (service.getStartDate() != null && service.getEndDate() != null
            && service.getEndDate().isBefore(service.getStartDate())) {
            throw new ServiceException("服务结束日期不能早于开始日期", 400);
        }
    }

    private void validateCycle(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new ServiceException("计划周期起止日期不能为空", 400);
        }
        if (end.isBefore(start)) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("周期结束日期不能早于开始日期");
        }
    }

    private void assertSignComplete(FocusPlanSignBo bo) {
        boolean complete = bo != null && bo.getGuardianSign() != null && bo.getOrgSign() != null
            && StrUtil.isNotBlank(bo.getGuardianSign().getName())
            && StrUtil.isNotBlank(bo.getGuardianSign().getRelation())
            && StrUtil.isNotBlank(bo.getGuardianSign().getTime())
            && bo.getGuardianSign().getAttachmentId() != null
            && StrUtil.isNotBlank(bo.getOrgSign().getName())
            && StrUtil.isNotBlank(bo.getOrgSign().getTime());
        if (!complete) {
            throw new ServiceException("签字信息不完整：须同时填写监护人签字（姓名、关系、时间、签字件）"
                + "与机构签发（姓名、时间）", 40904);
        }
    }

    private String nextGoalNo(Long planId) {
        List<FocusIepGoal> goals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId())
            .eq(FocusIepGoal::getPlanId, planId));
        int max = 0;
        if (goals != null) {
            for (FocusIepGoal g : goals) {
                if (g.getGoalNo() == null) {
                    continue;
                }
                Matcher m = GOAL_NO_PATTERN.matcher(g.getGoalNo());
                if (m.matches()) {
                    try {
                        max = Math.max(max, Integer.parseInt(m.group(1)));
                    } catch (NumberFormatException ignored) {
                        // ignore malformed legacy goal_no
                    }
                }
            }
        }
        return String.format("G-%03d", max + 1);
    }

    private int nextGoalSortOrder(Long planId) {
        List<FocusIepGoal> goals = loadGoals(planById(planId));
        int max = 0;
        for (FocusIepGoal g : goals) {
            if (g.getSortOrder() != null) {
                max = Math.max(max, g.getSortOrder());
            }
        }
        return max + 1;
    }

    private FocusIepPlan planById(Long planId) {
        FocusIepPlan p = new FocusIepPlan();
        p.setId(planId);
        p.setTenantId(tenantId());
        return p;
    }

    // ==================== 私有辅助：快照 / 审计 ====================

    private void auditPlan(FocusIepPlan plan, String action, Map<String, Object> before,
                           Map<String, Object> after, String childName) {
        auditRecorder.record(plan.getTenantId(), OBJ_TYPE, action, OBJ_TYPE, String.valueOf(plan.getId()),
            StrUtil.subPre(StrUtil.blankToDefault(plan.getPlanNo(), ""), 100),
            toJson(before), toJson(after), "1", null);
    }

    private void auditSubEdit(FocusIepPlan plan, String subAction, Map<String, Object> before,
                              Map<String, Object> after) {
        Map<String, Object> afterMap = new LinkedHashMap<>();
        afterMap.put("subAction", subAction);
        if (after != null) {
            afterMap.put("item", after);
        }
        Map<String, Object> beforeMap = null;
        if (before != null) {
            beforeMap = new LinkedHashMap<>();
            beforeMap.put("subAction", subAction);
            beforeMap.put("item", before);
        }
        auditPlan(plan, "edit", beforeMap, afterMap, null);
    }

    private Map<String, Object> planSnapshot(FocusIepPlan p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("planNo", p.getPlanNo());
        m.put("childId", p.getChildId());
        m.put("planType", p.getPlanType());
        m.put("versionNo", p.getVersionNo());
        m.put("parentPlanId", p.getParentPlanId());
        m.put("isCurrent", p.getIsCurrent());
        m.put("cycleStart", str(p.getCycleStart()));
        m.put("cycleEnd", str(p.getCycleEnd()));
        m.put("status", p.getStatus());
        m.put("sourceAssessmentId", p.getSourceAssessmentId());
        m.put("summary", p.getSummary());
        m.put("reviseReason", p.getReviseReason());
        m.put("rejectReason", p.getRejectReason());
        m.put("nextReviewDate", str(p.getNextReviewDate()));
        m.put("closeSummary", p.getCloseSummary());
        return m;
    }

    private Map<String, Object> goalSnapshot(FocusIepGoal g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.getId());
        m.put("planId", g.getPlanId());
        m.put("goalNo", g.getGoalNo());
        m.put("goalType", g.getGoalType());
        m.put("dimensionCode", g.getDimensionCode());
        m.put("goalDesc", g.getGoalDesc());
        m.put("baselineValue", g.getBaselineValue());
        m.put("targetValue", g.getTargetValue());
        m.put("measureMethod", g.getMeasureMethod());
        m.put("measureFreq", g.getMeasureFreq());
        m.put("startDate", str(g.getStartDate()));
        m.put("endDate", str(g.getEndDate()));
        m.put("ownerUserId", g.getOwnerUserId());
        m.put("status", g.getStatus());
        m.put("sortOrder", g.getSortOrder());
        m.put("remark", g.getRemark());
        return m;
    }

    private Map<String, Object> serviceSnapshot(FocusIepService s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("planId", s.getPlanId());
        m.put("serviceType", s.getServiceType());
        m.put("serviceName", s.getServiceName());
        m.put("freqDesc", s.getFreqDesc());
        m.put("durationMin", s.getDurationMin());
        m.put("provider", s.getProvider());
        m.put("place", s.getPlace());
        m.put("startDate", str(s.getStartDate()));
        m.put("endDate", str(s.getEndDate()));
        m.put("remark", s.getRemark());
        return m;
    }

    private String toJson(Map<String, Object> map) {
        return map == null ? null : StrUtil.subPre(JSONUtil.toJsonStr(map), AUDIT_JSON_MAX);
    }

    // ==================== 私有辅助：通用 ====================

    private Map<Long, ChildInfo> childMap(String tenantId, Collection<Long> ids) {
        Map<Long, ChildInfo> map = new HashMap<>();
        if (CollUtil.isEmpty(ids)) {
            return map;
        }
        String in = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.addAll(ids);
        jdbcTemplate.query("select id, child_no, name, gender, birth_date from focus_child "
                + "where tenant_id = ? and del_flag = '0' and id in (" + in + ")",
            rs -> {
                LocalDate birthDate = toLocalDate(rs.getDate("birth_date"));
                map.put(rs.getLong("id"), new ChildInfo(rs.getLong("id"), rs.getString("child_no"),
                    rs.getString("name"), rs.getString("gender"), birthDate));
            }, args.toArray());
        return map;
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

    private Map<String, BigDecimal> parseDimScores(String dimScoresJson) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        if (StrUtil.isBlank(dimScoresJson)) {
            return map;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(dimScoresJson);
            for (String key : obj.keySet()) {
                BigDecimal val = obj.getBigDecimal(key);
                if (val != null) {
                    map.put(key, val);
                }
            }
        } catch (Exception e) {
            log.warn("解析评估维度得分失败 dimScoresJson={}", dimScoresJson, e);
        }
        return map;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static LocalDate toLocalDate(java.sql.Date date) {
        return date == null ? null : date.toLocalDate();
    }

    private static Date toDate(Timestamp ts) {
        return ts == null ? null : new Date(ts.getTime());
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return t;
    }

    private static <T> TableDataInfo<T> emptyPage(PageQuery pq) {
        var page = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<T>(pq.getPageNum(), pq.getPageSize(), 0);
        return TableDataInfo.build(page);
    }

    private record ChildInfo(Long id, String childNo, String name, String gender, LocalDate birthDate) {
    }
}
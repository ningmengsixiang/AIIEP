package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusStageReview;
import org.dromara.focus.domain.FocusStageReviewItem;
import org.dromara.focus.domain.bo.FocusPlanReviseBo;
import org.dromara.focus.domain.bo.FocusStageReviewAuditBo;
import org.dromara.focus.domain.bo.FocusStageReviewBo;
import org.dromara.focus.domain.bo.FocusStageReviewCreateBo;
import org.dromara.focus.domain.bo.FocusStageReviewInvalidateBo;
import org.dromara.focus.domain.bo.FocusStageReviewRateBo;
import org.dromara.focus.domain.bo.FocusStageReviewReviseBo;
import org.dromara.focus.domain.bo.FocusStageReviewSubmitBo;
import org.dromara.focus.domain.event.StageReviewConfirmedEvent;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.GoalQuantifyValidator;
import org.dromara.focus.domain.service.StageReviewService;
import org.dromara.focus.domain.vo.FocusStageReviewDetailVo;
import org.dromara.focus.domain.vo.FocusStageReviewItemVo;
import org.dromara.focus.domain.vo.FocusStageReviewVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusStageReviewItemMapper;
import org.dromara.focus.mapper.FocusStageReviewMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusPlanService;
import org.dromara.focus.service.IFocusStageReviewService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 阶段评量服务实现（StageReview + StageReviewItem，T15；F4.8 / R09 / UC-17 / AC-09 / V09）。
 *
 * <p>状态机：0 待评 →提交→ 1 待复核 →复核通过→ 2 已确认；1 →复核退回→ 0；0/1 →作废→ 3。
 * 评量项只来自创建时短期目标快照不可增删；achieve_level 无默认值；达成率仅作参考值由复核通过时计算。
 * 已确认评量可一键带入修订生成 vN+1 计划草稿并带入调整建议。关键操作写审计（module=review）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusStageReviewServiceImpl implements IFocusStageReviewService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final String OBJ_TYPE = "review";
    private static final String OBJ_TYPE_PLAN = "plan";

    private final FocusStageReviewMapper baseMapper;
    private final FocusStageReviewItemMapper itemMapper;
    private final FocusIepPlanMapper planMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusChildMapper childMapper;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final GoalQuantifyValidator goalValidator;
    private final StageReviewService stageReviewService;
    private final IFocusPlanService planService;
    private final ApplicationEventPublisher eventPublisher;
    private final JdbcTemplate jdbcTemplate;

    // ==================== 列表 / 详情 ====================

    @Override
    public TableDataInfo<FocusStageReviewVo> queryPageList(FocusStageReviewBo bo, PageQuery pageQuery) {
        FocusStageReviewBo q = bo == null ? new FocusStageReviewBo() : bo;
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
        LambdaQueryWrapper<FocusStageReview> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusStageReview::getTenantId, tenantId)
            .like(StrUtil.isNotBlank(q.getReviewNo()), FocusStageReview::getReviewNo,
                StrUtil.trimToNull(q.getReviewNo()))
            .eq(q.getPlanId() != null, FocusStageReview::getPlanId, q.getPlanId())
            .eq(q.getPlanVersion() != null, FocusStageReview::getPlanVersion, q.getPlanVersion())
            .eq(q.getChildId() != null, FocusStageReview::getChildId, q.getChildId())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusStageReview::getStatus, StrUtil.trimToNull(q.getStatus()));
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
                lqw.in(FocusStageReview::getChildId, visible);
            } else if (nameMatched != null) {
                lqw.in(FocusStageReview::getChildId, nameMatched);
            }
        }
        lqw.orderByDesc(FocusStageReview::getCreateTime).orderByDesc(FocusStageReview::getId);
        Page<FocusStageReview> page = baseMapper.selectPage(pq.build(), lqw);
        List<FocusStageReviewVo> vos = convertList(tenantId, page.getRecords());
        Page<FocusStageReviewVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusStageReviewDetailVo queryDetail(Long id) {
        String tenantId = tenantId();
        FocusStageReview review = requireReviewWithAccess(tenantId, id);
        List<FocusStageReviewVo> summaries = convertList(tenantId, List.of(review));
        FocusStageReviewDetailVo vo = new FocusStageReviewDetailVo();
        if (!summaries.isEmpty()) {
            BeanUtil.copyProperties(summaries.get(0), vo);
        }
        List<FocusStageReviewItem> items = stageReviewService.listItems(tenantId, review.getId());
        List<FocusStageReviewItemVo> itemVos = new ArrayList<>();
        for (FocusStageReviewItem item : items) {
            itemVos.add(toItemVo(item));
        }
        vo.setItems(itemVos);
        return vo;
    }

    // ==================== 创建 / 逐条评分 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(FocusStageReviewCreateBo bo) {
        String tenantId = tenantId();
        Long planId = bo == null ? null : bo.getPlanId();
        if (planId == null) {
            throw new ServiceException("计划ID不能为空", 400);
        }
        FocusIepPlan plan = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getId, planId));
        if (plan == null) {
            throw new ServiceException("计划不存在", 404);
        }
        assertChildAccess(tenantId, plan.getChildId());
        String originalStatus = plan.getStatus();
        FocusStageReview review = stageReviewService.createDraft(plan, currentUserId(), LocalDate.now());
        Map<String, Object> after = snapshot(review);
        after.put("planStatusBefore", originalStatus);
        after.put("planStatusAfter", plan.getStatus());
        audit(tenantId, "add", review, null, after);
        if (!Objects.equals(originalStatus, plan.getStatus())) {
            auditPlanOpenReview(tenantId, plan, originalStatus, review);
        }
        return review.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rate(Long id, FocusStageReviewRateBo bo) {
        if (bo == null || bo.getGoalId() == null) {
            throw new ServiceException("目标ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusStageReview review = requireReviewWithAccess(tenantId, id);
        assertStatus(review, FocusConstants.REVIEW_STATUS_PENDING, "仅待评状态的评量表可评分");
        FocusStageReviewItem item = stageReviewService.listItems(tenantId, review.getId()).stream()
            .filter(it -> Objects.equals(it.getGoalId(), bo.getGoalId()))
            .findFirst()
            .orElseThrow(() -> new ServiceException("评量项不存在或不属于该评量表", 400));
        if (!List.of("1", "2", "3", "4").contains(bo.getAchieveLevel())) {
            throw new ServiceException("达成程度只能为 1 达成 / 2 部分达成 / 3 未达成 / 4 不再适用", 400);
        }
        goalValidator.assertTextClean(bo.getBasis(), bo.getSuggestion());
        Map<String, Object> before = itemMap(item);
        String basis = StrUtil.trimToNull(bo.getBasis());
        if (basis == null) {
            throw new ServiceException("评量依据不能为空", 400);
        }
        String suggestion = StrUtil.trimToNull(bo.getSuggestion());
        Date now = new Date();
        LambdaUpdateWrapper<FocusStageReviewItem> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusStageReviewItem::getId, item.getId())
            .eq(FocusStageReviewItem::getTenantId, tenantId)
            .eq(FocusStageReviewItem::getReviewId, review.getId())
            .set(FocusStageReviewItem::getAchieveLevel, bo.getAchieveLevel())
            .set(FocusStageReviewItem::getBasis, basis)
            .set(FocusStageReviewItem::getSuggestion, suggestion)
            .set(FocusStageReviewItem::getUpdateTime, now);
        int rows = itemMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("评量项状态已变化，请刷新后重试", 40904);
        }
        item.setAchieveLevel(bo.getAchieveLevel());
        item.setBasis(basis);
        item.setSuggestion(suggestion);
        Map<String, Object> after = itemMap(item);
        after.put("subAction", "rate");
        before.put("subAction", "rate");
        audit(tenantId, "edit", review, before, after);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long id, FocusStageReviewSubmitBo bo) {
        String tenantId = tenantId();
        FocusStageReview review = requireReviewWithAccess(tenantId, id);
        assertStatus(review, FocusConstants.REVIEW_STATUS_PENDING, "仅待评状态的评量表可提交复核");
        List<FocusStageReviewItem> items = stageReviewService.listItems(tenantId, review.getId());
        long unrated = items.stream().filter(it -> StrUtil.isBlank(it.getAchieveLevel())).count();
        if (items.isEmpty()) {
            throw new ServiceException("评量表无评量项，无法提交", 400);
        }
        if (unrated > 0) {
            throw new ServiceException("仍有 " + unrated + " 项未选择达成程度，无法提交复核", 400);
        }
        String comment = StrUtil.trimToNull(bo == null ? null : bo.getComment());
        goalValidator.assertTextClean(comment);
        Map<String, Object> before = snapshot(review);
        Date now = new Date();
        LambdaUpdateWrapper<FocusStageReview> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusStageReview::getId, review.getId())
            .eq(FocusStageReview::getTenantId, tenantId)
            .eq(FocusStageReview::getStatus, FocusConstants.REVIEW_STATUS_PENDING)
            .set(FocusStageReview::getStatus, FocusConstants.REVIEW_STATUS_REVIEWING)
            .set(FocusStageReview::getComment, comment)
            .set(FocusStageReview::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("评量表状态已变化，请刷新后重试", 40904);
        }
        review.setStatus(FocusConstants.REVIEW_STATUS_REVIEWING);
        review.setComment(comment);
        review.setUpdateTime(now);
        audit(tenantId, "submit", review, before, snapshot(review));
    }

    // ==================== 复核 / 作废 / 带入修订 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, FocusStageReviewAuditBo bo) {
        if (bo == null || bo.getPass() == null) {
            throw new ServiceException("复核结论不能为空", 400);
        }
        String tenantId = tenantId();
        FocusStageReview review = requireReviewWithAccess(tenantId, id);
        assertStatus(review, FocusConstants.REVIEW_STATUS_REVIEWING, "仅待复核状态的评量表可复核");
        String comment = StrUtil.trimToNull(bo.getComment());
        goalValidator.assertTextClean(comment);
        Map<String, Object> before = snapshot(review);
        Date now = new Date();
        Long operator = currentUserId();
        if (Boolean.TRUE.equals(bo.getPass())) {
            List<FocusStageReviewItem> items = stageReviewService.listItems(tenantId, review.getId());
            if (items.isEmpty()) {
                throw new ServiceException("评量表无评量项，无法复核", 400);
            }
            for (FocusStageReviewItem item : items) {
                String level = item.getAchieveLevel();
                if (StrUtil.isBlank(level) || !List.of("1", "2", "3", "4").contains(level)) {
                    throw new ServiceException("存在未完成评分的评量项，无法复核通过", 400);
                }
            }
            BigDecimal overallRate = StageReviewService.computeOverallRate(items);
            LambdaUpdateWrapper<FocusStageReview> uw = Wrappers.lambdaUpdate();
            uw.eq(FocusStageReview::getId, review.getId())
                .eq(FocusStageReview::getTenantId, tenantId)
                .eq(FocusStageReview::getStatus, FocusConstants.REVIEW_STATUS_REVIEWING)
                .set(FocusStageReview::getStatus, FocusConstants.REVIEW_STATUS_CONFIRMED)
                .set(FocusStageReview::getOverallRate, overallRate)
                .set(FocusStageReview::getAuditorId, operator)
                .set(FocusStageReview::getAuditTime, now)
                .set(FocusStageReview::getAuditComment, comment)
                .set(FocusStageReview::getUpdateTime, now);
            int rows = baseMapper.update(null, uw);
            if (rows == 0) {
                throw new ServiceException("评量表状态已变化，请刷新后重试", 40904);
            }
            review.setStatus(FocusConstants.REVIEW_STATUS_CONFIRMED);
            review.setOverallRate(overallRate);
            review.setAuditorId(operator);
            review.setAuditTime(now);
            review.setAuditComment(comment);
            review.setUpdateTime(now);
            Map<String, Object> goalChanges = syncGoalStatuses(tenantId, items);
            Map<String, Object> after = snapshot(review);
            after.put("pass", true);
            after.put("goalStatusChanges", goalChanges);
            eventPublisher.publishEvent(new StageReviewConfirmedEvent(tenantId, review.getId(),
                review.getPlanId(), overallRate));
            audit(tenantId, "review", review, before, after);
        } else {
            if (comment == null) {
                throw new ServiceException("退回修改必须填写复核意见", 400);
            }
            LambdaUpdateWrapper<FocusStageReview> uw = Wrappers.lambdaUpdate();
            uw.eq(FocusStageReview::getId, review.getId())
                .eq(FocusStageReview::getTenantId, tenantId)
                .eq(FocusStageReview::getStatus, FocusConstants.REVIEW_STATUS_REVIEWING)
                .set(FocusStageReview::getStatus, FocusConstants.REVIEW_STATUS_PENDING)
                .set(FocusStageReview::getAuditorId, operator)
                .set(FocusStageReview::getAuditTime, now)
                .set(FocusStageReview::getAuditComment, comment)
                .set(FocusStageReview::getUpdateTime, now);
            int rows = baseMapper.update(null, uw);
            if (rows == 0) {
                throw new ServiceException("评量表状态已变化，请刷新后重试", 40904);
            }
            review.setStatus(FocusConstants.REVIEW_STATUS_PENDING);
            review.setAuditorId(operator);
            review.setAuditTime(now);
            review.setAuditComment(comment);
            review.setUpdateTime(now);
            Map<String, Object> after = snapshot(review);
            after.put("pass", false);
            audit(tenantId, "review", review, before, after);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void invalidate(Long id, FocusStageReviewInvalidateBo bo) {
        String tenantId = tenantId();
        FocusStageReview review = requireReviewWithAccess(tenantId, id);
        if (!FocusConstants.REVIEW_STATUS_PENDING.equals(review.getStatus())
            && !FocusConstants.REVIEW_STATUS_REVIEWING.equals(review.getStatus())) {
            throw new ServiceException("仅待评或待复核的评量表可作废", 40904);
        }
        String reason = StrUtil.trimToNull(bo == null ? null : bo.getReason());
        goalValidator.assertTextClean(reason);
        Map<String, Object> before = snapshot(review);
        Date now = new Date();
        LambdaUpdateWrapper<FocusStageReview> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusStageReview::getId, review.getId())
            .eq(FocusStageReview::getTenantId, tenantId)
            .in(FocusStageReview::getStatus, FocusConstants.REVIEW_STATUS_PENDING,
                FocusConstants.REVIEW_STATUS_REVIEWING)
            .set(FocusStageReview::getStatus, FocusConstants.REVIEW_STATUS_VOID)
            .set(FocusStageReview::getRemark, reason == null ? null : StrUtil.subPre(reason, 200))
            .set(FocusStageReview::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("评量表状态已变化，请刷新后重试", 40904);
        }
        review.setStatus(FocusConstants.REVIEW_STATUS_VOID);
        review.setRemark(reason == null ? null : StrUtil.subPre(reason, 200));
        review.setUpdateTime(now);
        Map<String, Object> after = snapshot(review);
        after.put("reason", reason);
        audit(tenantId, "invalidate", review, before, after);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long revisePlan(Long id, FocusStageReviewReviseBo bo) {
        String tenantId = tenantId();
        FocusStageReview review = requireReviewWithAccess(tenantId, id);
        if (!FocusConstants.REVIEW_STATUS_CONFIRMED.equals(review.getStatus())) {
            throw new ServiceException("仅已确认的阶段评量可带入修订", 40904);
        }
        String reason = StrUtil.trimToNull(bo == null ? null : bo.getReason());
        if (reason == null) {
            reason = "阶段评量 " + review.getReviewNo() + " 调整建议带入修订";
        }
        reason = StrUtil.subPre(reason, 200);
        goalValidator.assertTextClean(reason);
        List<FocusStageReviewItem> items = stageReviewService.listItems(tenantId, review.getId());
        Map<Long, String> oldGoalNos = new HashMap<>();
        List<FocusIepGoal> oldGoals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getPlanId, review.getPlanId()));
        if (oldGoals != null) {
            for (FocusIepGoal goal : oldGoals) {
                oldGoalNos.put(goal.getId(), goal.getGoalNo());
            }
        }
        Map<String, String> suggestionByGoalNo = new HashMap<>();
        for (FocusStageReviewItem item : items) {
            String suggestion = StrUtil.trimToNull(item.getSuggestion());
            if (suggestion == null) {
                continue;
            }
            String goalNo = oldGoalNos.get(item.getGoalId());
            if (StrUtil.isBlank(goalNo)) {
                goalNo = goalNoFromSnapshot(item.getDataSnapshotJson());
            }
            if (StrUtil.isNotBlank(goalNo)) {
                suggestionByGoalNo.put(goalNo, suggestion);
            }
        }
        FocusPlanReviseBo reviseBo = new FocusPlanReviseBo();
        reviseBo.setReason(reason);
        Long newPlanId = planService.revise(review.getPlanId(), reviseBo);
        int applied = applySuggestions(tenantId, newPlanId, suggestionByGoalNo);
        Map<String, Object> before = snapshot(review);
        Map<String, Object> after = snapshot(review);
        after.put("oldPlanId", review.getPlanId());
        after.put("newPlanId", newPlanId);
        after.put("reason", reason);
        after.put("suggestionsApplied", applied);
        audit(tenantId, "revise", review, before, after);
        return newPlanId;
    }

    // ==================== 私有辅助 ====================

    private void assertStatus(FocusStageReview review, String expected, String message) {
        if (!expected.equals(review.getStatus())) {
            throw new ServiceException(message, 40904);
        }
    }

    private Map<String, Object> syncGoalStatuses(String tenantId, List<FocusStageReviewItem> items) {
        Map<String, Object> changes = new LinkedHashMap<>();
        Date now = new Date();
        for (FocusStageReviewItem item : items) {
            String goalStatus = StageReviewService.goalStatusOf(item.getAchieveLevel());
            if (goalStatus == null) {
                continue;
            }
            LambdaUpdateWrapper<FocusIepGoal> uw = Wrappers.lambdaUpdate();
            uw.eq(FocusIepGoal::getId, item.getGoalId())
                .eq(FocusIepGoal::getTenantId, tenantId)
                .set(FocusIepGoal::getStatus, goalStatus)
                .set(FocusIepGoal::getUpdateTime, now);
            int updated = goalMapper.update(null, uw);
            if (updated > 0) {
                changes.put(String.valueOf(item.getGoalId()), goalStatus);
            }
        }
        return changes;
    }

    private int applySuggestions(String tenantId, Long newPlanId, Map<String, String> suggestionByGoalNo) {
        if (suggestionByGoalNo.isEmpty()) {
            return 0;
        }
        List<FocusIepGoal> newGoals = goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
            .eq(FocusIepGoal::getTenantId, tenantId)
            .eq(FocusIepGoal::getPlanId, newPlanId));
        if (newGoals == null || newGoals.isEmpty()) {
            return 0;
        }
        int count = 0;
        Date now = new Date();
        for (FocusIepGoal goal : newGoals) {
            String suggestion = suggestionByGoalNo.get(goal.getGoalNo());
            if (suggestion == null) {
                continue;
            }
            String prefix = StrUtil.blankToDefault(StrUtil.trim(goal.getRemark()), "");
            String append = "评量建议：" + suggestion;
            String remark = prefix.isEmpty() ? append : prefix + "；" + append;
            remark = StrUtil.subPre(remark, 200);
            LambdaUpdateWrapper<FocusIepGoal> uw = Wrappers.lambdaUpdate();
            uw.eq(FocusIepGoal::getId, goal.getId())
                .eq(FocusIepGoal::getTenantId, tenantId)
                .set(FocusIepGoal::getRemark, remark)
                .set(FocusIepGoal::getUpdateTime, now);
            if (goalMapper.update(null, uw) > 0) {
                count++;
            }
        }
        return count;
    }

    private String goalNoFromSnapshot(String json) {
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.parseObj(json).getStr("goalNo");
        } catch (Exception e) {
            return null;
        }
    }

    private List<FocusStageReviewVo> convertList(String tenantId, List<FocusStageReview> records) {
        if (records == null || records.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> planIds = new HashSet<>();
        Set<Long> childIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        Set<Long> reviewIds = new HashSet<>();
        for (FocusStageReview r : records) {
            reviewIds.add(r.getId());
            if (r.getPlanId() != null) {
                planIds.add(r.getPlanId());
            }
            if (r.getChildId() != null) {
                childIds.add(r.getChildId());
            }
            if (r.getReviewerId() != null) {
                userIds.add(r.getReviewerId());
            }
            if (r.getAuditorId() != null) {
                userIds.add(r.getAuditorId());
            }
        }
        Map<Long, String> planNos = planNos(tenantId, planIds);
        Map<Long, ChildBrief> children = childBriefs(tenantId, childIds);
        Map<Long, String> users = userNames(userIds);
        Map<Long, int[]> stats = itemStats(tenantId, reviewIds);
        List<FocusStageReviewVo> vos = new ArrayList<>();
        for (FocusStageReview r : records) {
            FocusStageReviewVo vo = BeanUtil.copyProperties(r, FocusStageReviewVo.class);
            vo.setPlanNo(planNos.get(r.getPlanId()));
            ChildBrief child = r.getChildId() == null ? null : children.get(r.getChildId());
            if (child != null) {
                vo.setChildNo(child.childNo());
                vo.setChildName(child.name());
            }
            if (r.getReviewerId() != null) {
                vo.setReviewerName(users.get(r.getReviewerId()));
            }
            if (r.getAuditorId() != null) {
                vo.setAuditorName(users.get(r.getAuditorId()));
            }
            int[] st = stats.get(r.getId());
            vo.setItemCount(st == null ? 0 : st[0]);
            vo.setRatedCount(st == null ? 0 : st[1]);
            vos.add(vo);
        }
        return vos;
    }

    private FocusStageReviewItemVo toItemVo(FocusStageReviewItem item) {
        FocusStageReviewItemVo vo = BeanUtil.copyProperties(item, FocusStageReviewItemVo.class);
        JSONObject obj = null;
        if (StrUtil.isNotBlank(item.getDataSnapshotJson())) {
            try {
                obj = JSONUtil.parseObj(item.getDataSnapshotJson());
            } catch (Exception e) {
                log.warn("解析评量项训练快照失败 itemId={}", item.getId());
            }
        }
        if (obj != null) {
            vo.setGoalNo(obj.getStr("goalNo"));
            Map<String, Object> snapshot = new LinkedHashMap<>();
            for (String key : obj.keySet()) {
                snapshot.put(key, obj.get(key));
            }
            vo.setDataSnapshot(snapshot);
        }
        return vo;
    }

    private Map<Long, String> planNos(String tenantId, Set<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        String sql = "select id, plan_no from focus_iep_plan where tenant_id = ? and id in ("
            + placeholders(ids.size()) + ")";
        List<Object> params = new ArrayList<>();
        params.add(tenantId);
        params.addAll(ids);
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getLong("id"), rs.getString("plan_no"));
        }, params.toArray());
        return map;
    }

    private Map<Long, ChildBrief> childBriefs(String tenantId, Set<Long> ids) {
        Map<Long, ChildBrief> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        String sql = "select id, child_no, name from focus_child where tenant_id = ? and id in ("
            + placeholders(ids.size()) + ")";
        List<Object> params = new ArrayList<>();
        params.add(tenantId);
        params.addAll(ids);
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getLong("id"), new ChildBrief(rs.getString("child_no"), rs.getString("name")));
        }, params.toArray());
        return map;
    }

    private Map<Long, String> userNames(Set<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        String sql = "select user_id, nick_name from sys_user where user_id in (" + placeholders(ids.size()) + ")";
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getLong("user_id"), rs.getString("nick_name"));
        }, ids.toArray());
        return map;
    }

    private Map<Long, int[]> itemStats(String tenantId, Set<Long> reviewIds) {
        Map<Long, int[]> map = new HashMap<>();
        if (reviewIds.isEmpty()) {
            return map;
        }
        String sql = "select review_id, count(*) as item_count, "
            + "coalesce(sum(case when achieve_level is not null then 1 else 0 end), 0) as rated_count "
            + "from focus_stage_review_item where tenant_id = ? and review_id in ("
            + placeholders(reviewIds.size()) + ") group by review_id";
        List<Object> params = new ArrayList<>();
        params.add(tenantId);
        params.addAll(reviewIds);
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getLong("review_id"), new int[]{rs.getInt("item_count"), rs.getInt("rated_count")});
        }, params.toArray());
        return map;
    }

    private FocusStageReview requireReviewWithAccess(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("评量ID不能为空", 400);
        }
        FocusStageReview review = baseMapper.selectOne(Wrappers.<FocusStageReview>lambdaQuery()
            .eq(FocusStageReview::getTenantId, tenantId)
            .eq(FocusStageReview::getId, id));
        if (review == null) {
            throw new ServiceException("阶段评量不存在", 404);
        }
        assertChildAccess(tenantId, review.getChildId());
        return review;
    }

    private void assertChildAccess(String tenantId, Long childId) {
        FocusChild child = childId == null ? null : childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId));
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        scopeService.assertAccess(child);
    }

    private void auditPlanOpenReview(String tenantId, FocusIepPlan plan, String beforeStatus,
                                     FocusStageReview review) {
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("subAction", "open_review");
        before.put("status", beforeStatus);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("subAction", "open_review");
        after.put("status", plan.getStatus());
        after.put("reviewId", review.getId());
        after.put("reviewNo", review.getReviewNo());
        auditRecorder.record(tenantId, OBJ_TYPE_PLAN, "edit", OBJ_TYPE_PLAN, String.valueOf(plan.getId()),
            StrUtil.subPre(StrUtil.blankToDefault(plan.getPlanNo(), ""), 100),
            truncate(JSONUtil.toJsonStr(before)), truncate(JSONUtil.toJsonStr(after)), "1", null);
    }

    private Map<String, Object> snapshot(FocusStageReview r) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("reviewNo", r.getReviewNo());
        map.put("planId", r.getPlanId());
        map.put("planVersion", r.getPlanVersion());
        map.put("childId", r.getChildId());
        map.put("reviewDate", r.getReviewDate());
        map.put("reviewerId", r.getReviewerId());
        map.put("status", r.getStatus());
        map.put("overallRate", r.getOverallRate());
        map.put("comment", r.getComment());
        map.put("auditorId", r.getAuditorId());
        map.put("auditTime", r.getAuditTime());
        map.put("auditComment", r.getAuditComment());
        map.put("remark", r.getRemark());
        return map;
    }

    private Map<String, Object> itemMap(FocusStageReviewItem item) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("goalId", item.getGoalId());
        map.put("goalNo", goalNoFromSnapshot(item.getDataSnapshotJson()));
        map.put("goalDesc", item.getGoalDesc());
        map.put("achieveLevel", item.getAchieveLevel());
        map.put("basis", item.getBasis());
        map.put("suggestion", item.getSuggestion());
        return map;
    }

    private void audit(String tenantId, String action, FocusStageReview review,
                       Map<String, Object> before, Map<String, Object> after) {
        auditRecorder.record(tenantId, OBJ_TYPE, action, OBJ_TYPE, String.valueOf(review.getId()),
            StrUtil.subPre(StrUtil.blankToDefault(review.getReviewNo(), ""), 100),
            before == null ? null : truncate(JSONUtil.toJsonStr(before)),
            after == null ? null : truncate(JSONUtil.toJsonStr(after)), "1", null);
    }

    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private static String truncate(String json) {
        return json != null && json.length() > AUDIT_JSON_MAX ? json.substring(0, AUDIT_JSON_MAX) : json;
    }

    private static String placeholders(int n) {
        return String.join(",", Collections.nCopies(n, "?"));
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

    private record ChildBrief(String childNo, String name) {
    }
}
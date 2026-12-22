package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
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
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusAuditLog;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusLevel;
import org.dromara.focus.domain.FocusTrainingPlan;
import org.dromara.focus.domain.FocusTrainingSession;
import org.dromara.focus.domain.bo.FocusChildOfflineSessionBo;
import org.dromara.focus.domain.bo.FocusChildSessionSyncBo;
import org.dromara.focus.domain.bo.FocusSessionAbortBo;
import org.dromara.focus.domain.bo.FocusSessionCorrectBo;
import org.dromara.focus.domain.bo.FocusSessionFinishBo;
import org.dromara.focus.domain.bo.FocusSessionStartBo;
import org.dromara.focus.domain.event.TrainingSessionAbortedEvent;
import org.dromara.focus.domain.event.TrainingSessionCompletedEvent;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.service.GoalQuantifyValidator;
import org.dromara.focus.domain.vo.FocusChildTrainDetailVo;
import org.dromara.focus.domain.vo.FocusSessionCorrectionVo;
import org.dromara.focus.domain.vo.FocusSessionDimensionShareVo;
import org.dromara.focus.domain.vo.FocusSessionSummaryVo;
import org.dromara.focus.domain.vo.FocusSessionSyncResultVo;
import org.dromara.focus.domain.vo.FocusSessionVo;
import org.dromara.focus.mapper.FocusAuditLogMapper;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusLevelMapper;
import org.dromara.focus.mapper.FocusTrainingPlanMapper;
import org.dromara.focus.mapper.FocusTrainingSessionMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusTrainingSessionService;
import org.dromara.system.service.ISysConfigService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 训练场次聚合服务实现（TrainingSession，F6.1 / F6.3 / AC-14 / AC-20 / R13 / R14 / T18）。
 *
 * <ul>
 *   <li>状态机：0 进行中 → 1 完成 / 2 中止；完成与中止后核心指标不可修改；</li>
 *   <li>时长守护：单次默认上限 15 分钟（{@code focus.training.max.minutes}，最高不超过
 *       {@code focus.training.max.limit} 与硬上限 30 分钟），超出按上限记录并置 {@code duration_exceeded=1}；</li>
 *   <li>离线幂等：{@code (tenant_id, session_id)} 唯一，批量补传存在即忽略原值并返回 duplicated；</li>
 *   <li>更正留痕：不覆盖原 metrics_json，申请原因与更正指标写入 {@code focus_audit_log}
 *       （module=training / action=correct），详情 corrections 回显；</li>
 *   <li>儿童端严格 R18：只允许 {@code focus_child_member} 负责儿童，管理员未登记负责关系同样拒绝；</li>
 *   <li>完成（含离线完成）发布 TrainingSessionCompleted，首次触发计划 3→4（执行中）；中止发布
 *       TrainingSessionAborted，并写审计。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusTrainingSessionServiceImpl implements IFocusTrainingSessionService {

    private static final Set<String> SESSION_STATUSES = Set.of(FocusConstants.SESSION_STATUS_IN_PROGRESS,
        FocusConstants.SESSION_STATUS_FINISHED, FocusConstants.SESSION_STATUS_ABORTED);
    private static final Set<String> SESSION_SOURCES = Set.of(FocusConstants.SESSION_SOURCE_DEVICE,
        FocusConstants.SESSION_SOURCE_MANUAL);
    private static final Set<String> OFFLINE_FLAGS = Set.of(FocusConstants.OFFLINE_FLAG_NO,
        FocusConstants.OFFLINE_FLAG_YES);
    private static final Set<String> STARTABLE_PLAN_STATUSES = Set.of(FocusConstants.PLAN_STATUS_EFFECTIVE,
        FocusConstants.PLAN_STATUS_EXECUTING);
    private static final DateTimeFormatter TIME_IN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TIME_SHORT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int AUDIT_JSON_MAX = 2000;
    private static final int METRICS_JSON_MAX = 4000;
    private static final int SYNC_MAX_COUNT = 50;

    private final FocusTrainingSessionMapper sessionMapper;
    private final FocusTrainingPlanMapper trainingPlanMapper;
    private final FocusIepPlanMapper planMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusLevelMapper levelMapper;
    private final FocusChildMapper childMapper;
    private final FocusDimensionMapper dimensionMapper;
    private final FocusAuditLogMapper auditLogMapper;
    private final ChildScopeService scopeService;
    private final ConsentGuard consentGuard;
    private final GoalQuantifyValidator goalValidator;
    private final ISysConfigService sysConfigService;
    private final AuditRecorder auditRecorder;
    private final ApplicationEventPublisher eventPublisher;
    private final JdbcTemplate jdbcTemplate;

    @Value("${focus.demo-enabled:false}")
    private boolean demoEnabled;

    // ==================== 列表 / 详情 ====================

    @Override
    public TableDataInfo<FocusSessionVo> queryPageList(Long childId, Long planId, Long planItemId, String status,
                                                       String source, String offlineFlag, String from, String to,
                                                       String keyword, PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 20) : pageQuery;
        String tenantId = tenantId();
        String st = StrUtil.trimToNull(status);
        String src = StrUtil.trimToNull(source);
        String off = StrUtil.trimToNull(offlineFlag);
        if (st != null && !SESSION_STATUSES.contains(st)) {
            throw new ServiceException("场次状态不合法（0进行中 / 1完成 / 2中止）", 400);
        }
        if (src != null && !SESSION_SOURCES.contains(src)) {
            throw new ServiceException("场次来源不合法（1设备采集 / 2治疗师旁记）", 400);
        }
        if (off != null && !OFFLINE_FLAGS.contains(off)) {
            throw new ServiceException("离线标记不合法（0否 / 1是）", 400);
        }
        LocalDate fromDate = parseDateOnly(from, "开始日期");
        LocalDate toDate = parseDateOnly(to, "结束日期");
        assertDateRange(fromDate, toDate);

        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
        }
        if (childId != null && visible != null && !visible.contains(childId)) {
            return emptyPage(pq);
        }
        String kw = StrUtil.trimToNull(keyword);
        Date fromStart = fromDate == null ? null : startOfDay(fromDate);
        Date toEnd = toDate == null ? null : startOfNextDay(toDate);
        LambdaQueryWrapper<FocusTrainingSession> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(childId != null, FocusTrainingSession::getChildId, childId)
            .eq(planId != null, FocusTrainingSession::getPlanId, planId)
            .eq(planItemId != null, FocusTrainingSession::getPlanItemId, planItemId)
            .eq(st != null, FocusTrainingSession::getStatus, st)
            .eq(src != null, FocusTrainingSession::getSource, src)
            .eq(off != null, FocusTrainingSession::getOfflineFlag, off)
            .ge(fromDate != null, FocusTrainingSession::getStartTime, fromStart)
            .lt(toDate != null, FocusTrainingSession::getStartTime, toEnd)
            .and(kw != null, w -> w.like(FocusTrainingSession::getSessionId, kw)
                .or().like(FocusTrainingSession::getDeviceId, kw));
        if (childId == null && visible != null) {
            lqw.in(FocusTrainingSession::getChildId, visible);
        }
        lqw.orderByDesc(FocusTrainingSession::getStartTime).orderByDesc(FocusTrainingSession::getId);
        Page<FocusTrainingSession> page = sessionMapper.selectPage(pq.build(), lqw);
        Page<FocusSessionVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toVos(tenantId, page.getRecords(), false));
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusSessionVo queryDetail(Long id) {
        String tenantId = tenantId();
        FocusTrainingSession session = requireSession(tenantId, id);
        requireAccessibleChild(tenantId, session.getChildId(), false);
        return toVos(tenantId, List.of(session), true).get(0);
    }

    // ==================== 开始 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSessionVo startSession(FocusSessionStartBo bo) {
        return doStart(tenantId(), currentUserId(), bo, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSessionVo childStartSession(FocusSessionStartBo bo) {
        if (bo == null || StrUtil.isBlank(bo.getSessionId())) {
            throw new ServiceException("场次ID不能为空", 400);
        }
        if (StrUtil.isNotBlank(bo.getSource()) && !FocusConstants.SESSION_SOURCE_DEVICE.equals(bo.getSource())) {
            throw new ServiceException("儿童端场次来源只能为设备采集（1）", 400);
        }
        return doStart(tenantId(), currentUserId(), bo, true);
    }

    private FocusSessionVo doStart(String tenantId, Long userId, FocusSessionStartBo bo, boolean strictMember) {
        if (bo == null) {
            throw new ServiceException("场次信息不能为空", 400);
        }
        if (bo.getPlanItemId() == null) {
            throw new ServiceException("训练计划项不能为空", 400);
        }
        String sessionNo = normalizeSessionId(bo.getSessionId(), strictMember);
        FocusTrainingPlan item = loadPlanItem(tenantId, bo.getPlanItemId());
        if (item == null) {
            throw new ServiceException("训练计划项不存在", 404);
        }
        if (bo.getChildId() != null && !Objects.equals(bo.getChildId(), item.getChildId())) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("儿童与训练计划项不匹配");
        }
        // 先校验访问范围（严格负责关系 / 数据范围），再处理幂等返回，避免越权探测
        requireAccessibleChild(tenantId, item.getChildId(), strictMember);

        FocusTrainingSession existing = findBySessionId(tenantId, sessionNo);
        if (existing != null) {
            if (!Objects.equals(existing.getChildId(), item.getChildId())) {
                throw FocusErrorCode.SESSION_DATA_INVALID.exception("场次ID已被其他儿童占用");
            }
            if (existing.getPlanItemId() != null && !Objects.equals(existing.getPlanItemId(), item.getId())) {
                throw FocusErrorCode.SESSION_DATA_INVALID.exception("场次ID已存在且训练计划项不一致");
            }
            return toVos(tenantId, List.of(existing), true).get(0);
        }

        FocusChild child = requireOperableChild(tenantId, item.getChildId(), strictMember);
        FocusIepPlan plan = requireStartablePlan(tenantId, item);
        String source = StrUtil.trimToNull(bo.getSource());
        if (source == null) {
            source = strictMember ? FocusConstants.SESSION_SOURCE_DEVICE : FocusConstants.SESSION_SOURCE_MANUAL;
        } else if (!SESSION_SOURCES.contains(source)) {
            throw new ServiceException("场次来源不合法（1设备采集 / 2治疗师旁记）", 400);
        }

        Date now = truncateSecond(new Date());
        FocusTrainingSession session = new FocusTrainingSession();
        session.setTenantId(tenantId);
        session.setSessionId(sessionNo);
        session.setChildId(child.getId());
        session.setPlanId(plan.getId());
        session.setPlanItemId(item.getId());
        session.setGoalId(item.getGoalId() != null && item.getGoalId() > 0 ? item.getGoalId() : null);
        session.setLevelId(item.getLevelId());
        session.setStartTime(now);
        session.setDurationSec(0);
        session.setStatus(FocusConstants.SESSION_STATUS_IN_PROGRESS);
        session.setSource(source);
        session.setOperatorId(userId);
        session.setDeviceId(StrUtil.trimToNull(bo.getDeviceId()));
        session.setOfflineFlag(FocusConstants.OFFLINE_FLAG_NO);
        session.setDurationExceeded(FocusConstants.CHANGE_FLAG_NO);
        session.setDataSource(FocusConstants.DATA_SOURCE_REAL);
        session.setRemark(StrUtil.trimToNull(bo.getRemark()));
        sessionMapper.insert(session);

        markPlanItemInProgress(tenantId, item, now);
        Map<String, Object> after = sessionSnapshot(session);
        after.put("childName", child.getName());
        audit(tenantId, "start", session, null, after);

        log.info("训练场次开始 tenantId={} sessionId={} childId={} planId={} planItemId={} strict={}",
            tenantId, sessionNo, child.getId(), plan.getId(), item.getId(), strictMember);
        return toVos(tenantId, List.of(session), true).get(0);
    }

    // ==================== 完成 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSessionVo finishSession(Long id, FocusSessionFinishBo bo) {
        String tenantId = tenantId();
        FocusTrainingSession session = requireSession(tenantId, id);
        requireOperableChild(tenantId, session.getChildId(), false);
        return doFinish(tenantId, session, bo, "finish");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSessionVo childFinishSession(String sessionId, FocusSessionFinishBo bo) {
        String tenantId = tenantId();
        FocusTrainingSession session = requireSessionByNo(tenantId, sessionId);
        requireOperableChild(tenantId, session.getChildId(), true);
        return doFinish(tenantId, session, bo, "finish");
    }

    private FocusSessionVo doFinish(String tenantId, FocusTrainingSession session, FocusSessionFinishBo bo, String trigger) {
        if (!FocusConstants.SESSION_STATUS_IN_PROGRESS.equals(session.getStatus())) {
            throw new ServiceException("仅进行中的训练场次可完成", 40904);
        }
        FocusSessionFinishBo req = bo == null ? new FocusSessionFinishBo() : bo;
        Date now = new Date();
        Date endTime = req.getEndTime() == null ? truncateSecond(now) : parseTimeOptional(req.getEndTime());
        if (endTime == null) {
            endTime = truncateSecond(now);
        }
        if (endTime.before(session.getStartTime())) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("结束时间不能早于开始时间");
        }
        String metricsJson = validateMetrics(req.getMetrics());
        DurationResult dr = capDuration(session.getStartTime(), endTime);
        String remark = req.getRemark() == null ? session.getRemark() : StrUtil.trimToNull(req.getRemark());

        Map<String, Object> before = sessionSnapshot(session);
        LambdaUpdateWrapper<FocusTrainingSession> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusTrainingSession::getId, session.getId())
            .eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(FocusTrainingSession::getStatus, FocusConstants.SESSION_STATUS_IN_PROGRESS)
            .set(FocusTrainingSession::getStatus, FocusConstants.SESSION_STATUS_FINISHED)
            .set(FocusTrainingSession::getEndTime, endTime)
            .set(FocusTrainingSession::getDurationSec, dr.durationSec())
            .set(FocusTrainingSession::getDurationExceeded, dr.exceeded() ? "1" : "0")
            .set(FocusTrainingSession::getMetricsJson, metricsJson)
            .set(FocusTrainingSession::getRemark, remark)
            .set(FocusTrainingSession::getUpdateBy, currentUserId())
            .set(FocusTrainingSession::getUpdateTime, now);
        int rows = sessionMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("场次状态已变化，请刷新后重试", 40904);
        }
        session.setStatus(FocusConstants.SESSION_STATUS_FINISHED);
        session.setEndTime(endTime);
        session.setDurationSec(dr.durationSec());
        session.setDurationExceeded(dr.exceeded() ? "1" : "0");
        session.setMetricsJson(metricsJson);
        session.setRemark(remark);
        session.setUpdateTime(now);
        audit(tenantId, "finish", session, before, sessionSnapshot(session));
        eventPublisher.publishEvent(new TrainingSessionCompletedEvent(tenantId, session.getId(), session.getSessionId(),
            session.getChildId(), session.getPlanId(), session.getPlanItemId(), dr.durationSec(), trigger));
        return toVos(tenantId, List.of(session), true).get(0);
    }

    // ==================== 中止 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSessionVo abortSession(Long id, FocusSessionAbortBo bo) {
        String tenantId = tenantId();
        FocusTrainingSession session = requireSession(tenantId, id);
        requireAccessibleChild(tenantId, session.getChildId(), false);
        return doAbort(tenantId, session, bo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSessionVo childAbortSession(String sessionId, FocusSessionAbortBo bo) {
        String tenantId = tenantId();
        FocusTrainingSession session = requireSessionByNo(tenantId, sessionId);
        requireAccessibleChild(tenantId, session.getChildId(), true);
        return doAbort(tenantId, session, bo);
    }

    private FocusSessionVo doAbort(String tenantId, FocusTrainingSession session, FocusSessionAbortBo bo) {
        if (!FocusConstants.SESSION_STATUS_IN_PROGRESS.equals(session.getStatus())) {
            throw new ServiceException("仅进行中的训练场次可中止", 40904);
        }
        String reason = StrUtil.trimToNull(bo == null ? null : bo.getReason());
        if (reason == null) {
            throw new ServiceException("中止原因不能为空", 400);
        }
        if (reason.length() > 200) {
            throw new ServiceException("中止原因不能超过 200 字", 400);
        }
        goalValidator.assertTextClean(reason);
        Date now = new Date();
        Date endTime = bo.getEndTime() == null ? truncateSecond(now) : parseTimeOptional(bo.getEndTime());
        if (endTime == null) {
            endTime = truncateSecond(now);
        }
        if (endTime.before(session.getStartTime())) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("结束时间不能早于开始时间");
        }
        DurationResult dr = capDuration(session.getStartTime(), endTime);

        Map<String, Object> before = sessionSnapshot(session);
        LambdaUpdateWrapper<FocusTrainingSession> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusTrainingSession::getId, session.getId())
            .eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(FocusTrainingSession::getStatus, FocusConstants.SESSION_STATUS_IN_PROGRESS)
            .set(FocusTrainingSession::getStatus, FocusConstants.SESSION_STATUS_ABORTED)
            .set(FocusTrainingSession::getEndTime, endTime)
            .set(FocusTrainingSession::getDurationSec, dr.durationSec())
            .set(FocusTrainingSession::getDurationExceeded, dr.exceeded() ? "1" : "0")
            .set(FocusTrainingSession::getAbortReason, reason)
            .set(FocusTrainingSession::getUpdateBy, currentUserId())
            .set(FocusTrainingSession::getUpdateTime, now);
        int rows = sessionMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("场次状态已变化，请刷新后重试", 40904);
        }
        session.setStatus(FocusConstants.SESSION_STATUS_ABORTED);
        session.setEndTime(endTime);
        session.setDurationSec(dr.durationSec());
        session.setDurationExceeded(dr.exceeded() ? "1" : "0");
        session.setAbortReason(reason);
        session.setUpdateTime(now);
        audit(tenantId, "abort", session, before, sessionSnapshot(session));
        eventPublisher.publishEvent(new TrainingSessionAbortedEvent(tenantId, session.getId(), session.getSessionId(),
            session.getChildId(), session.getPlanId(), reason, dr.durationSec()));
        return toVos(tenantId, List.of(session), true).get(0);
    }

    // ==================== 更正申请（留痕，不覆盖原值） ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSessionVo correctSession(Long id, FocusSessionCorrectBo bo) {
        String tenantId = tenantId();
        Long userId = currentUserId();
        FocusTrainingSession session = requireSession(tenantId, id);
        requireAccessibleChild(tenantId, session.getChildId(), false);
        if (FocusConstants.SESSION_STATUS_IN_PROGRESS.equals(session.getStatus())) {
            throw new ServiceException("进行中的训练场次不可更正，请先完成或中止", 40904);
        }
        String reason = StrUtil.trimToNull(bo == null ? null : bo.getReason());
        if (reason == null) {
            throw new ServiceException("更正原因不能为空", 400);
        }
        if (reason.length() > 200) {
            throw new ServiceException("更正原因不能超过 200 字", 400);
        }
        goalValidator.assertTextClean(reason);
        if (bo.getCorrectedMetrics() == null || bo.getCorrectedMetrics().isEmpty()) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("更正后的指标不能为空");
        }
        String correctedJson = validateMetrics(bo.getCorrectedMetrics());
        Map<String, Object> before = sessionSnapshot(session);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("reason", reason);
        after.put("correctedMetrics", parseMetrics(correctedJson));
        after.put("mode", "proposal_only");
        after.put("operatorId", userId);
        after.put("operatorName", operatorName(tenantId, userId));

        // 更正留痕是唯一持久化，直接插入审计日志并参与事务，避免写入器吞异常导致无留痕
        FocusAuditLog entry = new FocusAuditLog();
        entry.setTenantId(tenantId);
        entry.setUserId(userId);
        entry.setUserName(operatorName(tenantId, userId));
        entry.setModule("training");
        entry.setAction("correct");
        entry.setObjType("session");
        entry.setObjId(String.valueOf(session.getId()));
        entry.setObjName(session.getSessionId());
        entry.setBeforeJson(truncateJson(JSONUtil.toJsonStr(before)));
        entry.setAfterJson(truncateJson(JSONUtil.toJsonStr(after)));
        entry.setResult("1");
        Date now = new Date();
        entry.setOpTime(now);
        entry.setCreateBy(userId);
        entry.setCreateTime(now);
        auditLogMapper.insert(entry);
        return toVos(tenantId, List.of(session), true).get(0);
    }

    // ==================== 汇总 ====================

    @Override
    public FocusSessionSummaryVo summary(Long childId, String from, String to) {
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusChild child = requireAccessibleChild(tenantId, childId, false);
        LocalDate fromDate = parseDateOnly(from, "开始日期");
        LocalDate toDate = parseDateOnly(to, "结束日期");
        assertDateRange(fromDate, toDate);

        Date fromStart = fromDate == null ? null : startOfDay(fromDate);
        Date toEnd = toDate == null ? null : startOfNextDay(toDate);
        List<FocusTrainingSession> sessions = sessionMapper.selectList(Wrappers.<FocusTrainingSession>lambdaQuery()
            .eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(FocusTrainingSession::getChildId, childId)
            .eq(FocusTrainingSession::getStatus, FocusConstants.SESSION_STATUS_FINISHED)
            .ge(fromDate != null, FocusTrainingSession::getStartTime, fromStart)
            .lt(toDate != null, FocusTrainingSession::getStartTime, toEnd)
            .orderByAsc(FocusTrainingSession::getStartTime)
            .orderByAsc(FocusTrainingSession::getId));

        long totalSec = 0L;
        for (FocusTrainingSession s : sessions) {
            totalSec += s.getDurationSec() == null ? 0L : s.getDurationSec();
        }
        FocusSessionSummaryVo vo = new FocusSessionSummaryVo();
        vo.setChildId(child.getId());
        vo.setChildNo(child.getChildNo());
        vo.setChildName(child.getName());
        vo.setFrom(fromDate);
        vo.setTo(toDate);
        vo.setSessionCount(sessions.size());
        vo.setTotalDurationSec(totalSec);
        vo.setTotalMinutes(totalSec / 60);

        vo.setDimensionShares(buildDimensionShares(tenantId, sessions, totalSec));

        // 出勤率：到场+迟到 / 已点名（1到场 2迟到 3请假 4缺勤）
        StringBuilder attSql = new StringBuilder("select attendance from focus_schedule where tenant_id = ? "
            + "and child_id = ? and del_flag = '0'");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.add(childId);
        if (fromDate != null) {
            attSql.append(" and plan_date >= ?");
            args.add(fromDate);
        }
        if (toDate != null) {
            attSql.append(" and plan_date <= ?");
            args.add(toDate);
        }
        List<String> attendanceList = jdbcTemplate.queryForList(attSql.toString(), String.class, args.toArray());
        int checked = 0;
        int attended = 0;
        for (String att : attendanceList) {
            if (FocusConstants.ATTENDANCE_PRESENT.equals(att) || FocusConstants.ATTENDANCE_LATE.equals(att)) {
                checked++;
                attended++;
            } else if (FocusConstants.ATTENDANCE_LEAVE.equals(att) || FocusConstants.ATTENDANCE_ABSENT.equals(att)) {
                checked++;
            }
        }
        vo.setScheduleCount(attendanceList.size());
        vo.setCheckedCount(checked);
        vo.setAttendedCount(attended);
        vo.setAttendanceRate(checked == 0 ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP)
            : BigDecimal.valueOf(attended).divide(BigDecimal.valueOf(checked), 4, RoundingMode.HALF_UP));
        return vo;
    }

    private List<FocusSessionDimensionShareVo> buildDimensionShares(String tenantId,
                                                                    List<FocusTrainingSession> sessions,
                                                                    long totalSec) {
        if (sessions.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> goalIds = sessions.stream().map(FocusTrainingSession::getGoalId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, FocusIepGoal> goals = new HashMap<>();
        if (!goalIds.isEmpty()) {
            for (FocusIepGoal g : goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
                .eq(FocusIepGoal::getTenantId, tenantId).in(FocusIepGoal::getId, goalIds))) {
                goals.put(g.getId(), g);
            }
        }
        Set<Long> levelIds = sessions.stream().map(FocusTrainingSession::getLevelId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, FocusLevel> levels = new HashMap<>();
        if (!levelIds.isEmpty()) {
            for (FocusLevel l : levelMapper.selectList(Wrappers.<FocusLevel>lambdaQuery()
                .eq(FocusLevel::getTenantId, tenantId).in(FocusLevel::getId, levelIds))) {
                levels.put(l.getId(), l);
            }
        }
        Map<String, String> dimNames = new HashMap<>();
        for (FocusDimension d : dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId))) {
            dimNames.putIfAbsent(d.getDimensionCode(), d.getDimensionName());
        }

        Map<String, Accumulator> acc = new LinkedHashMap<>();
        for (FocusTrainingSession s : sessions) {
            String code = null;
            FocusIepGoal goal = s.getGoalId() == null ? null : goals.get(s.getGoalId());
            if (goal != null && StrUtil.isNotBlank(goal.getDimensionCode())) {
                code = goal.getDimensionCode().trim();
            }
            if (StrUtil.isBlank(code)) {
                FocusLevel level = s.getLevelId() == null ? null : levels.get(s.getLevelId());
                if (level != null && StrUtil.isNotBlank(level.getDimensions())) {
                    for (String token : level.getDimensions().split("[,，\\s]+")) {
                        if (StrUtil.isNotBlank(token)) {
                            code = token.trim();
                            break;
                        }
                    }
                }
            }
            if (StrUtil.isBlank(code)) {
                code = "UNCLASSIFIED";
            }
            Accumulator a = acc.computeIfAbsent(code, Accumulator::new);
            a.count++;
            a.durationSec += s.getDurationSec() == null ? 0L : s.getDurationSec();
        }
        List<FocusSessionDimensionShareVo> shares = new ArrayList<>();
        for (Accumulator a : acc.values()) {
            FocusSessionDimensionShareVo item = new FocusSessionDimensionShareVo();
            item.setDimensionCode(a.code);
            item.setDimensionName("UNCLASSIFIED".equals(a.code) ? "未分类"
                : StrUtil.blankToDefault(dimNames.get(a.code), a.code));
            item.setSessionCount(a.count);
            item.setDurationSec(a.durationSec);
            item.setDurationMinutes(a.durationSec / 60);
            item.setRatio(totalSec <= 0 ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(a.durationSec).divide(BigDecimal.valueOf(totalSec), 4, RoundingMode.HALF_UP));
            shares.add(item);
        }
        shares.sort((x, y) -> {
            int cmp = Long.compare(y.getDurationSec() == null ? 0L : y.getDurationSec(),
                x.getDurationSec() == null ? 0L : x.getDurationSec());
            return cmp != 0 ? cmp : x.getDimensionCode().compareTo(y.getDimensionCode());
        });
        return shares;
    }

    // ==================== 儿童端训练准备页 ====================

    @Override
    public FocusChildTrainDetailVo childTrainDetail(Long planItemId) {
        if (planItemId == null) {
            throw new ServiceException("训练计划项ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusTrainingPlan item = loadPlanItem(tenantId, planItemId);
        if (item == null) {
            throw new ServiceException("训练计划项不存在", 404);
        }
        FocusChild child = requireOperableChild(tenantId, item.getChildId(), true);
        FocusIepPlan plan = requireStartablePlan(tenantId, item);
        FocusLevel level = levelMapper.selectOne(Wrappers.<FocusLevel>lambdaQuery()
            .eq(FocusLevel::getTenantId, tenantId).eq(FocusLevel::getId, item.getLevelId()));
        String goalDesc = null;
        if (item.getGoalId() != null && item.getGoalId() > 0) {
            FocusIepGoal goal = goalMapper.selectOne(Wrappers.<FocusIepGoal>lambdaQuery()
                .eq(FocusIepGoal::getTenantId, tenantId).eq(FocusIepGoal::getId, item.getGoalId()));
            goalDesc = goal == null ? null : goal.getGoalDesc();
        }
        int maxMinutes = effectiveMaxMinutes();
        FocusChildTrainDetailVo vo = new FocusChildTrainDetailVo();
        vo.setPlanItemId(item.getId());
        vo.setPlanId(plan.getId());
        vo.setPlanNo(plan.getPlanNo());
        vo.setPlanVersion(plan.getVersionNo());
        vo.setChildId(child.getId());
        vo.setChildName(child.getName());
        vo.setGoalId(item.getGoalId() != null && item.getGoalId() > 0 ? item.getGoalId() : null);
        vo.setGoalDesc(goalDesc);
        vo.setActivityDesc(item.getActivityDesc());
        vo.setLevelId(level.getId());
        vo.setLevelCode(level.getLevelCode());
        vo.setLevelName(level.getLevelName());
        vo.setLevelDimensions(level.getDimensions());
        vo.setDifficulty(level.getDifficulty());
        vo.setPlayDesc(level.getPlayDesc());
        vo.setGameType(level.getGameType());
        try {
            List<Map<String, Object>> toolRows = jdbcTemplate.queryForList(
                "select t.tool_name, s.subject_name from focus_train_tool t "
                    + "left join focus_subject s on s.tenant_id = t.tenant_id and s.subject_code = t.subject_code "
                    + "where t.tenant_id = ? and t.tool_code = ? and t.del_flag = '0' limit 1",
                tenantId, level.getGameType());
            if (!toolRows.isEmpty()) {
                vo.setToolName((String) toolRows.get(0).get("tool_name"));
                vo.setSubjectName((String) toolRows.get(0).get("subject_name"));
            }
        } catch (Exception e) {
            // 工具库未初始化时保持为空，由前端按工具编码展示默认名称
        }
        vo.setAssetVersion(level.getAssetVersion());
        vo.setLevelDurationSec(level.getDurationSec());
        vo.setMinutes(item.getMinutes());
        vo.setMaxMinutes(maxMinutes);
        vo.setAdultCompanionRequired(true);
        vo.setAdultCompanionNotice("本训练需成人陪同，单次训练上限 " + maxMinutes + " 分钟，到时请提示儿童结束");
        return vo;
    }

    // ==================== 离线补传 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<FocusSessionSyncResultVo> syncOfflineSessions(FocusChildSessionSyncBo bo) {
        if (bo == null || CollUtil.isEmpty(bo.getSessions())) {
            throw new ServiceException("补传场次不能为空", 400);
        }
        if (bo.getSessions().size() > SYNC_MAX_COUNT) {
            throw new ServiceException("单次最多补传 " + SYNC_MAX_COUNT + " 条场次", 400);
        }
        String tenantId = tenantId();
        Long userId = currentUserId();
        List<FocusSessionSyncResultVo> results = new ArrayList<>();
        for (FocusChildOfflineSessionBo item : bo.getSessions()) {
            results.add(syncOne(tenantId, userId, item));
        }
        return results;
    }

    private FocusSessionSyncResultVo syncOne(String tenantId, Long userId, FocusChildOfflineSessionBo bo) {
        if (bo == null) {
            throw new ServiceException("补传场次不能为空", 400);
        }
        if (bo.getChildId() == null || bo.getPlanItemId() == null) {
            throw new ServiceException("儿童ID与训练计划项ID不能为空", 400);
        }
        String sessionNo = normalizeSessionId(bo.getSessionId(), true);
        FocusTrainingPlan planItem = loadPlanItem(tenantId, bo.getPlanItemId());
        if (planItem == null) {
            throw new ServiceException("训练计划项不存在", 404);
        }
        if (!Objects.equals(planItem.getChildId(), bo.getChildId())) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("儿童与训练计划项不匹配");
        }
        // R18 严格负责关系优先校验
        requireAccessibleChild(tenantId, bo.getChildId(), true);

        FocusTrainingSession existing = findBySessionId(tenantId, sessionNo);
        if (existing != null) {
            if (!Objects.equals(existing.getChildId(), bo.getChildId())) {
                throw FocusErrorCode.SESSION_DATA_INVALID.exception("场次ID已被其他儿童占用");
            }
            // R14：存在即成功，保留最早记录，不覆盖任何字段
            return syncResult(sessionNo, "duplicated", existing.getId(), existing.getStatus());
        }

        requireOperableChild(tenantId, bo.getChildId(), true);
        Date startTime = parseRequiredTime(bo.getStartTime(), "开始时间");
        Date endTime = parseRequiredTime(bo.getEndTime(), "结束时间");
        if (endTime.before(startTime)) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("结束时间不能早于开始时间");
        }
        String status = StrUtil.trimToNull(bo.getStatus());
        if (!FocusConstants.SESSION_STATUS_FINISHED.equals(status)
            && !FocusConstants.SESSION_STATUS_ABORTED.equals(status)) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("离线场次状态仅支持完成或中止");
        }
        String source = StrUtil.trimToNull(bo.getSource());
        if (source == null) {
            source = FocusConstants.SESSION_SOURCE_DEVICE;
        } else if (!SESSION_SOURCES.contains(source)) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("场次来源不合法");
        }
        String dataSource = StrUtil.trimToNull(bo.getDataSource());
        if (dataSource == null) {
            dataSource = FocusConstants.DATA_SOURCE_REAL;
        }
        if (!FocusConstants.DATA_SOURCE_REAL.equals(dataSource)
            && !FocusConstants.DATA_SOURCE_MANUAL.equals(dataSource)
            && !FocusConstants.DATA_SOURCE_DEMO.equals(dataSource)) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("数据来源不合法");
        }
        if (FocusConstants.DATA_SOURCE_DEMO.equals(dataSource) && !demoEnabled) {
            throw FocusErrorCode.DEMO_DATA_FORBIDDEN.exception();
        }
        String metricsJson = validateMetrics(bo.getMetrics());
        String abortReason = null;
        if (FocusConstants.SESSION_STATUS_ABORTED.equals(status)) {
            abortReason = StrUtil.trimToNull(bo.getAbortReason());
            if (abortReason == null) {
                throw FocusErrorCode.SESSION_DATA_INVALID.exception("中止场次必须填写中止原因");
            }
            if (abortReason.length() > 200) {
                throw new ServiceException("中止原因不能超过 200 字", 400);
            }
            goalValidator.assertTextClean(abortReason);
        }
        String remark = StrUtil.trimToNull(bo.getRemark());
        if (remark != null && remark.length() > 200) {
            throw new ServiceException("备注不能超过 200 字", 400);
        }

        FocusIepPlan plan = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getId, planItem.getPlanId())
            .eq(FocusIepPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (plan == null || !Objects.equals(plan.getChildId(), bo.getChildId())) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("训练计划项所属计划与儿童不匹配");
        }
        Long goalId = bo.getGoalId();
        if (goalId == null) {
            goalId = planItem.getGoalId() != null && planItem.getGoalId() > 0 ? planItem.getGoalId() : null;
        } else if (goalId <= 0) {
            goalId = null;
        }
        if (goalId != null) {
            FocusIepGoal goal = goalMapper.selectOne(Wrappers.<FocusIepGoal>lambdaQuery()
                .eq(FocusIepGoal::getTenantId, tenantId).eq(FocusIepGoal::getId, goalId));
            if (goal == null || !Objects.equals(goal.getPlanId(), planItem.getPlanId())) {
                throw FocusErrorCode.SESSION_DATA_INVALID.exception("目标不属于该训练计划");
            }
        }
        Long levelId = bo.getLevelId() == null ? planItem.getLevelId() : bo.getLevelId();
        FocusLevel level = levelId == null ? null : levelMapper.selectOne(Wrappers.<FocusLevel>lambdaQuery()
            .eq(FocusLevel::getTenantId, tenantId).eq(FocusLevel::getId, levelId));
        if (level == null) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("关卡不存在");
        }
        DurationResult dr = capDuration(startTime, endTime);

        FocusTrainingSession session = new FocusTrainingSession();
        session.setTenantId(tenantId);
        session.setSessionId(sessionNo);
        session.setChildId(bo.getChildId());
        session.setPlanId(planItem.getPlanId());
        session.setPlanItemId(planItem.getId());
        session.setGoalId(goalId);
        session.setLevelId(levelId);
        session.setStartTime(startTime);
        session.setEndTime(endTime);
        session.setDurationSec(dr.durationSec());
        session.setStatus(status);
        session.setMetricsJson(metricsJson);
        session.setSource(source);
        session.setOperatorId(userId);
        session.setDeviceId(StrUtil.trimToNull(bo.getDeviceId()));
        session.setOfflineFlag(FocusConstants.OFFLINE_FLAG_YES);
        session.setAbortReason(abortReason);
        session.setDurationExceeded(dr.exceeded() ? "1" : "0");
        session.setDataSource(dataSource);
        session.setRemark(remark);
        sessionMapper.insert(session);

        markPlanItemInProgress(tenantId, planItem, endTime);
        audit(tenantId, "sync", session, null, sessionSnapshot(session));
        if (FocusConstants.SESSION_STATUS_FINISHED.equals(status)) {
            eventPublisher.publishEvent(new TrainingSessionCompletedEvent(tenantId, session.getId(), sessionNo,
                session.getChildId(), session.getPlanId(), session.getPlanItemId(), dr.durationSec(), "sync"));
        } else {
            eventPublisher.publishEvent(new TrainingSessionAbortedEvent(tenantId, session.getId(), sessionNo,
                session.getChildId(), session.getPlanId(), abortReason, dr.durationSec()));
        }
        log.info("离线训练场次补传 tenantId={} sessionId={} childId={} status={} durationSec={}",
            tenantId, sessionNo, session.getChildId(), status, dr.durationSec());
        return syncResult(sessionNo, "created", session.getId(), status);
    }

    private FocusSessionSyncResultVo syncResult(String sessionId, String result, Long id, String status) {
        FocusSessionSyncResultVo vo = new FocusSessionSyncResultVo();
        vo.setSessionId(sessionId);
        vo.setResult(result);
        vo.setId(id);
        vo.setStatus(status);
        return vo;
    }

    // ==================== 校验与辅助 ====================

    private FocusTrainingSession requireSession(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("场次ID不能为空", 400);
        }
        FocusTrainingSession session = sessionMapper.selectOne(Wrappers.<FocusTrainingSession>lambdaQuery()
            .eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(FocusTrainingSession::getId, id));
        if (session == null) {
            throw new ServiceException("训练场次不存在", 404);
        }
        return session;
    }

    private FocusTrainingSession requireSessionByNo(String tenantId, String sessionId) {
        String no = StrUtil.trimToNull(sessionId);
        if (no == null) {
            throw new ServiceException("场次ID不能为空", 400);
        }
        FocusTrainingSession session = findBySessionId(tenantId, no);
        if (session == null) {
            throw new ServiceException("训练场次不存在", 404);
        }
        return session;
    }

    private FocusTrainingSession findBySessionId(String tenantId, String sessionId) {
        return sessionMapper.selectOne(Wrappers.<FocusTrainingSession>lambdaQuery()
            .eq(FocusTrainingSession::getTenantId, tenantId)
            .eq(FocusTrainingSession::getSessionId, sessionId)
            .last("limit 1"));
    }

    private FocusTrainingPlan loadPlanItem(String tenantId, Long planItemId) {
        return trainingPlanMapper.selectOne(Wrappers.<FocusTrainingPlan>lambdaQuery()
            .eq(FocusTrainingPlan::getTenantId, tenantId)
            .eq(FocusTrainingPlan::getId, planItemId)
            .eq(FocusTrainingPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
    }

    /**
     * 校验儿童数据范围：管理端按角色范围，儿童端严格只允许 focus_child_member 负责儿童（管理员未登记也拒绝）。
     */
    private FocusChild requireAccessibleChild(String tenantId, Long childId, boolean strictMember) {
        FocusChild child = childId == null ? null : childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId)
            .eq(FocusChild::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        if (strictMember) {
            Integer count = jdbcTemplate.queryForObject(
                "select count(*) from focus_child_member where tenant_id = ? and child_id = ? and user_id = ? "
                    + "and del_flag = '0'", Integer.class, tenantId, childId, currentUserId());
            if (count == null || count == 0) {
                scopeService.recordDenied(childId, "40303 儿童端仅可访问当前操作人负责儿童");
                throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
            }
        } else {
            scopeService.assertAccess(child);
        }
        return child;
    }

    private FocusChild requireOperableChild(String tenantId, Long childId, boolean strictMember) {
        FocusChild child = requireAccessibleChild(tenantId, childId, strictMember);
        if (!"1".equals(child.getStatus())) {
            throw new ServiceException("仅「在训」儿童可执行训练", 40904);
        }
        consentGuard.check(child.getId(), FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);
        return child;
    }

    private FocusIepPlan requireStartablePlan(String tenantId, FocusTrainingPlan item) {
        if (!FocusConstants.TRAINING_PLAN_STATUS_ACTIVE.equals(item.getStatus())) {
            throw new ServiceException("训练计划项未生效，暂不可训练", 40904);
        }
        if (FocusConstants.CHANGE_FLAG_YES.equals(item.getChangeFlag())) {
            throw new ServiceException("训练计划项目标变更待确认，暂不可训练", 40904);
        }
        FocusIepPlan plan = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getId, item.getPlanId())
            .eq(FocusIepPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (plan == null) {
            throw new ServiceException("训练计划项所属计划不存在", 40904);
        }
        if (!"1".equals(plan.getIsCurrent()) || !STARTABLE_PLAN_STATUSES.contains(plan.getStatus())) {
            throw new ServiceException("仅当前版本且已生效/执行中的计划可训练", 40904);
        }
        FocusLevel level = item.getLevelId() == null ? null : levelMapper.selectOne(Wrappers.<FocusLevel>lambdaQuery()
            .eq(FocusLevel::getTenantId, tenantId)
            .eq(FocusLevel::getId, item.getLevelId())
            .eq(FocusLevel::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (level == null || !FocusConstants.LEVEL_STATUS_ON.equals(level.getStatus())) {
            throw new ServiceException("训练关卡不存在或已下架，暂不可训练", 40904);
        }
        return plan;
    }

    private void markPlanItemInProgress(String tenantId, FocusTrainingPlan item, Date now) {
        if (!FocusConstants.EXEC_STATUS_NOT_STARTED.equals(item.getExecStatus())) {
            return;
        }
        int rows = trainingPlanMapper.update(null, Wrappers.<FocusTrainingPlan>lambdaUpdate()
            .eq(FocusTrainingPlan::getId, item.getId())
            .eq(FocusTrainingPlan::getTenantId, tenantId)
            .eq(FocusTrainingPlan::getExecStatus, FocusConstants.EXEC_STATUS_NOT_STARTED)
            .set(FocusTrainingPlan::getExecStatus, FocusConstants.EXEC_STATUS_IN_PROGRESS)
            .set(FocusTrainingPlan::getUpdateTime, now));
        if (rows > 0) {
            item.setExecStatus(FocusConstants.EXEC_STATUS_IN_PROGRESS);
        }
    }

    private String normalizeSessionId(String raw, boolean required) {
        String no = StrUtil.trimToNull(raw);
        if (no == null) {
            if (required) {
                throw new ServiceException("场次ID不能为空", 400);
            }
            return UUID.randomUUID().toString();
        }
        if (no.length() > 64) {
            throw new ServiceException("场次ID不能超过 64 字符", 400);
        }
        if (!no.matches("^[A-Za-z0-9._:-]+$")) {
            throw new ServiceException("场次ID不合法", 400);
        }
        return no;
    }

    private Date parseRequiredTime(String raw, String field) {
        Date d = parseTimeOptional(raw);
        if (d == null) {
            throw new ServiceException(field + "不能为空", 400);
        }
        return d;
    }

    private Date parseTimeOptional(String raw) {
        String text = StrUtil.trimToNull(raw);
        if (text == null) {
            return null;
        }
        try {
            LocalDateTime ldt;
            if (text.contains("T")) {
                ldt = LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } else if (text.length() <= 16) {
                ldt = LocalDateTime.parse(text, TIME_SHORT);
            } else {
                ldt = LocalDateTime.parse(text, TIME_IN);
            }
            return Date.from(ldt.truncatedTo(ChronoUnit.SECONDS).atZone(ZoneId.systemDefault()).toInstant());
        } catch (DateTimeParseException e) {
            throw new ServiceException("时间格式不合法（yyyy-MM-dd HH:mm:ss）", 400);
        }
    }

    private Date truncateSecond(Date date) {
        if (date == null) {
            return null;
        }
        return new Date((date.getTime() / 1000L) * 1000L);
    }

    private LocalDate parseDateOnly(String raw, String field) {
        String text = StrUtil.trimToNull(raw);
        if (text == null) {
            return null;
        }
        try {
            return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            throw new ServiceException(field + "格式不合法（yyyy-MM-dd）", 400);
        }
    }

    private void assertDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("开始日期不能晚于结束日期");
        }
    }

    private Date startOfDay(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private Date startOfNextDay(LocalDate date) {
        return Date.from(date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private DurationResult capDuration(Date start, Date end) {
        long rawSec = Math.max(0L, (end.getTime() - start.getTime()) / 1000L);
        int capSec = effectiveMaxMinutes() * 60;
        int duration = (int) Math.min(rawSec, capSec);
        return new DurationResult(duration, rawSec > capSec);
    }

    private int effectiveMaxMinutes() {
        int hardLimit = Math.min(FocusConstants.DEFAULT_TRAINING_MAX_LIMIT,
            Math.max(1, readIntConfig(FocusConstants.CONFIG_TRAINING_MAX_LIMIT,
                FocusConstants.DEFAULT_TRAINING_MAX_LIMIT)));
        int configured = readIntConfig(FocusConstants.CONFIG_TRAINING_MAX_MINUTES,
            FocusConstants.DEFAULT_TRAINING_MAX_MINUTES);
        if (configured <= 0) {
            configured = FocusConstants.DEFAULT_TRAINING_MAX_MINUTES;
        }
        return Math.max(1, Math.min(configured, hardLimit));
    }

    private int readIntConfig(String key, int defaultValue) {
        try {
            String value = sysConfigService.selectConfigByKey(key);
            if (StrUtil.isBlank(value)) {
                return defaultValue;
            }
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 校验并序列化训练指标；支持 completion/accuracy（0–1）、rounds/avgReactionMs/prompts（非负整数），
     * 其他自定义字段允许但总 JSON 不超过 4000 字符。
     */
    private String validateMetrics(Map<String, Object> metrics) {
        if (metrics == null || metrics.isEmpty()) {
            return null;
        }
        if (metrics.size() > 50) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("指标字段过多");
        }
        for (String key : List.of("completion", "accuracy")) {
            if (metrics.containsKey(key)) {
                Object v = metrics.get(key);
                double d = number(v, key);
                if (d < 0d || d > 1d) {
                    throw FocusErrorCode.SESSION_DATA_INVALID.exception(key + " 须在 0–1 之间");
                }
            }
        }
        for (String key : List.of("rounds", "avgReactionMs", "prompts")) {
            if (metrics.containsKey(key)) {
                Object v = metrics.get(key);
                double d = number(v, key);
                if (d < 0d || d != Math.rint(d)) {
                    throw FocusErrorCode.SESSION_DATA_INVALID.exception(key + " 须为非负整数");
                }
            }
        }
        String json = JSONUtil.toJsonStr(metrics);
        if (json.length() > METRICS_JSON_MAX) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception("指标数据过大");
        }
        return json;
    }

    private double number(Object value, String field) {
        if (!(value instanceof Number n)) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception(field + " 须为数字");
        }
        double d = n.doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d)) {
            throw FocusErrorCode.SESSION_DATA_INVALID.exception(field + " 数值不合法");
        }
        return d;
    }

    private Map<String, Object> parseMetrics(String json) {
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            return new LinkedHashMap<>(obj);
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> sessionSnapshot(FocusTrainingSession s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("sessionId", s.getSessionId());
        m.put("childId", s.getChildId());
        m.put("planId", s.getPlanId());
        m.put("planItemId", s.getPlanItemId());
        m.put("goalId", s.getGoalId());
        m.put("levelId", s.getLevelId());
        m.put("startTime", s.getStartTime());
        m.put("endTime", s.getEndTime());
        m.put("durationSec", s.getDurationSec());
        m.put("status", s.getStatus());
        m.put("metrics", parseMetrics(s.getMetricsJson()));
        m.put("source", s.getSource());
        m.put("operatorId", s.getOperatorId());
        m.put("deviceId", s.getDeviceId());
        m.put("offlineFlag", s.getOfflineFlag());
        m.put("abortReason", s.getAbortReason());
        m.put("durationExceeded", s.getDurationExceeded());
        m.put("dataSource", s.getDataSource());
        m.put("remark", s.getRemark());
        return m;
    }

    private void audit(String tenantId, String action, FocusTrainingSession session,
                       Map<String, Object> before, Map<String, Object> after) {
        auditRecorder.record(tenantId, "training", action, "session",
            session.getId() == null ? null : String.valueOf(session.getId()), session.getSessionId(),
            before == null ? null : truncateJson(JSONUtil.toJsonStr(before)),
            after == null ? null : truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    private String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private List<FocusSessionVo> toVos(String tenantId, List<FocusTrainingSession> sessions, boolean withCorrections) {
        if (CollUtil.isEmpty(sessions)) {
            return new ArrayList<>();
        }
        Set<Long> childIds = collectIds(sessions, FocusTrainingSession::getChildId);
        Set<Long> planIds = collectIds(sessions, FocusTrainingSession::getPlanId);
        Set<Long> itemIds = collectIds(sessions, FocusTrainingSession::getPlanItemId);
        Set<Long> levelIds = collectIds(sessions, FocusTrainingSession::getLevelId);
        Set<Long> goalIds = collectIds(sessions, FocusTrainingSession::getGoalId);
        Set<Long> operatorIds = collectIds(sessions, FocusTrainingSession::getOperatorId);

        Map<Long, FocusChild> children = new HashMap<>();
        if (!childIds.isEmpty()) {
            for (FocusChild c : childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                .eq(FocusChild::getTenantId, tenantId).in(FocusChild::getId, childIds))) {
                children.put(c.getId(), c);
            }
        }
        Map<Long, FocusIepPlan> plans = new HashMap<>();
        if (!planIds.isEmpty()) {
            for (FocusIepPlan p : planMapper.selectList(Wrappers.<FocusIepPlan>lambdaQuery()
                .eq(FocusIepPlan::getTenantId, tenantId).in(FocusIepPlan::getId, planIds))) {
                plans.put(p.getId(), p);
            }
        }
        Map<Long, FocusTrainingPlan> items = new HashMap<>();
        if (!itemIds.isEmpty()) {
            for (FocusTrainingPlan p : trainingPlanMapper.selectList(Wrappers.<FocusTrainingPlan>lambdaQuery()
                .eq(FocusTrainingPlan::getTenantId, tenantId).in(FocusTrainingPlan::getId, itemIds))) {
                items.put(p.getId(), p);
            }
        }
        Map<Long, FocusLevel> levels = new HashMap<>();
        if (!levelIds.isEmpty()) {
            for (FocusLevel l : levelMapper.selectList(Wrappers.<FocusLevel>lambdaQuery()
                .eq(FocusLevel::getTenantId, tenantId).in(FocusLevel::getId, levelIds))) {
                levels.put(l.getId(), l);
            }
        }
        Map<Long, FocusIepGoal> goals = new HashMap<>();
        if (!goalIds.isEmpty()) {
            for (FocusIepGoal g : goalMapper.selectList(Wrappers.<FocusIepGoal>lambdaQuery()
                .eq(FocusIepGoal::getTenantId, tenantId).in(FocusIepGoal::getId, goalIds))) {
                goals.put(g.getId(), g);
            }
        }
        Map<Long, String> operatorNames = operatorNames(tenantId, operatorIds);
        Map<String, List<FocusSessionCorrectionVo>> corrections = withCorrections
            ? loadCorrections(tenantId, sessions.stream().map(FocusTrainingSession::getId).toList()) : Map.of();

        List<FocusSessionVo> result = new ArrayList<>();
        for (FocusTrainingSession s : sessions) {
            FocusSessionVo vo = new FocusSessionVo();
            BeanUtil.copyProperties(s, vo, "metricsJson");
            FocusChild child = children.get(s.getChildId());
            if (child != null) {
                vo.setChildNo(child.getChildNo());
                vo.setChildName(child.getName());
            }
            FocusIepPlan plan = plans.get(s.getPlanId());
            if (plan != null) {
                vo.setPlanNo(plan.getPlanNo());
            }
            FocusTrainingPlan item = items.get(s.getPlanItemId());
            if (item != null) {
                vo.setPlanItemNo(item.getPlanItemNo());
                vo.setActivityDesc(item.getActivityDesc());
            }
            FocusLevel level = levels.get(s.getLevelId());
            if (level != null) {
                vo.setLevelCode(level.getLevelCode());
                vo.setLevelName(level.getLevelName());
            }
            FocusIepGoal goal = s.getGoalId() == null ? null : goals.get(s.getGoalId());
            if (goal != null) {
                vo.setGoalDesc(goal.getGoalDesc());
            }
            vo.setOperatorName(operatorNames.get(s.getOperatorId()));
            vo.setMetrics(parseMetrics(s.getMetricsJson()));
            vo.setCorrections(new ArrayList<>(corrections.getOrDefault(String.valueOf(s.getId()), List.of())));
            result.add(vo);
        }
        return result;
    }

    private Set<Long> collectIds(List<FocusTrainingSession> sessions,
                                 java.util.function.Function<FocusTrainingSession, Long> getter) {
        return sessions.stream().map(getter).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Map<Long, String> operatorNames(String tenantId, Collection<Long> userIds) {
        Map<Long, String> map = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return map;
        }
        String in = userIds.stream().map(id -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.addAll(userIds);
        jdbcTemplate.query("select user_id, nick_name, user_name from sys_user where tenant_id = ? "
            + "and user_id in (" + in + ")", rs -> {
                String nick = rs.getString("nick_name");
                map.put(rs.getLong("user_id"), StrUtil.isNotBlank(nick) ? nick : rs.getString("user_name"));
            }, args.toArray());
        return map;
    }

    private String operatorName(String tenantId, Long userId) {
        Map<Long, String> names = operatorNames(tenantId, List.of(userId));
        return StrUtil.blankToDefault(names.get(userId), "操作人");
    }

    private Map<String, List<FocusSessionCorrectionVo>> loadCorrections(String tenantId, List<Long> sessionIds) {
        Map<String, List<FocusSessionCorrectionVo>> map = new HashMap<>();
        if (CollUtil.isEmpty(sessionIds)) {
            return map;
        }
        List<String> objIds = sessionIds.stream().map(String::valueOf).toList();
        List<FocusAuditLog> logs = auditLogMapper.selectList(Wrappers.<FocusAuditLog>lambdaQuery()
            .eq(FocusAuditLog::getTenantId, tenantId)
            .eq(FocusAuditLog::getModule, "training")
            .eq(FocusAuditLog::getAction, "correct")
            .eq(FocusAuditLog::getObjType, "session")
            .in(FocusAuditLog::getObjId, objIds)
            .orderByAsc(FocusAuditLog::getOpTime)
            .orderByAsc(FocusAuditLog::getId));
        for (FocusAuditLog auditRow : logs) {
            FocusSessionCorrectionVo vo = new FocusSessionCorrectionVo();
            vo.setAuditId(auditRow.getId());
            vo.setOperatorId(auditRow.getUserId());
            vo.setOperatorName(auditRow.getUserName());
            vo.setOpTime(auditRow.getOpTime());
            try {
                if (StrUtil.isNotBlank(auditRow.getAfterJson())) {
                    JSONObject after = JSONUtil.parseObj(auditRow.getAfterJson());
                    vo.setReason(after.getStr("reason"));
                    Object cm = after.get("correctedMetrics");
                    if (cm instanceof Map<?, ?> m) {
                        Map<String, Object> cast = new LinkedHashMap<>();
                        m.forEach((k, v) -> cast.put(String.valueOf(k), v));
                        vo.setCorrectedMetrics(cast);
                    }
                    if (StrUtil.isBlank(vo.getOperatorName()) && after.get("operatorName") != null) {
                        vo.setOperatorName(after.getStr("operatorName"));
                    }
                }
                if (StrUtil.isNotBlank(auditRow.getBeforeJson())) {
                    JSONObject before = JSONUtil.parseObj(auditRow.getBeforeJson());
                    Object om = before.get("metrics");
                    if (om instanceof Map<?, ?> m) {
                        Map<String, Object> cast = new LinkedHashMap<>();
                        m.forEach((k, v) -> cast.put(String.valueOf(k), v));
                        vo.setOriginalMetrics(cast);
                    }
                }
            } catch (Exception e) {
                log.warn("解析更正审计 JSON 失败 auditId={}", auditRow.getId(), e);
            }
            map.computeIfAbsent(auditRow.getObjId(), k -> new ArrayList<>()).add(vo);
        }
        return map;
    }

    private TableDataInfo<FocusSessionVo> emptyPage(PageQuery pq) {
        Page<FocusSessionVo> page = new Page<>(pq.getPageNum(), pq.getPageSize(), 0);
        page.setRecords(new ArrayList<>());
        return TableDataInfo.build(page);
    }

    private String tenantId() {
        String tenantId = TenantHelper.getTenantId();
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return tenantId;
    }

    private Long currentUserId() {
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            throw new ServiceException("登录状态失效，请重新登录", 401);
        }
        return userId;
    }

    private record DurationResult(int durationSec, boolean exceeded) {
    }

    private static final class Accumulator {
        private final String code;
        private int count;
        private long durationSec;

        private Accumulator(String code) {
            this.code = code;
        }
    }
}
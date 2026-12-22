package org.dromara.focus.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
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
import org.dromara.focus.domain.*;
import org.dromara.focus.domain.bo.*;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.vo.FocusHomeTaskCheckinVo;
import org.dromara.focus.domain.vo.FocusHomeTaskCommentVo;
import org.dromara.focus.domain.vo.FocusHomeTaskVo;
import org.dromara.focus.domain.vo.FocusSupervisionAppointmentVo;
import org.dromara.focus.mapper.*;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusHomeTaskService;
import org.dromara.focus.service.LocalMediaService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 家庭任务与远程督导服务实现（T32）。
 *
 * <p>机构端受租户上下文约束；家长端无机构登录态，统一在 {@link TenantHelper#ignore} 中按
 * guardianId 有效绑定 + 儿童所属租户显式读写，不暴露其他儿童数据。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusHomeTaskServiceImpl implements IFocusHomeTaskService {

    private static final String ST_PENDING = "0";
    private static final String ST_WAIT_COMMENT = "1";
    private static final String ST_COMMENTED = "2";
    private static final String ST_EXPIRED = "3";
    private static final String ST_CLOSED = "4";

    private static final String SUP_PENDING = "0";
    private static final String SUP_CONFIRMED = "1";
    private static final String SUP_FINISHED = "2";
    private static final String SUP_CANCELED = "3";

    private static final long LATE_WINDOW_MS = 48L * 3600 * 1000;

    private static final Map<String, String> TASK_STATUS_LABEL = Map.of(
        "0", "待打卡", "1", "待点评", "2", "已点评", "3", "已过期", "4", "已关闭");
    private static final Map<String, String> SOURCE_LABEL = Map.of("1", "治疗师/医师", "2", "学校教师简版");
    private static final Map<String, String> COMPLETION_LABEL = Map.of("1", "完成", "2", "部分完成", "3", "未完成");
    private static final Map<String, String> SUP_STATUS_LABEL = Map.of(
        "0", "待确认", "1", "已确认", "2", "已完成", "3", "已取消");
    private static final Map<String, String> SUP_WAY_LABEL = Map.of("1", "电话", "2", "到店", "3", "线上会议");

    private final FocusHomeTaskMapper taskMapper;
    private final FocusHomeTaskCheckinMapper checkinMapper;
    private final FocusHomeTaskCommentMapper commentMapper;
    private final FocusSupervisionAppointmentMapper supervisionMapper;
    private final FocusChildMapper childMapper;
    private final FocusFamilyGuardianMapper guardianMapper;
    private final FocusFamilyBindingMapper bindingMapper;
    private final FocusIepGoalMapper goalMapper;
    private final FocusIepPlanMapper planMapper;
    private final JdbcTemplate jdbcTemplate;
    private final AuditRecorder auditRecorder;
    private final ChildScopeService childScopeService;
    private final ConsentGuard consentGuard;
    private final BizNoGenerator bizNoGenerator;
    private final LocalMediaService localMediaService;
    private final PlatformTransactionManager transactionManager;

    // ==================== 管理端 ====================

    @Override
    public TableDataInfo<FocusHomeTaskVo> queryPageList(FocusHomeTaskBo bo, PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        FocusHomeTaskBo q = bo == null ? new FocusHomeTaskBo() : bo;
        String cur = currentTenant();
        if (StrUtil.isBlank(cur)) {
            return emptyPage(pq);
        }
        List<Long> visible = childScopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
        }
        LambdaQueryWrapper<FocusHomeTask> lqw = Wrappers.lambdaQuery();
        if (q.getChildId() != null) {
            FocusChild child = childMapper.selectById(q.getChildId());
            childScopeService.assertAccess(child);
            lqw.eq(FocusHomeTask::getChildId, q.getChildId());
        }
        if (visible != null) {
            lqw.in(FocusHomeTask::getChildId, visible);
        }
        lqw.eq(q.getGoalId() != null, FocusHomeTask::getGoalId, q.getGoalId())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusHomeTask::getStatus, q.getStatus())
            .eq(StrUtil.isNotBlank(q.getSourceType()), FocusHomeTask::getSourceType, q.getSourceType());
        if (StrUtil.isNotBlank(q.getDueDateFrom())) {
            lqw.ge(FocusHomeTask::getDueDate, LocalDate.parse(q.getDueDateFrom().trim()));
        }
        if (StrUtil.isNotBlank(q.getDueDateTo())) {
            lqw.le(FocusHomeTask::getDueDate, LocalDate.parse(q.getDueDateTo().trim()));
        }
        if (StrUtil.isNotBlank(q.getKeyword())) {
            String kw = StrUtil.trim(q.getKeyword());
            List<Long> childIds = childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                    .like(FocusChild::getName, kw).last("limit 100"))
                .stream().map(FocusChild::getId).collect(Collectors.toList());
            lqw.and(w -> {
                w.like(FocusHomeTask::getTaskNo, kw).or().like(FocusHomeTask::getTitle, kw);
                if (!childIds.isEmpty()) {
                    w.or().in(FocusHomeTask::getChildId, childIds);
                }
            });
        }
        lqw.orderByDesc(FocusHomeTask::getCreateTime).orderByDesc(FocusHomeTask::getId);
        Page<FocusHomeTask> page = taskMapper.selectPage(pq.build(), lqw);
        List<FocusHomeTaskVo> vos = page.getRecords().stream()
            .map(t -> toVo(t, false, false, new HashMap<>()))
            .collect(Collectors.toList());
        Page<FocusHomeTaskVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo issue(FocusHomeTaskSaveBo bo) {
        return issueInternal(bo, null);
    }

    private FocusHomeTaskVo issueInternal(FocusHomeTaskSaveBo bo, String batchId) {
        requireQualifiedIssuer();
        if (bo == null || bo.getChildId() == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        FocusChild child = childMapper.selectById(bo.getChildId());
        childScopeService.assertAccess(child);
        FocusIepGoal goal = bo.getGoalId() == null ? null : goalMapper.selectById(bo.getGoalId());
        if (goal == null || !"2".equals(goal.getGoalType()) || !"2".equals(goal.getStatus())) {
            throw FocusErrorCode.HOME_TASK_ISSUE_INVALID.exception();
        }
        FocusIepPlan plan = goal.getPlanId() == null ? null : planMapper.selectById(goal.getPlanId());
        if (plan == null || !Objects.equals(plan.getChildId(), child.getId())
            || !("3".equals(plan.getStatus()) || "4".equals(plan.getStatus()))
            || !"1".equals(plan.getIsCurrent())) {
            throw FocusErrorCode.HOME_TASK_ISSUE_INVALID.exception();
        }
        if (StrUtil.isBlank(bo.getTitle())) {
            throw new ServiceException("任务名称不能为空", 400);
        }
        if (bo.getDueDate() == null) {
            throw new ServiceException("截止日期不能为空", 400);
        }
        if (bo.getDueDate().isBefore(LocalDate.now())) {
            throw new ServiceException("截止日期不能早于今天", 400);
        }
        if (bo.getSuggestDurationMin() != null && (bo.getSuggestDurationMin() < 1 || bo.getSuggestDurationMin() > 600)) {
            throw new ServiceException("建议时长应在 1–600 分钟之间", 400);
        }
        List<String> mediaIds = normalizeIds(bo.getMediaIds());
        localMediaService.validateIds(mediaIds);

        Date now = new Date();
        FocusHomeTask task = new FocusHomeTask();
        task.setId(IdWorker.getId());
        task.setTenantId(currentTenant());
        task.setTaskNo(bizNoGenerator.nextHomeTaskNo());
        task.setChildId(child.getId());
        task.setIepPlanId(plan.getId());
        task.setGoalId(goal.getId());
        task.setIssuerId(LoginHelper.getUserId());
        task.setSourceType("1");
        task.setTitle(StrUtil.trim(bo.getTitle()));
        task.setDescription(StrUtil.trimToNull(bo.getDescription()));
        task.setMediaIdsJson(mediaIds.isEmpty() ? null : JSONUtil.toJsonStr(mediaIds));
        task.setFrequency(StrUtil.trimToNull(bo.getFrequency()));
        task.setSuggestDurationMin(bo.getSuggestDurationMin());
        task.setDueDate(bo.getDueDate());
        task.setCheckinRequire(StrUtil.trimToNull(bo.getCheckinRequire()));
        task.setStatus(ST_PENDING);
        task.setBatchId(StrUtil.blankToDefault(batchId, StrUtil.trimToNull(bo.getBatchId())));
        task.setTemplateId(bo.getTemplateId());
        task.setDataSource("6");
        task.setCreateTime(now);
        task.setUpdateTime(now);
        taskMapper.insert(task);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("taskNo", task.getTaskNo());
        after.put("childId", task.getChildId());
        after.put("goalId", task.getGoalId());
        after.put("title", task.getTitle());
        after.put("dueDate", String.valueOf(task.getDueDate()));
        after.put("batchId", task.getBatchId());
        auditAdmin(task.getTenantId(), "task_issue", "home_task", String.valueOf(task.getId()),
            task.getTaskNo(), null, JSONUtil.toJsonStr(after), null);
        return toVo(task, true, false, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<FocusHomeTaskVo> issueBatch(FocusHomeTaskBatchBo bo) {
        if (bo == null || bo.getItems() == null || bo.getItems().isEmpty()) {
            throw new ServiceException("批量任务明细不能为空", 400);
        }
        if (bo.getItems().size() > 50) {
            throw new ServiceException("单次批量下发不超过 50 条", 400);
        }
        requireQualifiedIssuer();
        String batchId = "HB-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd")) + "-"
            + IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase(Locale.ROOT);
        List<FocusHomeTaskVo> list = new ArrayList<>();
        for (FocusHomeTaskSaveBo item : bo.getItems()) {
            if (item.getTemplateId() == null) {
                item.setTemplateId(bo.getTemplateId());
            }
            item.setBatchId(batchId);
            list.add(issueInternal(item, batchId));
        }
        return list;
    }

    @Override
    public FocusHomeTaskVo detail(Long id) {
        FocusHomeTask task = requireAdminTask(id);
        return toVo(task, true, false, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo update(Long id, FocusHomeTaskEditBo bo) {
        FocusHomeTask task = requireAdminTask(id);
        childScopeService.assertAccess(requiredChild(task.getChildId()));
        String curStatus = effectiveStatus(task, new Date());
        if (!ST_PENDING.equals(curStatus)) {
            throw new ServiceException("仅待打卡任务可修改说明 / 截止日期", 40904);
        }
        if (bo == null) {
            return toVo(task, true, false, new HashMap<>());
        }
        if (bo.getDueDate() != null) {
            if (bo.getDueDate().isBefore(LocalDate.now())) {
                throw new ServiceException("截止日期不能早于今天", 400);
            }
            task.setDueDate(bo.getDueDate());
        }
        if (bo.getTitle() != null) {
            String title = StrUtil.trim(bo.getTitle());
            if (StrUtil.isBlank(title)) {
                throw new ServiceException("任务名称不能为空", 400);
            }
            task.setTitle(title);
        }
        if (bo.getDescription() != null) {
            task.setDescription(StrUtil.trimToNull(bo.getDescription()));
        }
        if (bo.getCheckinRequire() != null) {
            task.setCheckinRequire(StrUtil.trimToNull(bo.getCheckinRequire()));
        }
        if (bo.getFrequency() != null) {
            task.setFrequency(StrUtil.trimToNull(bo.getFrequency()));
        }
        if (bo.getSuggestDurationMin() != null) {
            if (bo.getSuggestDurationMin() < 1 || bo.getSuggestDurationMin() > 600) {
                throw new ServiceException("建议时长应在 1–600 分钟之间", 400);
            }
            task.setSuggestDurationMin(bo.getSuggestDurationMin());
        }
        if (bo.getMediaIds() != null) {
            List<String> mediaIds = normalizeIds(bo.getMediaIds());
            localMediaService.validateIds(mediaIds);
            task.setMediaIdsJson(mediaIds.isEmpty() ? null : JSONUtil.toJsonStr(mediaIds));
        }
        task.setUpdateTime(new Date());
        taskMapper.updateById(task);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("title", task.getTitle());
        after.put("description", task.getDescription());
        after.put("dueDate", String.valueOf(task.getDueDate()));
        after.put("checkinRequire", task.getCheckinRequire());
        auditAdmin(task.getTenantId(), "task_edit", "home_task", String.valueOf(task.getId()),
            task.getTaskNo(), null, JSONUtil.toJsonStr(after), null);
        return toVo(task, true, false, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo close(Long id, FocusHomeTaskActionBo bo) {
        FocusHomeTask task = requireAdminTask(id);
        childScopeService.assertAccess(requiredChild(task.getChildId()));
        String reason = bo == null ? null : StrUtil.trim(bo.getReason());
        if (StrUtil.isBlank(reason)) {
            throw new ServiceException("关闭原因不能为空", 400);
        }
        String curStatus = effectiveStatus(task, new Date());
        if (!ST_PENDING.equals(curStatus) && !ST_WAIT_COMMENT.equals(curStatus) && !ST_EXPIRED.equals(curStatus)) {
            throw new ServiceException("当前任务状态不允许关闭", 40904);
        }
        String before = task.getStatus();
        task.setStatus(ST_CLOSED);
        task.setUpdateTime(new Date());
        taskMapper.updateById(task);
        auditAdmin(task.getTenantId(), "task_close", "home_task", String.valueOf(task.getId()),
            task.getTaskNo(), JSONUtil.toJsonStr(Map.of("status", before)),
            JSONUtil.toJsonStr(Map.of("status", ST_CLOSED)), reason);
        return toVo(task, true, false, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo comment(Long id, FocusHomeTaskCommentBo bo) {
        FocusHomeTask task = requireAdminTask(id);
        childScopeService.assertAccess(requiredChild(task.getChildId()));
        if (bo == null || (StrUtil.isBlank(bo.getContent()) && bo.getVoiceFileId() == null)) {
            throw new ServiceException("点评内容或语音留言不能为空", 400);
        }
        String curStatus = effectiveStatus(task, new Date());
        if (!ST_WAIT_COMMENT.equals(curStatus)) {
            throw new ServiceException("仅待点评任务可提交点评", 40904);
        }
        FocusHomeTaskCheckin checkin = latestCheckin(task.getId());
        if (bo.getCheckinId() != null) {
            checkin = TenantHelper.ignore(() -> checkinMapper.selectById(bo.getCheckinId()));
            if (checkin == null || !Objects.equals(checkin.getTaskId(), task.getId())) {
                throw new ServiceException("关联打卡记录不存在", 404);
            }
        }
        Date now = new Date();
        FocusHomeTaskComment c = new FocusHomeTaskComment();
        c.setId(IdWorker.getId());
        c.setTenantId(task.getTenantId());
        c.setTaskId(task.getId());
        c.setCheckinId(checkin == null ? null : checkin.getId());
        c.setAuthorId(LoginHelper.getUserId());
        c.setContent(StrUtil.trimToNull(bo.getContent()));
        c.setVoiceFileId(bo.getVoiceFileId());
        c.setCreateBy(LoginHelper.getUserId());
        c.setCreateTime(now);
        c.setUpdateTime(now);
        commentMapper.insert(c);

        task.setStatus(ST_COMMENTED);
        task.setUpdateBy(LoginHelper.getUserId());
        task.setUpdateTime(now);
        taskMapper.updateById(task);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", ST_COMMENTED);
        after.put("commentId", c.getId());
        after.put("checkinId", c.getCheckinId());
        auditAdmin(task.getTenantId(), "task_comment", "home_task", String.valueOf(task.getId()),
            task.getTaskNo(), JSONUtil.toJsonStr(Map.of("status", ST_WAIT_COMMENT)),
            JSONUtil.toJsonStr(after), null);
        return toVo(task, true, false, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo confirmSupervision(Long taskId, FocusHomeTaskActionBo bo) {
        FocusHomeTask task = requireAdminTask(taskId);
        childScopeService.assertAccess(requiredChild(task.getChildId()));
        FocusHomeTaskActionBo a = bo == null ? new FocusHomeTaskActionBo() : bo;
        FocusSupervisionAppointment app = findAppointment(task, a.getAppointmentId(), SUP_PENDING);
        if (!SUP_PENDING.equals(app.getStatus())) {
            throw new ServiceException("仅待确认的督导预约可确认", 40904);
        }
        Date confirmTime = parseDateTime(a.getConfirmTime());
        if (confirmTime == null) {
            throw new ServiceException("请填写确认时间（yyyy-MM-dd HH:mm）", 400);
        }
        if (!SUP_WAY_LABEL.containsKey(StrUtil.blankToDefault(a.getWay(), ""))) {
            throw new ServiceException("请选择督导方式（电话 / 到店 / 线上会议）", 400);
        }
        Long therapistId = a.getTherapistId() != null ? a.getTherapistId() : LoginHelper.getUserId();
        if (therapistId == null) {
            therapistId = LoginHelper.getUserId();
        }
        Date now = new Date();
        app.setStatus(SUP_CONFIRMED);
        app.setConfirmTime(confirmTime);
        app.setWay(a.getWay());
        app.setTherapistId(therapistId);
        app.setUpdateBy(LoginHelper.getUserId());
        app.setUpdateTime(now);
        supervisionMapper.updateById(app);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", SUP_CONFIRMED);
        after.put("confirmTime", confirmTime);
        after.put("way", a.getWay());
        after.put("therapistId", therapistId);
        after.put("note", StrUtil.trimToNull(a.getNote()));
        auditAdmin(task.getTenantId(), "supervision_confirm", "supervision", String.valueOf(app.getId()),
            "SUP-" + app.getId(), JSONUtil.toJsonStr(Map.of("status", SUP_PENDING)),
            JSONUtil.toJsonStr(after), StrUtil.trimToNull(a.getNote()));
        return toVo(task, true, false, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo finishSupervision(Long taskId, FocusHomeTaskActionBo bo) {
        FocusHomeTask task = requireAdminTask(taskId);
        childScopeService.assertAccess(requiredChild(task.getChildId()));
        FocusHomeTaskActionBo a = bo == null ? new FocusHomeTaskActionBo() : bo;
        FocusSupervisionAppointment app = findAppointment(task, a.getAppointmentId(), SUP_CONFIRMED);
        if (!SUP_CONFIRMED.equals(app.getStatus())) {
            throw new ServiceException("仅已确认的督导预约可完成", 40904);
        }
        app.setStatus(SUP_FINISHED);
        app.setUpdateBy(LoginHelper.getUserId());
        app.setUpdateTime(new Date());
        supervisionMapper.updateById(app);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", SUP_FINISHED);
        after.put("note", StrUtil.trimToNull(a.getNote()));
        auditAdmin(task.getTenantId(), "supervision_finish", "supervision", String.valueOf(app.getId()),
            "SUP-" + app.getId(), JSONUtil.toJsonStr(Map.of("status", SUP_CONFIRMED)),
            JSONUtil.toJsonStr(after), StrUtil.trimToNull(a.getNote()));
        return toVo(task, true, false, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo cancelSupervision(Long taskId, FocusHomeTaskActionBo bo) {
        FocusHomeTask task = requireAdminTask(taskId);
        childScopeService.assertAccess(requiredChild(task.getChildId()));
        FocusHomeTaskActionBo a = bo == null ? new FocusHomeTaskActionBo() : bo;
        String reason = StrUtil.trim(a.getReason());
        if (StrUtil.isBlank(reason)) {
            throw new ServiceException("取消原因不能为空", 400);
        }
        FocusSupervisionAppointment app = findAppointment(task, a.getAppointmentId(), null);
        if (!SUP_PENDING.equals(app.getStatus()) && !SUP_CONFIRMED.equals(app.getStatus())) {
            throw new ServiceException("当前督导预约状态不允许取消", 40904);
        }
        String before = app.getStatus();
        app.setStatus(SUP_CANCELED);
        app.setCancelReason(reason);
        app.setUpdateBy(LoginHelper.getUserId());
        app.setUpdateTime(new Date());
        supervisionMapper.updateById(app);
        auditAdmin(task.getTenantId(), "supervision_cancel", "supervision", String.valueOf(app.getId()),
            "SUP-" + app.getId(), JSONUtil.toJsonStr(Map.of("status", before)),
            JSONUtil.toJsonStr(Map.of("status", SUP_CANCELED)), reason);
        return toVo(task, true, false, new HashMap<>());
    }

    @Override
    public Map<String, Object> uploadMedia(MultipartFile file, String kind) {
        return localMediaService.store(file, kind);
    }

    // ==================== 家长端 ====================

    @Override
    public Map<String, Object> parentTasks(Long guardianId, String tab, String status, Long childId) {
        requireGuardian(guardianId);
        List<FocusFamilyBinding> bindings = activeBindings(guardianId);
        Set<Long> boundIds = bindings.stream().map(FocusFamilyBinding::getChildId).collect(Collectors.toSet());
        if (childId != null && !boundIds.contains(childId)) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        List<FocusHomeTask> all = boundIds.isEmpty() ? new ArrayList<>()
            : TenantHelper.ignore(() -> taskMapper.selectList(Wrappers.<FocusHomeTask>lambdaQuery()
                .in(FocusHomeTask::getChildId, boundIds)
                .orderByDesc(FocusHomeTask::getDueDate)
                .orderByDesc(FocusHomeTask::getCreateTime)
                .orderByDesc(FocusHomeTask::getId)));
        Date now = new Date();
        LocalDate today = LocalDate.now();
        List<FocusHomeTask> scoped = new ArrayList<>();
        for (FocusHomeTask t : all) {
            if (childId != null && !Objects.equals(childId, t.getChildId())) {
                continue;
            }
            scoped.add(t);
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        int cToday = 0, cPending = 0, cDone = 0;
        for (FocusHomeTask t : scoped) {
            String st = effectiveStatus(t, now);
            boolean isToday = t.getDueDate() != null && (t.getDueDate().isEqual(today)
                || (t.getDueDate().isBefore(today) && (ST_PENDING.equals(st) || ST_EXPIRED.equals(st))));
            if (isToday) cToday++;
            if (ST_PENDING.equals(st) || ST_EXPIRED.equals(st)) cPending++;
            if (ST_WAIT_COMMENT.equals(st) || ST_COMMENTED.equals(st)) cDone++;
        }
        counts.put("today", cToday);
        counts.put("pending", cPending);
        counts.put("done", cDone);
        counts.put("all", scoped.size());

        String useTab = StrUtil.blankToDefault(StrUtil.trim(tab), "all").toLowerCase(Locale.ROOT);
        List<FocusHomeTask> filtered = new ArrayList<>();
        for (FocusHomeTask t : scoped) {
            String st = effectiveStatus(t, now);
            if (StrUtil.isNotBlank(status) && !Objects.equals(status, st)) {
                continue;
            }
            boolean match;
            switch (useTab) {
                case "today" -> match = t.getDueDate() != null && (t.getDueDate().isEqual(today)
                    || (t.getDueDate().isBefore(today) && (ST_PENDING.equals(st) || ST_EXPIRED.equals(st))));
                case "pending" -> match = ST_PENDING.equals(st) || ST_EXPIRED.equals(st);
                case "done" -> match = ST_WAIT_COMMENT.equals(st) || ST_COMMENTED.equals(st);
                default -> match = true;
            }
            if (match) {
                filtered.add(t);
            }
        }
        Map<String, Object> childMaskCache = new HashMap<>();
        List<FocusHomeTaskVo> vos = filtered.stream()
            .map(t -> toVo(t, false, true, childMaskCache))
            .collect(Collectors.toList());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("tab", useTab);
        out.put("list", vos);
        out.put("counts", counts);
        out.put("total", vos.size());
        return out;
    }

    @Override
    public FocusHomeTaskVo parentTaskDetail(Long guardianId, Long taskId) {
        requireGuardian(guardianId);
        FocusHomeTask task = TenantHelper.ignore(() -> taskMapper.selectById(taskId));
        if (task == null) {
            throw new ServiceException("家庭任务不存在", 404);
        }
        requireBoundChild(guardianId, task.getChildId());
        return toVo(task, true, true, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo parentCheckin(Long guardianId, Long taskId, FocusHomeTaskCheckinBo bo) {
        requireGuardian(guardianId);
        FocusHomeTask task = TenantHelper.ignore(() -> taskMapper.selectById(taskId));
        if (task == null) {
            throw new ServiceException("家庭任务不存在", 404);
        }
        requireBoundChild(guardianId, task.getChildId());
        if (bo == null || !COMPLETION_LABEL.containsKey(StrUtil.blankToDefault(bo.getCompletion(), ""))) {
            throw new ServiceException("请选择完成度（完成 / 部分完成 / 未完成）", 400);
        }
        List<String> mediaIds = normalizeIds(bo.getMediaIds());
        localMediaService.validateIds(mediaIds);
        if (mediaIds.size() > 6) {
            throw new ServiceException("照片和视频合计最多上传 6 个", 400);
        }
        long videoCount = mediaIds.stream().filter(localMediaService::isVideo).count();
        if (videoCount > 1) {
            throw new ServiceException("短视频最多上传 1 个", 400);
        }
        Integer duration = bo.getMediaDurationSec();
        if (duration != null && duration < 0) {
            throw new ServiceException("视频时长不合法", 400);
        }
        if (videoCount > 0) {
            if (duration == null) {
                throw new ServiceException("请提供短视频时长（不超过 30 秒）", 400);
            }
            if (duration > 30) {
                throw new ServiceException("短视频时长不能超过 30 秒", 400);
            }
        }
        if (StrUtil.isBlank(bo.getContentText()) && mediaIds.isEmpty()) {
            throw new ServiceException("请填写打卡文字或上传照片 / 短视频", 400);
        }
        boolean hasMedia = !mediaIds.isEmpty();
        if (hasMedia && !Boolean.TRUE.equals(bo.getPurposeAck())) {
            throw new ServiceException("请先阅读并确认照片/视频用途说明", 400);
        }
        TenantHelper.ignore(() -> consentGuard.check(task.getChildId(), FocusConstants.CONSENT_SCOPE_HOME_TASK));

        Date now = new Date();
        Date deadline = deadlineOf(task.getDueDate());
        Date lateDeadline = new Date(deadline.getTime() + LATE_WINDOW_MS);
        String st = task.getStatus();
        if (ST_WAIT_COMMENT.equals(st) || ST_COMMENTED.equals(st)) {
            throw new ServiceException(ST_COMMENTED.equals(st)
                ? "任务已点评，打卡不可修改，可追加留言" : "任务已打卡，不能重复提交", 40904);
        }
        if (ST_CLOSED.equals(st)) {
            throw new ServiceException("任务已关闭，不能打卡", 40904);
        }
        if (now.after(lateDeadline)) {
            if (!ST_CLOSED.equals(task.getStatus())) {
                closeExpiredTaskInNewTx(task.getId(), now);
                task.setStatus(ST_CLOSED);
                task.setUpdateTime(now);
            }
            throw new ServiceException("已超过截止后 48 小时补卡时限，任务已关闭", 40904);
        }
        boolean late = deadline != null && now.after(deadline);
        boolean lateFlag = late || ST_EXPIRED.equals(st);

        FocusHomeTaskCheckin c = new FocusHomeTaskCheckin();
        c.setId(IdWorker.getId());
        c.setTenantId(task.getTenantId());
        c.setTaskId(task.getId());
        c.setGuardianId(guardianId);
        c.setCompletion(bo.getCompletion());
        c.setContentText(StrUtil.trimToNull(bo.getContentText()));
        c.setMediaIdsJson(mediaIds.isEmpty() ? null : JSONUtil.toJsonStr(mediaIds));
        c.setMediaDurationSec(duration == null ? 0 : duration);
        c.setCheckinAt(now);
        c.setIsLate(lateFlag ? "1" : "0");
        c.setLateFlag(lateFlag ? "1" : "0");
        c.setAuditRemark(hasMedia
            ? "已单独告知照片/视频用途：仅用于本次家庭训练打卡与治疗师点评；视频≤30秒；补卡=" + (lateFlag ? "是" : "否")
            : "补卡=" + (lateFlag ? "是" : "否"));
        c.setCreateBy(guardianId);
        c.setCreateTime(now);
        c.setUpdateBy(guardianId);
        c.setUpdateTime(now);
        TenantHelper.ignore(() -> checkinMapper.insert(c));

        String beforeStatus = st;
        TenantHelper.ignore(() -> taskMapper.update(null, Wrappers.<FocusHomeTask>lambdaUpdate()
            .eq(FocusHomeTask::getId, task.getId())
            .set(FocusHomeTask::getStatus, ST_WAIT_COMMENT)
            .set(FocusHomeTask::getUpdateTime, now)));
        task.setStatus(ST_WAIT_COMMENT);
        task.setUpdateTime(now);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("taskNo", task.getTaskNo());
        after.put("checkinId", c.getId());
        after.put("completion", c.getCompletion());
        after.put("isLate", c.getIsLate());
        after.put("lateFlag", c.getLateFlag());
        after.put("mediaCount", mediaIds.size());
        after.put("mediaDurationSec", c.getMediaDurationSec());
        after.put("status", ST_WAIT_COMMENT);
        auditParent(task.getTenantId(), "task_checkin", "home_task", String.valueOf(task.getId()),
            task.getTaskNo(), JSONUtil.toJsonStr(Map.of("status", StrUtil.blankToDefault(beforeStatus, ST_PENDING))),
            JSONUtil.toJsonStr(after), lateFlag ? "超期48小时内补卡" : "按时打卡");
        return toVo(task, true, true, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusHomeTaskVo parentMessage(Long guardianId, Long taskId, FocusHomeTaskMessageBo bo) {
        requireGuardian(guardianId);
        FocusHomeTask task = TenantHelper.ignore(() -> taskMapper.selectById(taskId));
        if (task == null) {
            throw new ServiceException("家庭任务不存在", 404);
        }
        requireBoundChild(guardianId, task.getChildId());
        if (bo == null || StrUtil.isBlank(bo.getContent())) {
            throw new ServiceException("留言内容不能为空", 400);
        }
        String st = effectiveStatus(task, new Date());
        if (!ST_COMMENTED.equals(st)) {
            throw new ServiceException("仅已点评任务可追加留言", 40904);
        }
        FocusHomeTaskCheckin latest = latestCheckin(task.getId());
        Date now = new Date();
        FocusHomeTaskComment c = new FocusHomeTaskComment();
        c.setId(IdWorker.getId());
        c.setTenantId(task.getTenantId());
        c.setTaskId(task.getId());
        c.setCheckinId(latest == null ? null : latest.getId());
        c.setAuthorId(-Math.abs(guardianId));
        c.setContent(StrUtil.trim(bo.getContent()));
        c.setCreateBy(guardianId);
        c.setCreateTime(now);
        c.setUpdateTime(now);
        TenantHelper.ignore(() -> commentMapper.insert(c));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("commentId", c.getId());
        after.put("authorType", "parent");
        auditParent(task.getTenantId(), "task_message", "home_task", String.valueOf(task.getId()),
            task.getTaskNo(), null, JSONUtil.toJsonStr(after), "已点评后追加留言");
        return toVo(task, true, true, new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSupervisionAppointmentVo parentSupervisionApply(Long guardianId, Long taskId, FocusSupervisionApplyBo bo) {
        requireGuardian(guardianId);
        FocusHomeTask task = TenantHelper.ignore(() -> taskMapper.selectById(taskId));
        if (task == null) {
            throw new ServiceException("家庭任务不存在", 404);
        }
        requireBoundChild(guardianId, task.getChildId());
        if (bo == null || bo.getPreferSlots() == null || bo.getPreferSlots().isEmpty()) {
            throw new ServiceException("请至少填写 1 个期望时段", 400);
        }
        if (bo.getPreferSlots().size() > 3) {
            throw new ServiceException("期望时段最多填写 3 个", 400);
        }
        List<String> slots = new ArrayList<>();
        for (String s : bo.getPreferSlots()) {
            String v = StrUtil.trim(s);
            if (StrUtil.isBlank(v)) {
                throw new ServiceException("期望时段不能为空", 400);
            }
            if (v.length() > 100) {
                throw new ServiceException("单个期望时段不能超过 100 字", 400);
            }
            slots.add(v);
        }
        if (bo.getQuestionDesc() == null || StrUtil.isBlank(bo.getQuestionDesc())) {
            throw new ServiceException("请描述想咨询的问题", 400);
        }
        TenantHelper.ignore(() -> consentGuard.check(task.getChildId(), FocusConstants.CONSENT_SCOPE_SUPERVISION));
        Date now = new Date();
        FocusSupervisionAppointment app = new FocusSupervisionAppointment();
        app.setId(IdWorker.getId());
        app.setTenantId(task.getTenantId());
        app.setGuardianId(guardianId);
        app.setChildId(task.getChildId());
        app.setPreferSlotsJson(JSONUtil.toJsonStr(slots));
        app.setQuestionDesc(StrUtil.trim(bo.getQuestionDesc()));
        app.setStatus(SUP_PENDING);
        app.setCreateBy(guardianId);
        app.setCreateTime(now);
        app.setUpdateBy(guardianId);
        app.setUpdateTime(now);
        TenantHelper.ignore(() -> supervisionMapper.insert(app));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("appointmentId", app.getId());
        after.put("childId", app.getChildId());
        after.put("taskId", task.getId());
        after.put("slots", slots.size());
        auditParent(task.getTenantId(), "supervision_apply", "supervision", String.valueOf(app.getId()),
            "SUP-" + app.getId(), null, JSONUtil.toJsonStr(after), "家长发起督导预约");
        return toAppointmentVo(app, false, new HashMap<>());
    }

    @Override
    public List<FocusSupervisionAppointmentVo> parentSupervisions(Long guardianId, Long childId) {
        requireGuardian(guardianId);
        List<FocusFamilyBinding> bindings = activeBindings(guardianId);
        Set<Long> boundIds = bindings.stream().map(FocusFamilyBinding::getChildId).collect(Collectors.toSet());
        if (childId != null && !boundIds.contains(childId)) {
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        List<FocusSupervisionAppointment> list = TenantHelper.ignore(() -> supervisionMapper.selectList(
            Wrappers.<FocusSupervisionAppointment>lambdaQuery()
                .eq(FocusSupervisionAppointment::getGuardianId, guardianId)
                .eq(childId != null, FocusSupervisionAppointment::getChildId, childId)
                .orderByDesc(FocusSupervisionAppointment::getCreateTime)
                .orderByDesc(FocusSupervisionAppointment::getId)
                .last("limit 50")));
        Map<String, Object> cache = new HashMap<>();
        return list.stream().map(a -> toAppointmentVo(a, true, cache)).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusSupervisionAppointmentVo parentCancelSupervision(Long guardianId, Long appointmentId,
                                                                 FocusSupervisionCancelBo bo) {
        requireGuardian(guardianId);
        FocusSupervisionAppointment app = appointmentId == null ? null
            : TenantHelper.ignore(() -> supervisionMapper.selectById(appointmentId));
        if (app == null || !Objects.equals(app.getGuardianId(), guardianId)) {
            throw new ServiceException("督导预约不存在", 404);
        }
        String reason = bo == null ? null : StrUtil.trim(bo.getReason());
        if (StrUtil.isBlank(reason)) {
            throw new ServiceException("取消原因不能为空", 400);
        }
        if (!SUP_PENDING.equals(app.getStatus()) && !SUP_CONFIRMED.equals(app.getStatus())) {
            throw new ServiceException("当前督导预约状态不允许取消", 40904);
        }
        String before = app.getStatus();
        Date now = new Date();
        TenantHelper.ignore(() -> supervisionMapper.update(null,
            Wrappers.<FocusSupervisionAppointment>lambdaUpdate()
                .eq(FocusSupervisionAppointment::getId, app.getId())
                .set(FocusSupervisionAppointment::getStatus, SUP_CANCELED)
                .set(FocusSupervisionAppointment::getCancelReason, reason)
                .set(FocusSupervisionAppointment::getUpdateBy, guardianId)
                .set(FocusSupervisionAppointment::getUpdateTime, now)));
        app.setStatus(SUP_CANCELED);
        app.setCancelReason(reason);
        app.setUpdateTime(now);
        auditParent(app.getTenantId(), "supervision_cancel", "supervision", String.valueOf(app.getId()),
            "SUP-" + app.getId(), JSONUtil.toJsonStr(Map.of("status", before)),
            JSONUtil.toJsonStr(Map.of("status", SUP_CANCELED)), reason);
        return toAppointmentVo(app, true, new HashMap<>());
    }

    @Override
    public Map<String, Object> parentUpload(MultipartFile file, String kind) {
        // 拦截器已校验家长 token，服务层仅做文件类型 / 大小校验
        return localMediaService.store(file, kind);
    }

    // ==================== 定时任务 ====================


    /** 超过 48 小时补卡窗口：在独立事务中落库为已关闭，避免随打卡拒绝异常回滚。 */
    private void closeExpiredTaskInNewTx(Long taskId, Date now) {
        TransactionTemplate tt = new TransactionTemplate(transactionManager);
        tt.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        tt.executeWithoutResult(status -> TenantHelper.ignore(() -> taskMapper.update(null,
            Wrappers.<FocusHomeTask>lambdaUpdate()
                .eq(FocusHomeTask::getId, taskId)
                .set(FocusHomeTask::getStatus, ST_CLOSED)
                .set(FocusHomeTask::getUpdateTime, now))));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int expireOverdue() {
        return TenantHelper.ignore(() -> {
            Date now = new Date();
            LocalDate today = LocalDate.now();
            List<FocusHomeTask> list = taskMapper.selectList(Wrappers.<FocusHomeTask>lambdaQuery()
                .in(FocusHomeTask::getStatus, ST_PENDING, ST_EXPIRED)
                .isNotNull(FocusHomeTask::getDueDate)
                .le(FocusHomeTask::getDueDate, today.minusDays(1)));
            int changed = 0;
            for (FocusHomeTask t : list) {
                Date deadline = deadlineOf(t.getDueDate());
                if (deadline == null || !now.after(deadline)) {
                    continue;
                }
                String target = null;
                if (now.getTime() > deadline.getTime() + LATE_WINDOW_MS) {
                    target = ST_CLOSED;
                } else if (ST_PENDING.equals(t.getStatus())) {
                    target = ST_EXPIRED;
                }
                if (target == null || target.equals(t.getStatus())) {
                    continue;
                }
                String before = t.getStatus();
                taskMapper.update(null, Wrappers.<FocusHomeTask>lambdaUpdate()
                    .eq(FocusHomeTask::getId, t.getId())
                    .eq(FocusHomeTask::getStatus, before)
                    .set(FocusHomeTask::getStatus, target)
                    .set(FocusHomeTask::getUpdateTime, now));
                changed++;
                try {
                    auditRecorder.record(t.getTenantId(), "family", ST_CLOSED.equals(target) ? "task_auto_close" : "task_expire",
                        "home_task", String.valueOf(t.getId()), t.getTaskNo(),
                        JSONUtil.toJsonStr(Map.of("status", before)),
                        JSONUtil.toJsonStr(Map.of("status", target)), "1", null,
                        ST_CLOSED.equals(target) ? "超期超过48小时未补卡自动关闭" : "到期未打卡置为已过期");
                } catch (Exception e) {
                    log.warn("家庭任务到期审计写入失败 taskId={}", t.getId(), e);
                }
            }
            return changed;
        });
    }

    // ==================== 内部辅助 ====================

    private void requireQualifiedIssuer() {
        if (childScopeService.isAdmin()) {
            return;
        }
        Long userId = LoginHelper.getUserId();
        boolean ok = false;
        if (userId != null) {
            List<String> keys = jdbcTemplate.queryForList(
                "select r.role_key from sys_user_role ur join sys_role r on r.role_id = ur.role_id where ur.user_id = ?",
                String.class, userId);
            for (String k : keys) {
                if (k == null) continue;
                String lower = k.toLowerCase(Locale.ROOT);
                if (lower.contains("therapist") || lower.contains("therapy") || lower.contains("doctor")) {
                    ok = true;
                    break;
                }
            }
        }
        if (!ok) {
            throw FocusErrorCode.HOME_TASK_ISSUE_INVALID.exception();
        }
    }

    private FocusHomeTask requireAdminTask(Long id) {
        FocusHomeTask task = id == null ? null : taskMapper.selectById(id);
        if (task == null) {
            throw new ServiceException("家庭任务不存在", 404);
        }
        return task;
    }

    private FocusChild requiredChild(Long childId) {
        FocusChild child = childId == null ? null : childMapper.selectById(childId);
        if (child == null) {
            throw new ServiceException("儿童不存在", 404);
        }
        return child;
    }

    private FocusSupervisionAppointment findAppointment(FocusHomeTask task, Long appointmentId, String fallbackStatus) {
        FocusSupervisionAppointment app;
        if (appointmentId != null) {
            app = supervisionMapper.selectById(appointmentId);
            if (app == null || !Objects.equals(app.getChildId(), task.getChildId())) {
                throw new ServiceException("督导预约不存在", 404);
            }
            return app;
        }
        LambdaQueryWrapper<FocusSupervisionAppointment> lqw = Wrappers.<FocusSupervisionAppointment>lambdaQuery()
            .eq(FocusSupervisionAppointment::getChildId, task.getChildId());
        if (fallbackStatus != null) {
            lqw.eq(FocusSupervisionAppointment::getStatus, fallbackStatus);
        } else {
            lqw.in(FocusSupervisionAppointment::getStatus, SUP_PENDING, SUP_CONFIRMED);
        }
        lqw.orderByDesc(FocusSupervisionAppointment::getCreateTime).orderByDesc(FocusSupervisionAppointment::getId)
            .last("limit 1");
        app = supervisionMapper.selectOne(lqw);
        if (app == null) {
            throw fallbackStatus == null
                ? new ServiceException("暂无可取消的督导预约", 404)
                : new ServiceException("暂无待处理的督导预约", 404);
        }
        return app;
    }

    private FocusHomeTaskCheckin latestCheckin(Long taskId) {
        List<FocusHomeTaskCheckin> list = TenantHelper.ignore(() -> checkinMapper.selectList(
            Wrappers.<FocusHomeTaskCheckin>lambdaQuery()
                .eq(FocusHomeTaskCheckin::getTaskId, taskId)
                .orderByDesc(FocusHomeTaskCheckin::getCheckinAt)
                .orderByDesc(FocusHomeTaskCheckin::getId)
                .last("limit 1")));
        return list.isEmpty() ? null : list.get(0);
    }

    private FocusHomeTaskVo toVo(FocusHomeTask task, boolean withDetail, boolean parentView, Map<String, Object> cache) {
        FocusHomeTaskVo vo = new FocusHomeTaskVo();
        vo.setId(task.getId());
        vo.setTaskNo(task.getTaskNo());
        vo.setChildId(task.getChildId());
        vo.setIepPlanId(task.getIepPlanId());
        vo.setGoalId(task.getGoalId());
        vo.setIssuerId(task.getIssuerId());
        vo.setIssuerName(queryUserName(task.getIssuerId()));
        vo.setSourceType(task.getSourceType());
        vo.setSourceLabel(SOURCE_LABEL.getOrDefault(StrUtil.blankToDefault(task.getSourceType(), ""), task.getSourceType()));
        vo.setTitle(task.getTitle());
        vo.setDescription(task.getDescription());
        List<String> mediaIds = parseStringList(task.getMediaIdsJson());
        vo.setMediaIds(mediaIds);
        vo.setImageIds(mediaIds.stream().filter(localMediaService::isImage).collect(Collectors.toList()));
        vo.setVideoIds(mediaIds.stream().filter(localMediaService::isVideo).collect(Collectors.toList()));
        vo.setFrequency(task.getFrequency());
        vo.setSuggestDurationMin(task.getSuggestDurationMin());
        vo.setDueDate(task.getDueDate());
        vo.setCheckinRequire(task.getCheckinRequire());
        vo.setBatchId(task.getBatchId());
        vo.setTemplateId(task.getTemplateId());
        vo.setDataSource(task.getDataSource());
        vo.setDataSourceLabel("6".equals(task.getDataSource()) ? "家庭" : task.getDataSource());
        vo.setCreateTime(task.getCreateTime());
        vo.setUpdateTime(task.getUpdateTime());

        Date now = new Date();
        String st = effectiveStatus(task, now);
        vo.setStatus(st);
        vo.setStatusLabel(TASK_STATUS_LABEL.getOrDefault(st, st));
        Date deadline = deadlineOf(task.getDueDate());
        Date lateDeadline = deadline == null ? null : new Date(deadline.getTime() + LATE_WINDOW_MS);
        vo.setDeadline(deadline);
        vo.setLateDeadline(lateDeadline);
        boolean lateWindow = deadline != null && now.after(deadline) && now.getTime() <= lateDeadline.getTime();
        vo.setLateWindow(lateWindow);
        boolean hasCheckin = !ST_PENDING.equals(st) && !ST_EXPIRED.equals(st) && !ST_CLOSED.equals(st);
        boolean canCheckin = (ST_PENDING.equals(st) || ST_EXPIRED.equals(st)) && deadline != null
            && now.getTime() <= lateDeadline.getTime() && !hasCheckin;
        vo.setCanCheckin(canCheckin);
        vo.setCanEdit(ST_PENDING.equals(st));
        vo.setCanClose(ST_PENDING.equals(st) || ST_WAIT_COMMENT.equals(st) || ST_EXPIRED.equals(st));
        vo.setCanComment(ST_WAIT_COMMENT.equals(st));

        // 儿童信息
        FocusChild child = childMapper( task.getChildId(), parentView);
        if (child != null) {
            vo.setChildNo(child.getChildNo());
            if (parentView) {
                vo.setChildNameMask(maskName(child.getName()));
            } else {
                vo.setChildName(child.getName());
                vo.setChildNameMask(maskName(child.getName()));
            }
        }
        // 目标 / 计划
        FocusIepGoal goal = task.getGoalId() == null ? null
            : (parentView ? TenantHelper.ignore(() -> goalMapper.selectById(task.getGoalId())) : goalMapper.selectById(task.getGoalId()));
        if (goal != null) {
            vo.setGoalNo(goal.getGoalNo());
            vo.setGoalDesc(goal.getGoalDesc());
        }
        FocusIepPlan plan = task.getIepPlanId() == null ? null
            : (parentView ? TenantHelper.ignore(() -> planMapper.selectById(task.getIepPlanId())) : planMapper.selectById(task.getIepPlanId()));
        if (plan != null) {
            vo.setPlanNo(plan.getPlanNo());
        }

        List<FocusHomeTaskCheckin> checkins = TenantHelper.ignore(() -> checkinMapper.selectList(
            Wrappers.<FocusHomeTaskCheckin>lambdaQuery()
                .eq(FocusHomeTaskCheckin::getTaskId, task.getId())
                .orderByDesc(FocusHomeTaskCheckin::getCheckinAt)
                .orderByDesc(FocusHomeTaskCheckin::getId)));
        List<FocusHomeTaskComment> comments = TenantHelper.ignore(() -> commentMapper.selectList(
            Wrappers.<FocusHomeTaskComment>lambdaQuery()
                .eq(FocusHomeTaskComment::getTaskId, task.getId())
                .orderByAsc(FocusHomeTaskComment::getCreateTime)
                .orderByAsc(FocusHomeTaskComment::getId)));
        vo.setCheckinCount(checkins.size());
        vo.setCommentCount(comments.size());
        if (!checkins.isEmpty()) {
            FocusHomeTaskCheckin latest = checkins.get(0);
            vo.setHasCheckin(true);
            vo.setCompletion(latest.getCompletion());
            vo.setCompletionLabel(COMPLETION_LABEL.getOrDefault(StrUtil.blankToDefault(latest.getCompletion(), ""), "完成"));
            vo.setCheckinAt(latest.getCheckinAt());
            vo.setIsLate("1".equals(latest.getIsLate()));
            vo.setLateFlag("1".equals(latest.getLateFlag()));
        } else {
            vo.setHasCheckin(false);
            vo.setIsLate(false);
            vo.setLateFlag(false);
        }
        vo.setCommented(comments.stream().anyMatch(c -> c.getAuthorId() != null && c.getAuthorId() > 0));

        if (parentView) {
            vo.setBound(true);
            vo.setConsentHomeTask(TenantHelper.ignore(() -> consentGuard.hasScope(task.getChildId(), FocusConstants.CONSENT_SCOPE_HOME_TASK)));
            vo.setConsentSupervision(TenantHelper.ignore(() -> consentGuard.hasScope(task.getChildId(), FocusConstants.CONSENT_SCOPE_SUPERVISION)));
        }

        if (withDetail) {
            List<FocusHomeTaskCheckinVo> checkinVos = new ArrayList<>();
            for (FocusHomeTaskCheckin c : checkins) {
                checkinVos.add(toCheckinVo(c, parentView));
            }
            vo.setCheckins(checkinVos);
            List<FocusHomeTaskCommentVo> commentVos = new ArrayList<>();
            for (FocusHomeTaskComment c : comments) {
                commentVos.add(toCommentVo(c, parentView));
            }
            vo.setComments(commentVos);
            List<FocusSupervisionAppointment> apps = TenantHelper.ignore(() -> supervisionMapper.selectList(
                Wrappers.<FocusSupervisionAppointment>lambdaQuery()
                    .eq(FocusSupervisionAppointment::getChildId, task.getChildId())
                    .orderByDesc(FocusSupervisionAppointment::getCreateTime)
                    .orderByDesc(FocusSupervisionAppointment::getId)
                    .last("limit 30")));
            List<FocusSupervisionAppointmentVo> appVos = new ArrayList<>();
            for (FocusSupervisionAppointment a : apps) {
                appVos.add(toAppointmentVo(a, parentView, cache));
            }
            vo.setAppointments(appVos);
        }
        return vo;
    }

    private FocusChild childMapper(Long childId, boolean ignoreTenant) {
        if (childId == null) {
            return null;
        }
        return ignoreTenant ? TenantHelper.ignore(() -> childMapper.selectById(childId)) : childMapper.selectById(childId);
    }

    private FocusHomeTaskCheckinVo toCheckinVo(FocusHomeTaskCheckin c, boolean parentView) {
        FocusHomeTaskCheckinVo vo = new FocusHomeTaskCheckinVo();
        vo.setId(c.getId());
        vo.setTaskId(c.getTaskId());
        vo.setGuardianId(c.getGuardianId());
        vo.setGuardianName(parentView ? "家长（我）" : maskGuardianName(c.getGuardianId()));
        vo.setCompletion(c.getCompletion());
        vo.setCompletionLabel(COMPLETION_LABEL.getOrDefault(StrUtil.blankToDefault(c.getCompletion(), ""), "完成"));
        vo.setContentText(c.getContentText());
        List<String> ids = parseStringList(c.getMediaIdsJson());
        vo.setMediaIds(ids);
        vo.setImageIds(ids.stream().filter(localMediaService::isImage).collect(Collectors.toList()));
        vo.setVideoIds(ids.stream().filter(localMediaService::isVideo).collect(Collectors.toList()));
        vo.setMediaDurationSec(c.getMediaDurationSec());
        vo.setCheckinAt(c.getCheckinAt());
        vo.setIsLate(c.getIsLate());
        vo.setLateFlag(c.getLateFlag());
        vo.setAuditRemark(c.getAuditRemark());
        vo.setCreateTime(c.getCreateTime());
        return vo;
    }

    private FocusHomeTaskCommentVo toCommentVo(FocusHomeTaskComment c, boolean parentView) {
        FocusHomeTaskCommentVo vo = new FocusHomeTaskCommentVo();
        vo.setId(c.getId());
        vo.setTaskId(c.getTaskId());
        vo.setCheckinId(c.getCheckinId());
        vo.setAuthorId(c.getAuthorId());
        boolean parentAuthor = c.getAuthorId() != null && c.getAuthorId() < 0;
        vo.setAuthorType(parentAuthor ? "parent" : "therapist");
        vo.setAuthorName(parentAuthor ? (parentView ? "家长（我）" : "家长") : StrUtil.blankToDefault(queryUserName(c.getAuthorId()), "治疗师"));
        vo.setContent(c.getContent());
        vo.setVoiceFileId(c.getVoiceFileId());
        vo.setCreateTime(c.getCreateTime());
        return vo;
    }

    private FocusSupervisionAppointmentVo toAppointmentVo(FocusSupervisionAppointment a, boolean maskChild,
                                                          Map<String, Object> cache) {
        FocusSupervisionAppointmentVo vo = new FocusSupervisionAppointmentVo();
        vo.setId(a.getId());
        vo.setGuardianId(a.getGuardianId());
        vo.setChildId(a.getChildId());
        FocusChild child = childMapper(a.getChildId(), true);
        if (child != null) {
            vo.setChildNameMask(maskName(child.getName()));
            if (!maskChild) {
                vo.setChildName(child.getName());
            }
        }
        vo.setPreferSlots(parseStringList(a.getPreferSlotsJson()));
        vo.setQuestionDesc(a.getQuestionDesc());
        String st = StrUtil.blankToDefault(a.getStatus(), SUP_PENDING);
        vo.setStatus(st);
        vo.setStatusLabel(SUP_STATUS_LABEL.getOrDefault(st, st));
        vo.setConfirmTime(a.getConfirmTime());
        vo.setWay(a.getWay());
        vo.setWayLabel(a.getWay() == null ? null : SUP_WAY_LABEL.getOrDefault(a.getWay(), a.getWay()));
        vo.setTherapistId(a.getTherapistId());
        vo.setTherapistName(a.getTherapistId() == null ? null : queryUserName(a.getTherapistId()));
        vo.setCancelReason(a.getCancelReason());
        vo.setCreateTime(a.getCreateTime());
        vo.setUpdateTime(a.getUpdateTime());
        return vo;
    }

    private String effectiveStatus(FocusHomeTask t, Date now) {
        String st = StrUtil.blankToDefault(t.getStatus(), ST_PENDING);
        if (!ST_PENDING.equals(st) && !ST_EXPIRED.equals(st)) {
            return st;
        }
        Date deadline = deadlineOf(t.getDueDate());
        if (deadline == null) {
            return st;
        }
        if (now.getTime() > deadline.getTime() + LATE_WINDOW_MS) {
            return ST_CLOSED;
        }
        if (ST_PENDING.equals(st) && now.after(deadline)) {
            return ST_EXPIRED;
        }
        return st;
    }

    private Date deadlineOf(LocalDate dueDate) {
        if (dueDate == null) {
            return null;
        }
        return Date.from(dueDate.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant());
    }

    private boolean isWithinLateWindow(FocusHomeTask t, Date now) {
        Date deadline = deadlineOf(t.getDueDate());
        return deadline != null && now.after(deadline) && now.getTime() <= deadline.getTime() + LATE_WINDOW_MS;
    }

    private List<String> parseStringList(String json) {
        if (StrUtil.isBlank(json)) {
            return new ArrayList<>();
        }
        try {
            List<String> list = JSONUtil.parseArray(json).toList(String.class);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<String> normalizeIds(List<String> ids) {
        if (ids == null) {
            return new ArrayList<>();
        }
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String id : ids) {
            if (StrUtil.isNotBlank(id)) {
                set.add(id.trim());
            }
        }
        return new ArrayList<>(set);
    }

    private Date parseDateTime(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        String v = value.trim().replace('T', ' ');
        for (String fmt : new String[]{"yyyy-MM-dd HH:mm", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd"}) {
            try {
                LocalDateTime ldt = "yyyy-MM-dd".equals(fmt)
                    ? LocalDate.parse(v, DateTimeFormatter.ofPattern(fmt)).atTime(9, 0)
                    : LocalDateTime.parse(v, DateTimeFormatter.ofPattern(fmt));
                return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
            } catch (DateTimeParseException ignored) {
                // try next
            }
        }
        return null;
    }

    private String queryUserName(Long userId) {
        if (userId == null || userId <= 0) {
            return null;
        }
        try {
            List<String> list = jdbcTemplate.query(
                "select coalesce(nullif(nick_name, ''), user_name) from sys_user where user_id = ? limit 1",
                (rs, i) -> rs.getString(1), userId);
            return list.isEmpty() ? null : list.get(0);
        } catch (Exception e) {
            return null;
        }
    }

    private String maskGuardianName(Long guardianId) {
        if (guardianId == null) {
            return "家长";
        }
        FocusFamilyGuardian g = TenantHelper.ignore(() -> guardianMapper.selectById(guardianId));
        if (g == null || StrUtil.isBlank(g.getName())) {
            return "家长";
        }
        return maskName(g.getName());
    }

    private static String maskName(String name) {
        if (StrUtil.isBlank(name)) {
            return "**";
        }
        String n = name.trim();
        return n.charAt(0) + "**";
    }

    private FocusFamilyGuardian requireGuardian(Long guardianId) {
        FocusFamilyGuardian g = guardianId == null ? null
            : TenantHelper.ignore(() -> guardianMapper.selectById(guardianId));
        if (g == null || !"1".equals(g.getStatus())) {
            throw FocusErrorCode.PARENT_ACCOUNT_INVALID.exception();
        }
        return g;
    }

    private List<FocusFamilyBinding> activeBindings(Long guardianId) {
        return TenantHelper.ignore(() -> bindingMapper.selectList(Wrappers.<FocusFamilyBinding>lambdaQuery()
            .eq(FocusFamilyBinding::getGuardianId, guardianId)
            .eq(FocusFamilyBinding::getStatus, "1")
            .orderByDesc(FocusFamilyBinding::getIsPrimary)
            .orderByDesc(FocusFamilyBinding::getBindAt)));
    }

    private FocusFamilyBinding requireBoundChild(Long guardianId, Long childId) {
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        for (FocusFamilyBinding b : activeBindings(guardianId)) {
            if (Objects.equals(b.getChildId(), childId)) {
                return b;
            }
        }
        throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
    }

    private String currentTenant() {
        try {
            String t = TenantHelper.getTenantId();
            return StrUtil.isBlank(t) ? FocusConstants.MASTER_TENANT : t;
        } catch (Exception e) {
            return FocusConstants.MASTER_TENANT;
        }
    }

    private void auditAdmin(String tenantId, String action, String objType, String objId, String objName,
                            String beforeJson, String afterJson, String reason) {
        auditRecorder.record(StrUtil.blankToDefault(tenantId, currentTenant()), "family", action, objType, objId,
            objName, beforeJson, afterJson, "1", null, reason);
    }

    private void auditParent(String tenantId, String action, String objType, String objId, String objName,
                             String beforeJson, String afterJson, String reason) {
        auditRecorder.recordParent(StrUtil.blankToDefault(tenantId, FocusConstants.MASTER_TENANT), "parent",
            action, objType, objId, objName, beforeJson, afterJson, "1", null, reason);
    }

    private TableDataInfo<FocusHomeTaskVo> emptyPage(PageQuery pq) {
        Page<FocusHomeTaskVo> empty = new Page<>(pq.getPageNum(), pq.getPageSize(), 0);
        empty.setRecords(new ArrayList<>());
        return TableDataInfo.build(empty);
    }
}

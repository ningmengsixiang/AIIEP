package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusIepGoal;
import org.dromara.focus.domain.FocusLevel;
import org.dromara.focus.domain.FocusSchedule;
import org.dromara.focus.domain.FocusTrainingPlan;
import org.dromara.focus.domain.bo.FocusScheduleAttendanceBo;
import org.dromara.focus.domain.bo.FocusScheduleBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusScheduleVo;
import org.dromara.focus.domain.vo.FocusScheduleWeekVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusIepGoalMapper;
import org.dromara.focus.mapper.FocusLevelMapper;
import org.dromara.focus.mapper.FocusScheduleMapper;
import org.dromara.focus.mapper.FocusTrainingPlanMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusScheduleService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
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
 * 排课与考勤服务实现（F5.2 / AC-09 / T17）。
 *
 * <ul>
 *   <li>周视图按周一至周日返回，儿童数据范围过滤（管理员全量，教师仅负责儿童）；</li>
 *   <li>关联训练计划项时自动带出儿童 / 实施人 / 地点，计划项须生效且无待确认目标变更，
 *       排课日期须在计划项周期内；</li>
 *   <li>同儿童同日同开始时间排课去重；考勤保留点名时间，可选校验并关联训练场次。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class FocusScheduleServiceImpl implements IFocusScheduleService {

    private static final Set<String> ATTENDANCE_VALUES = Set.of(FocusConstants.ATTENDANCE_NOT_YET,
        FocusConstants.ATTENDANCE_PRESENT, FocusConstants.ATTENDANCE_LATE,
        FocusConstants.ATTENDANCE_LEAVE, FocusConstants.ATTENDANCE_ABSENT);
    private static final DateTimeFormatter TIME_IN = DateTimeFormatter.ofPattern("H:mm");
    private static final DateTimeFormatter TIME_OUT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int AUDIT_JSON_MAX = 2000;

    private final FocusScheduleMapper scheduleMapper;
    private final FocusTrainingPlanMapper trainingPlanMapper;
    private final FocusChildMapper childMapper;
    private final FocusLevelMapper levelMapper;
    private final FocusIepGoalMapper goalMapper;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final JdbcTemplate jdbcTemplate;

    // ==================== 周视图 ====================

    @Override
    public FocusScheduleWeekVo queryWeek(String start, Long deptId, Long implementerId) {
        String tenantId = tenantId();
        LocalDate base = parseStartDate(start);
        LocalDate weekStart = base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        FocusScheduleWeekVo vo = new FocusScheduleWeekVo();
        vo.setWeekStart(weekStart);
        vo.setWeekEnd(weekEnd);

        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            vo.setTotal(0);
            vo.setCheckedCount(0);
            vo.setPresentCount(0);
            return vo;
        }
        List<FocusSchedule> schedules = scheduleMapper.selectList(Wrappers.<FocusSchedule>lambdaQuery()
            .eq(FocusSchedule::getTenantId, tenantId)
            .eq(FocusSchedule::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .ge(FocusSchedule::getPlanDate, weekStart)
            .le(FocusSchedule::getPlanDate, weekEnd)
            .eq(implementerId != null, FocusSchedule::getImplementerId, implementerId)
            .orderByAsc(FocusSchedule::getPlanDate)
            .orderByAsc(FocusSchedule::getStartTime)
            .orderByAsc(FocusSchedule::getId));
        if (CollUtil.isEmpty(schedules)) {
            vo.setTotal(0);
            vo.setCheckedCount(0);
            vo.setPresentCount(0);
            return vo;
        }

        Set<Long> childIds = schedules.stream().map(FocusSchedule::getChildId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, FocusChild> childMap = childIds.isEmpty() ? Map.of() : childMapper.selectList(
                Wrappers.<FocusChild>lambdaQuery()
                    .eq(FocusChild::getTenantId, tenantId)
                    .in(FocusChild::getId, childIds))
            .stream().collect(Collectors.toMap(FocusChild::getId, c -> c, (a, b) -> a));
        Set<Long> allowedChildIds = new LinkedHashSet<>();
        for (FocusChild child : childMap.values()) {
            if (visible != null && !visible.contains(child.getId())) {
                continue;
            }
            if (deptId != null && !Objects.equals(child.getDeptId(), deptId)) {
                continue;
            }
            allowedChildIds.add(child.getId());
        }
        if (allowedChildIds.isEmpty()) {
            vo.setTotal(0);
            vo.setCheckedCount(0);
            vo.setPresentCount(0);
            return vo;
        }

        Set<Long> itemIds = schedules.stream().map(FocusSchedule::getPlanItemId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, FocusTrainingPlan> itemMap = itemIds.isEmpty() ? Map.of() : trainingPlanMapper.selectList(
                Wrappers.<FocusTrainingPlan>lambdaQuery()
                    .eq(FocusTrainingPlan::getTenantId, tenantId)
                    .in(FocusTrainingPlan::getId, itemIds)
                    .eq(FocusTrainingPlan::getDelFlag, FocusConstants.DEL_FLAG_NORMAL))
            .stream().collect(Collectors.toMap(FocusTrainingPlan::getId, i -> i, (a, b) -> a));
        Set<Long> levelIds = itemMap.values().stream().map(FocusTrainingPlan::getLevelId)
            .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, FocusLevel> levelMap = levelIds.isEmpty() ? Map.of() : levelMapper.selectList(
                Wrappers.<FocusLevel>lambdaQuery()
                    .eq(FocusLevel::getTenantId, tenantId)
                    .in(FocusLevel::getId, levelIds))
            .stream().collect(Collectors.toMap(FocusLevel::getId, l -> l, (a, b) -> a));
        Set<Long> goalIds = itemMap.values().stream().map(FocusTrainingPlan::getGoalId)
            .filter(id -> id != null && id > 0).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, FocusIepGoal> goalMap = goalIds.isEmpty() ? Map.of() : goalMapper.selectList(
                Wrappers.<FocusIepGoal>lambdaQuery()
                    .eq(FocusIepGoal::getTenantId, tenantId)
                    .in(FocusIepGoal::getId, goalIds))
            .stream().collect(Collectors.toMap(FocusIepGoal::getId, g -> g, (a, b) -> a));
        Set<Long> userIds = schedules.stream().map(FocusSchedule::getImplementerId).filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        for (FocusTrainingPlan item : itemMap.values()) {
            if (item.getImplementerId() != null) {
                userIds.add(item.getImplementerId());
            }
        }
        Map<Long, String> userNames = userNames(tenantId, userIds);

        List<FocusScheduleVo> items = new ArrayList<>();
        int checked = 0;
        int present = 0;
        for (FocusSchedule schedule : schedules) {
            if (!allowedChildIds.contains(schedule.getChildId())) {
                continue;
            }
            FocusScheduleVo row = BeanUtil.copyProperties(schedule, FocusScheduleVo.class);
            FocusChild child = childMap.get(schedule.getChildId());
            if (child != null) {
                row.setChildNo(child.getChildNo());
                row.setChildName(child.getName());
                row.setDeptId(child.getDeptId());
            }
            FocusTrainingPlan item = schedule.getPlanItemId() == null ? null : itemMap.get(schedule.getPlanItemId());
            if (item != null) {
                row.setPlanItemNo(item.getPlanItemNo());
                row.setLevelId(item.getLevelId());
                FocusLevel level = levelMap.get(item.getLevelId());
                if (level != null) {
                    row.setLevelName(level.getLevelName());
                }
                if (item.getGoalId() != null && item.getGoalId() > 0) {
                    FocusIepGoal goal = goalMap.get(item.getGoalId());
                    if (goal != null) {
                        row.setGoalDesc(goal.getGoalDesc());
                    }
                } else {
                    row.setActivityDesc(item.getActivityDesc());
                }
                if (row.getImplementerId() == null) {
                    row.setImplementerId(item.getImplementerId());
                }
            }
            row.setImplementerName(userNames.get(row.getImplementerId()));
            if (!FocusConstants.ATTENDANCE_NOT_YET.equals(schedule.getAttendance())
                && StrUtil.isNotBlank(schedule.getAttendance())) {
                checked++;
            }
            if (FocusConstants.ATTENDANCE_PRESENT.equals(schedule.getAttendance())
                || FocusConstants.ATTENDANCE_LATE.equals(schedule.getAttendance())) {
                present++;
            }
            items.add(row);
        }
        vo.setItems(items);
        vo.setTotal(items.size());
        vo.setCheckedCount(checked);
        vo.setPresentCount(present);
        return vo;
    }

    // ==================== 排课新增 / 修改 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addSchedule(FocusScheduleBo bo) {
        String tenantId = tenantId();
        if (bo == null) {
            throw new ServiceException("排课信息不能为空", 400);
        }
        LocalDate planDate = requireDate(bo.getPlanDate());
        String startTime = normalizeTime(bo.getStartTime(), "开始时间");
        String endTime = normalizeTime(bo.getEndTime(), "结束时间");
        validateTimeRange(startTime, endTime);

        FocusTrainingPlan item = null;
        Long childId = bo.getChildId();
        if (bo.getPlanItemId() != null) {
            item = requirePlanItem(tenantId, bo.getPlanItemId());
            validatePlanItemForSchedule(item, planDate, null, true);
            if (childId != null && !Objects.equals(childId, item.getChildId())) {
                throw new ServiceException("排课儿童与训练计划项不一致", 400);
            }
            childId = item.getChildId();
        }
        if (childId == null) {
            throw new ServiceException("儿童不能为空", 400);
        }
        FocusChild child = requireChild(tenantId, childId);
        scopeService.assertAccess(child);

        Long implementerId = bo.getImplementerId();
        if (implementerId == null && item != null) {
            implementerId = item.getImplementerId();
        }
        validateImplementer(tenantId, implementerId);
        String place = StrUtil.trimToNull(bo.getPlace());
        if (place == null && item != null) {
            place = item.getPlace();
        }
        place = trimSize(place, "地点", 50);
        String remark = trimSize(bo.getRemark(), "备注", 500);
        ensureScheduleUnique(tenantId, childId, planDate, startTime, null);

        Date now = new Date();
        FocusSchedule entity = new FocusSchedule();
        entity.setTenantId(tenantId);
        entity.setChildId(childId);
        entity.setPlanItemId(item == null ? null : item.getId());
        entity.setPlanDate(planDate);
        entity.setStartTime(startTime);
        entity.setEndTime(endTime);
        entity.setImplementerId(implementerId);
        entity.setPlace(place);
        entity.setAttendance(FocusConstants.ATTENDANCE_NOT_YET);
        entity.setRemark(remark);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        scheduleMapper.insert(entity);

        auditRecorder.record(tenantId, "training", "add", "schedule", String.valueOf(entity.getId()),
            scheduleName(child, planDate, startTime), null, snapshotJson(entity), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editSchedule(FocusScheduleBo bo) {
        String tenantId = tenantId();
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("排课ID不能为空", 400);
        }
        FocusSchedule existing = requireSchedule(tenantId, bo.getId());
        FocusChild oldChild = requireChild(tenantId, existing.getChildId());
        scopeService.assertAccess(oldChild);
        LocalDate planDate = requireDate(bo.getPlanDate());
        String startTime = normalizeTime(bo.getStartTime(), "开始时间");
        String endTime = normalizeTime(bo.getEndTime(), "结束时间");
        validateTimeRange(startTime, endTime);

        if (StrUtil.isNotBlank(existing.getSessionId())
            && ((bo.getChildId() != null && !Objects.equals(bo.getChildId(), existing.getChildId()))
            || !Objects.equals(bo.getPlanItemId(), existing.getPlanItemId()))) {
            throw new ServiceException("排课已关联训练场次，不可更换儿童或计划项", 400);
        }

        FocusTrainingPlan item = null;
        Long childId = bo.getChildId() == null ? existing.getChildId() : bo.getChildId();
        if (bo.getPlanItemId() != null) {
            item = requirePlanItem(tenantId, bo.getPlanItemId());
            validatePlanItemForSchedule(item, planDate, existing.getPlanItemId(), false);
            if (!Objects.equals(childId, item.getChildId())) {
                throw new ServiceException("排课儿童与训练计划项不一致", 400);
            }
        }
        if (!Objects.equals(childId, existing.getChildId())) {
            FocusChild newChild = requireChild(tenantId, childId);
            scopeService.assertAccess(newChild);
        }
        FocusChild child = requireChild(tenantId, childId);
        scopeService.assertAccess(child);

        Long implementerId = bo.getImplementerId() == null ? existing.getImplementerId() : bo.getImplementerId();
        validateImplementer(tenantId, implementerId);
        String place = trimSize(bo.getPlace(), "地点", 50);
        String remark = trimSize(bo.getRemark(), "备注", 500);
        ensureScheduleUnique(tenantId, childId, planDate, startTime, existing.getId());

        String beforeJson = snapshotJson(existing);
        Date now = new Date();
        int rows = scheduleMapper.update(new FocusSchedule(), Wrappers.<FocusSchedule>lambdaUpdate()
            .eq(FocusSchedule::getId, existing.getId())
            .eq(FocusSchedule::getTenantId, tenantId)
            .eq(FocusSchedule::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusSchedule::getChildId, childId)
            .set(FocusSchedule::getPlanItemId, item == null ? null : item.getId())
            .set(FocusSchedule::getPlanDate, planDate)
            .set(FocusSchedule::getStartTime, startTime)
            .set(FocusSchedule::getEndTime, endTime)
            .set(FocusSchedule::getImplementerId, implementerId)
            .set(FocusSchedule::getPlace, place)
            .set(FocusSchedule::getRemark, remark)
            .set(FocusSchedule::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("排课不存在或已删除", 404);
        }
        existing.setChildId(childId);
        existing.setPlanItemId(item == null ? null : item.getId());
        existing.setPlanDate(planDate);
        existing.setStartTime(startTime);
        existing.setEndTime(endTime);
        existing.setImplementerId(implementerId);
        existing.setPlace(place);
        existing.setRemark(remark);
        existing.setUpdateTime(now);
        auditRecorder.record(tenantId, "training", "edit", "schedule", String.valueOf(existing.getId()),
            scheduleName(child, planDate, startTime), truncateJson(beforeJson), snapshotJson(existing),
            "1", null);
    }

    // ==================== 考勤 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordAttendance(Long id, FocusScheduleAttendanceBo bo) {
        String tenantId = tenantId();
        if (id == null) {
            throw new ServiceException("排课ID不能为空", 400);
        }
        FocusSchedule existing = requireSchedule(tenantId, id);
        FocusChild child = requireChild(tenantId, existing.getChildId());
        scopeService.assertAccess(child);
        if (bo == null || StrUtil.isBlank(bo.getAttendance())) {
            throw new ServiceException("考勤状态不能为空", 400);
        }
        String attendance = StrUtil.trim(bo.getAttendance());
        if (!ATTENDANCE_VALUES.contains(attendance)) {
            throw new ServiceException("考勤状态不合法（0未到 1到场 2迟到 3请假 4缺勤）", 400);
        }
        String sessionId = null;
        if (StrUtil.isNotBlank(bo.getSessionId())) {
            sessionId = StrUtil.trim(bo.getSessionId());
            if (sessionId.length() > 64) {
                throw new ServiceException("训练场次ID不能超过 64 字符", 400);
            }
            Integer count = jdbcTemplate.queryForObject(
                "select count(*) from focus_training_session where tenant_id = ? and session_id = ? and child_id = ?",
                Integer.class, tenantId, sessionId, existing.getChildId());
            if (count == null || count == 0) {
                throw new ServiceException("训练场次不存在或不属于该儿童", 400);
            }
        } else {
            sessionId = existing.getSessionId();
        }
        String beforeJson = snapshotJson(existing);
        Date now = new Date();
        int rows = scheduleMapper.update(new FocusSchedule(), Wrappers.<FocusSchedule>lambdaUpdate()
            .eq(FocusSchedule::getId, id)
            .eq(FocusSchedule::getTenantId, tenantId)
            .eq(FocusSchedule::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusSchedule::getAttendance, attendance)
            .set(FocusSchedule::getCheckTime, now)
            .set(FocusSchedule::getSessionId, sessionId)
            .set(FocusSchedule::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("排课不存在或已删除", 404);
        }
        existing.setAttendance(attendance);
        existing.setCheckTime(now);
        existing.setSessionId(sessionId);
        existing.setUpdateTime(now);
        auditRecorder.record(tenantId, "training", "attendance", "schedule", String.valueOf(id),
            scheduleName(child, existing.getPlanDate(), existing.getStartTime()),
            truncateJson(beforeJson), snapshotJson(existing), "1", null);
    }

    // ==================== 校验与辅助 ====================

    private void validatePlanItemForSchedule(FocusTrainingPlan item, LocalDate planDate, Long existingItemId,
                                             boolean creating) {
        boolean sameAsExisting = existingItemId != null && Objects.equals(existingItemId, item.getId());
        if (creating || !sameAsExisting) {
            if (!FocusConstants.TRAINING_PLAN_STATUS_ACTIVE.equals(item.getStatus())) {
                throw new ServiceException("仅生效的训练计划项可排课", 40904);
            }
            if (FocusConstants.CHANGE_FLAG_YES.equals(item.getChangeFlag())) {
                throw new ServiceException("训练计划项目标变更待确认，请先处理", 40904);
            }
        }
        if (item.getStartDate() != null && planDate.isBefore(item.getStartDate())) {
            throw new ServiceException("排课日期不能早于训练计划项开始日期", 400);
        }
        if (item.getEndDate() != null && planDate.isAfter(item.getEndDate())) {
            throw new ServiceException("排课日期不能晚于训练计划项结束日期", 400);
        }
    }

    private void ensureScheduleUnique(String tenantId, Long childId, LocalDate planDate, String startTime,
                                      Long excludeId) {
        Long count = scheduleMapper.selectCount(Wrappers.<FocusSchedule>lambdaQuery()
            .eq(FocusSchedule::getTenantId, tenantId)
            .eq(FocusSchedule::getChildId, childId)
            .eq(FocusSchedule::getPlanDate, planDate)
            .eq(FocusSchedule::getStartTime, startTime)
            .eq(FocusSchedule::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .ne(excludeId != null, FocusSchedule::getId, excludeId));
        if (count != null && count > 0) {
            throw new ServiceException("该儿童在所选日期与开始时间已有排课", 400);
        }
    }

    private FocusSchedule requireSchedule(String tenantId, Long id) {
        FocusSchedule schedule = scheduleMapper.selectOne(Wrappers.<FocusSchedule>lambdaQuery()
            .eq(FocusSchedule::getTenantId, tenantId)
            .eq(FocusSchedule::getId, id)
            .eq(FocusSchedule::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (schedule == null) {
            throw new ServiceException("排课不存在", 404);
        }
        return schedule;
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

    private FocusChild requireChild(String tenantId, Long childId) {
        FocusChild child = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId));
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        return child;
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

    private LocalDate parseStartDate(String raw) {
        if (StrUtil.isBlank(raw)) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new ServiceException("周起始日期格式应为 yyyy-MM-dd", 400);
        }
    }

    private LocalDate requireDate(LocalDate date) {
        if (date == null) {
            throw new ServiceException("排课日期不能为空", 400);
        }
        return date;
    }

    private String normalizeTime(String raw, String label) {
        if (StrUtil.isBlank(raw)) {
            throw new ServiceException(label + "不能为空", 400);
        }
        try {
            LocalTime time = LocalTime.parse(raw.trim(), TIME_IN);
            return time.format(TIME_OUT);
        } catch (DateTimeParseException e) {
            throw new ServiceException(label + "格式应为 HH:mm", 400);
        }
    }

    private void validateTimeRange(String startTime, String endTime) {
        LocalTime start = LocalTime.parse(startTime, TIME_OUT);
        LocalTime end = LocalTime.parse(endTime, TIME_OUT);
        if (!end.isAfter(start)) {
            throw new ServiceException("结束时间必须晚于开始时间", 400);
        }
    }

    private String trimSize(String value, String label, int maxLen) {
        String text = StrUtil.trimToNull(value);
        if (text != null && text.length() > maxLen) {
            throw new ServiceException(label + "不能超过 " + maxLen + " 字", 400);
        }
        return text;
    }

    private String scheduleName(FocusChild child, LocalDate date, String startTime) {
        String name = child == null ? null : child.getName();
        return StrUtil.subPre(StrUtil.blankToDefault(name, "儿童") + " " + date + " " + StrUtil.nullToEmpty(startTime), 100);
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
}
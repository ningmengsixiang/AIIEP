package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusDashboardOrgVo;
import org.dromara.focus.domain.vo.FocusDashboardWorkloadVo;
import org.dromara.focus.service.IFocusDashboardService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 数据看板服务实现（F11.1 机构看板 / F11.2 教师工作量 / T23）。
 *
 * <p>指标口径：</p>
 * <ul>
 *   <li>在册儿童数：非删除且状态为在训 / 暂停（1 / 2）的儿童；</li>
 *   <li>本周训练人次：本周一至周日状态为完成（1）的训练场次；</li>
 *   <li>出勤率：本周排课中到场 + 迟到 / 已点名考勤（1 / 2 / 3 / 4）；</li>
 *   <li>评估完成率：在册儿童中至少有一次已完成复核评估的比例；</li>
 *   <li>IEP / IRP 覆盖率：在册儿童中存在当前生效计划（3 / 4 / 5）的比例；</li>
 *   <li>目标达成率：已确认阶段评量明细中「达成」/（达成 + 部分达成 + 未达成）；</li>
 *   <li>报告签发数：状态为已签发（2）的报告总数；</li>
 *   <li>教师工作量按所选周期统计：个案数、已完成评估数、完成训练场次数与分钟数、报告数、排课出勤率。</li>
 * </ul>
 * <p>数据范围：管理员看全机构，非管理员仅看自己负责儿童（工作量仅看本人）。</p>
 *
 * @author aiep-focus
 */
@Service
@RequiredArgsConstructor
public class FocusDashboardServiceImpl implements IFocusDashboardService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final JdbcTemplate jdbcTemplate;
    private final ChildScopeService scopeService;

    @Override
    public FocusDashboardOrgVo org() {
        String tenantId = LoginHelper.getTenantId();
        FocusDashboardOrgVo vo = new FocusDashboardOrgVo();
        vo.setGeneratedAt(new Date());
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        vo.setWeekStart(weekStart.format(DATE_FMT));
        vo.setWeekEnd(weekEnd.format(DATE_FMT));
        String orgName = jdbcTemplate.query("select org_name from focus_org_profile where tenant_id = ? limit 1",
            rs -> rs.next() ? rs.getString(1) : null, tenantId);
        vo.setOrgName(StrUtil.blankToDefault(orgName, "本机构"));

        List<Long> visible = scopeService.listVisibleChildIds();
        boolean noVisible = visible != null && visible.isEmpty();
        if (noVisible) {
            vo.setChildCount(0);
            vo.setWeekTrainingCount(0);
            vo.setAttendanceRate(pct(0, 0));
            vo.setAssessmentCompletionRate(pct(0, 0));
            vo.setIepCoverageRate(pct(0, 0));
            vo.setGoalAchievementRate(pct(0, 0));
            vo.setReportSignedCount(0);
            vo.setRescueActiveCount(0);
            vo.setMonthServiceCount(0);
            vo.setSettlementPendingCount(0);
            vo.setWeeklyTrend(weeklyTrend(tenantId, visible, weekStart));
            return vo;
        }
        LocalDateTime weekStartDt = weekStart.atStartOfDay();
        LocalDateTime nextWeekDt = weekStart.plusDays(7).atStartOfDay();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.with(TemporalAdjusters.lastDayOfMonth());

        int childCount = count("select count(*) from focus_child c where c.tenant_id = ? and c.del_flag = '0' "
            + "and c.status in ('1','2')" + childCond("c.id", visible, new ArrayList<>()), argsOf(tenantId, visible));
        vo.setChildCount(childCount);

        List<Object> sessionArgs = new ArrayList<>();
        sessionArgs.add(tenantId);
        sessionArgs.add(Timestamp.valueOf(weekStartDt));
        sessionArgs.add(Timestamp.valueOf(nextWeekDt));
        String sessionCond = childCond("child_id", visible, sessionArgs);
        vo.setWeekTrainingCount(count("select count(*) from focus_training_session where tenant_id = ? "
            + "and status = '1' and start_time >= ? and start_time < ?" + sessionCond, sessionArgs));

        List<Object> attArgs = new ArrayList<>();
        attArgs.add(tenantId);
        attArgs.add(weekStart);
        attArgs.add(weekEnd);
        String attCond = childCond("child_id", visible, attArgs);
        Map<String, Object> att = jdbcTemplate.queryForMap(
            "select count(*) as total, coalesce(sum(case when attendance in ('1','2') then 1 else 0 end), 0) as attended "
                + "from focus_schedule where tenant_id = ? and del_flag = '0' and plan_date between ? and ?" + attCond,
            attArgs.toArray());
        vo.setAttendanceRate(pct(longVal(att.get("attended")), longVal(att.get("total"))));

        List<Object> assessArgs = new ArrayList<>();
        assessArgs.add(tenantId);
        String assessCond = childCond("c.id", visible, assessArgs);
        int assessed = count("select count(*) from focus_child c where c.tenant_id = ? and c.del_flag = '0' "
            + "and c.status in ('1','2')" + assessCond
            + " and exists (select 1 from focus_assessment a where a.tenant_id = c.tenant_id "
            + "and a.child_id = c.id and a.del_flag = '0' and a.status = '3')", assessArgs);
        vo.setAssessmentCompletionRate(pct(assessed, childCount));

        List<Object> planArgs = new ArrayList<>();
        planArgs.add(tenantId);
        String planCond = childCond("c.id", visible, planArgs);
        int covered = count("select count(*) from focus_child c where c.tenant_id = ? and c.del_flag = '0' "
            + "and c.status in ('1','2')" + planCond
            + " and exists (select 1 from focus_iep_plan p where p.tenant_id = c.tenant_id "
            + "and p.child_id = c.id and p.del_flag = '0' and p.is_current = '1' and p.status in ('3','4','5'))",
            planArgs);
        vo.setIepCoverageRate(pct(covered, childCount));

        List<Object> goalArgs = new ArrayList<>();
        goalArgs.add(tenantId);
        String goalCond = childCond("r.child_id", visible, goalArgs);
        Map<String, Object> goals = jdbcTemplate.queryForMap(
            "select coalesce(sum(case when i.achieve_level = '1' then 1 else 0 end), 0) as achieved, count(*) as total "
                + "from focus_stage_review_item i join focus_stage_review r on r.id = i.review_id "
                + "and r.tenant_id = i.tenant_id where i.tenant_id = ? and r.del_flag = '0' and r.status = '2' "
                + "and i.achieve_level in ('1','2','3')" + goalCond, goalArgs.toArray());
        vo.setGoalAchievementRate(pct(longVal(goals.get("achieved")), longVal(goals.get("total"))));

        List<Object> reportArgs = new ArrayList<>();
        reportArgs.add(tenantId);
        String reportCond = childCond("child_id", visible, reportArgs);
        vo.setReportSignedCount(count("select count(*) from focus_report where tenant_id = ? "
            + "and del_flag = '0' and status = '2'" + reportCond, reportArgs));

        List<Object> rescueArgs = new ArrayList<>();
        rescueArgs.add(tenantId);
        String rescueCond = childCond("child_id", visible, rescueArgs);
        vo.setRescueActiveCount(count("select count(*) from focus_rescue_record where tenant_id = ? "
            + "and del_flag = '0' and status in ('2','3','4')" + rescueCond, rescueArgs));

        List<Object> svcArgs = new ArrayList<>();
        svcArgs.add(tenantId);
        svcArgs.add(monthStart);
        svcArgs.add(monthEnd);
        String svcCond = childCond("child_id", visible, svcArgs);
        vo.setMonthServiceCount(count("select count(*) from focus_service_log where tenant_id = ? "
            + "and del_flag = '0' and service_date between ? and ?" + svcCond, svcArgs));

        List<Object> stArgs = new ArrayList<>();
        stArgs.add(tenantId);
        String stCond = childCond("child_id", visible, stArgs);
        vo.setSettlementPendingCount(count("select count(*) from focus_settlement where tenant_id = ? "
            + "and del_flag = '0' and status = '0'" + stCond, stArgs));

        vo.setWeeklyTrend(weeklyTrend(tenantId, visible, weekStart));
        return vo;
    }

    private List<FocusDashboardOrgVo.WeeklyPoint> weeklyTrend(String tenantId, List<Long> visible,
                                                              LocalDate currentWeekStart) {
        List<FocusDashboardOrgVo.WeeklyPoint> points = new ArrayList<>();
        for (int i = 7; i >= 0; i--) {
            LocalDate ws = currentWeekStart.minusWeeks(i);
            LocalDate we = ws.plusDays(6);
            LocalDateTime startDt = ws.atStartOfDay();
            LocalDateTime endDt = ws.plusDays(7).atStartOfDay();
            List<Object> sArgs = new ArrayList<>();
            sArgs.add(tenantId);
            sArgs.add(Timestamp.valueOf(startDt));
            sArgs.add(Timestamp.valueOf(endDt));
            String sCond = childCond("child_id", visible, sArgs);
            int sessions = count("select count(*) from focus_training_session where tenant_id = ? "
                + "and status = '1' and start_time >= ? and start_time < ?" + sCond, sArgs);
            List<Object> aArgs = new ArrayList<>();
            aArgs.add(tenantId);
            aArgs.add(ws);
            aArgs.add(we);
            String aCond = childCond("child_id", visible, aArgs);
            Map<String, Object> att = jdbcTemplate.queryForMap(
                "select count(*) as total, coalesce(sum(case when attendance in ('1','2') then 1 else 0 end), 0) as attended "
                    + "from focus_schedule where tenant_id = ? and del_flag = '0' and plan_date between ? and ?" + aCond,
                aArgs.toArray());
            FocusDashboardOrgVo.WeeklyPoint p = new FocusDashboardOrgVo.WeeklyPoint();
            p.setWeekStart(ws.format(DATE_FMT));
            p.setWeekEnd(we.format(DATE_FMT));
            p.setSessionCount(sessions);
            p.setAttendanceRate(pct(longVal(att.get("attended")), longVal(att.get("total"))));
            points.add(p);
        }
        return points;
    }

    @Override
    public FocusDashboardWorkloadVo workload(String from, String to, Long userId) {
        String tenantId = LoginHelper.getTenantId();
        LocalDate toDate = parseDate(to, "结束日期");
        if (toDate == null) {
            toDate = LocalDate.now();
        }
        LocalDate fromDate = parseDate(from, "开始日期");
        if (fromDate == null) {
            fromDate = toDate.withDayOfMonth(1);
        }
        if (fromDate.isAfter(toDate)) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("开始日期不能晚于结束日期");
        }
        if (ChronoUnit.DAYS.between(fromDate, toDate) > 366) {
            throw new ServiceException("统计区间不能超过一年", 400);
        }
        LocalDateTime fromDt = fromDate.atStartOfDay();
        LocalDateTime toDt = toDate.plusDays(1).atStartOfDay();

        FocusDashboardWorkloadVo vo = new FocusDashboardWorkloadVo();
        vo.setFrom(fromDate.format(DATE_FMT));
        vo.setTo(toDate.format(DATE_FMT));
        vo.setGeneratedAt(new Date());

        boolean admin = scopeService.isAdmin();
        LinkedHashSet<Long> candidateIds = new LinkedHashSet<>();
        if (!admin) {
            candidateIds.add(LoginHelper.getUserId());
        } else if (userId != null) {
            candidateIds.add(userId);
        } else {
            candidateIds.addAll(jdbcTemplate.queryForList(
                "select distinct cm.user_id from focus_child_member cm join focus_child c on c.id = cm.child_id "
                    + "and c.tenant_id = cm.tenant_id and c.del_flag = '0' where cm.tenant_id = ? "
                    + "and cm.del_flag = '0' and cm.user_id is not null", Long.class, tenantId));
            candidateIds.addAll(jdbcTemplate.queryForList(
                "select distinct assessor_id from focus_assessment where tenant_id = ? and del_flag = '0' "
                    + "and assess_date between ? and ? and assessor_id is not null",
                Long.class, tenantId, fromDate, toDate));
            candidateIds.addAll(jdbcTemplate.queryForList(
                "select distinct operator_id from focus_training_session where tenant_id = ? "
                    + "and start_time >= ? and start_time < ? and operator_id is not null",
                Long.class, tenantId, Timestamp.valueOf(fromDt), Timestamp.valueOf(toDt)));
            candidateIds.addAll(jdbcTemplate.queryForList(
                "select distinct signed_by from focus_report where tenant_id = ? and del_flag = '0' "
                    + "and signed_at >= ? and signed_at < ? and signed_by is not null",
                Long.class, tenantId, Timestamp.valueOf(fromDt), Timestamp.valueOf(toDt)));
            candidateIds.addAll(jdbcTemplate.queryForList(
                "select distinct create_by from focus_report where tenant_id = ? and del_flag = '0' "
                    + "and create_time >= ? and create_time < ? and create_by is not null",
                Long.class, tenantId, Timestamp.valueOf(fromDt), Timestamp.valueOf(toDt)));
            candidateIds.addAll(jdbcTemplate.queryForList(
                "select distinct primary_user_id from focus_child where tenant_id = ? and del_flag = '0' "
                    + "and primary_user_id is not null", Long.class, tenantId));
        }

        List<FocusDashboardWorkloadVo.TeacherWorkload> teachers = new ArrayList<>();
        if (!candidateIds.isEmpty()) {
            List<Map<String, Object>> users = loadUsers(tenantId, candidateIds);
            Set<Long> existing = users.stream().map(u -> longVal(u.get("user_id"))).collect(Collectors.toSet());
            if (userId != null && !existing.contains(userId)) {
                throw new ServiceException("教师不存在", 404);
            }
            Map<Long, String> roleMap = roleNames(users);
            for (Map<String, Object> u : users) {
                Long uid = longVal(u.get("user_id"));
                FocusDashboardWorkloadVo.TeacherWorkload t = new FocusDashboardWorkloadVo.TeacherWorkload();
                t.setUserId(uid);
                t.setUserName((String) u.get("user_name"));
                t.setNickName((String) u.get("nick_name"));
                t.setRoleNames(roleMap.getOrDefault(uid, ""));
                t.setChildCount(count("select count(distinct cm.child_id) from focus_child_member cm "
                    + "join focus_child c on c.id = cm.child_id and c.tenant_id = cm.tenant_id "
                    + "and c.del_flag = '0' and c.status in ('1','2') "
                    + "where cm.tenant_id = ? and cm.del_flag = '0' and cm.user_id = ?", List.of(tenantId, uid)));
                t.setAssessmentCount(count("select count(*) from focus_assessment where tenant_id = ? "
                    + "and assessor_id = ? and del_flag = '0' and status = '3' and assess_date between ? and ?",
                    List.of(tenantId, uid, fromDate, toDate)));
                Map<String, Object> sess = jdbcTemplate.queryForMap(
                    "select count(*) as cnt, coalesce(round(sum(duration_sec) / 60), 0) as mins "
                        + "from focus_training_session where tenant_id = ? and operator_id = ? and status = '1' "
                        + "and start_time >= ? and start_time < ?",
                    tenantId, uid, Timestamp.valueOf(fromDt), Timestamp.valueOf(toDt));
                t.setSessionCount(intVal(sess.get("cnt")));
                t.setTotalMinutes(intVal(sess.get("mins")));
                t.setReportCount(count("select count(*) from focus_report where tenant_id = ? and del_flag = '0' "
                    + "and ((create_by = ? and create_time >= ? and create_time < ?) "
                    + "or (signed_by = ? and signed_at >= ? and signed_at < ?))",
                    List.of(tenantId, uid, Timestamp.valueOf(fromDt), Timestamp.valueOf(toDt),
                        uid, Timestamp.valueOf(fromDt), Timestamp.valueOf(toDt))));
                Map<String, Object> att = jdbcTemplate.queryForMap(
                    "select count(*) as total, coalesce(sum(case when attendance in ('1','2') then 1 else 0 end), 0) as attended "
                        + "from focus_schedule where tenant_id = ? and implementer_id = ? and del_flag = '0' "
                        + "and plan_date between ? and ?", tenantId, uid, fromDate, toDate);
                t.setAttendanceRate(pct(longVal(att.get("attended")), longVal(att.get("total"))));
                teachers.add(t);
            }
        }
        teachers.sort((a, b) -> {
            int c = Integer.compare(intVal(b.getSessionCount()), intVal(a.getSessionCount()));
            if (c != 0) {
                return c;
            }
            c = Integer.compare(intVal(b.getAssessmentCount()), intVal(a.getAssessmentCount()));
            if (c != 0) {
                return c;
            }
            c = Integer.compare(intVal(b.getReportCount()), intVal(a.getReportCount()));
            if (c != 0) {
                return c;
            }
            return Long.compare(a.getUserId(), b.getUserId());
        });
        int totalSessions = 0;
        int totalMinutes = 0;
        for (FocusDashboardWorkloadVo.TeacherWorkload t : teachers) {
            totalSessions += intVal(t.getSessionCount());
            totalMinutes += intVal(t.getTotalMinutes());
        }
        vo.setTeacherCount(teachers.size());
        vo.setTotalSessionCount(totalSessions);
        vo.setTotalMinutes(totalMinutes);
        vo.setAvgSessionsPerTeacher(avg(totalSessions, teachers.size()));
        vo.setAvgMinutesPerTeacher(avg(totalMinutes, teachers.size()));
        vo.setTeachers(teachers);
        return vo;
    }

    // ==================== 内部辅助 ====================

    private List<Map<String, Object>> loadUsers(String tenantId, LinkedHashSet<Long> ids) {
        String marks = ids.stream().map(i -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.addAll(ids);
        return jdbcTemplate.query(
            "select user_id, user_name, nick_name from sys_user where tenant_id = ? and del_flag = '0' "
                + "and user_id in (" + marks + ") order by user_id", (rs, rowNum) -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("user_id", rs.getLong("user_id"));
                m.put("user_name", rs.getString("user_name"));
                m.put("nick_name", rs.getString("nick_name"));
                return m;
            }, args.toArray());
    }

    private Map<Long, String> roleNames(List<Map<String, Object>> users) {
        Map<Long, String> map = new LinkedHashMap<>();
        for (Map<String, Object> u : users) {
            Long uid = longVal(u.get("user_id"));
            List<String> names = jdbcTemplate.queryForList(
                "select r.role_name from sys_user_role ur join sys_role r on r.role_id = ur.role_id "
                    + "where ur.user_id = ? order by r.role_id", String.class, uid);
            map.put(uid, String.join("、", names));
        }
        return map;
    }

    private String childCond(String col, List<Long> visible, List<Object> args) {
        if (visible == null) {
            return "";
        }
        if (visible.isEmpty()) {
            return " and 1 = 0";
        }
        args.addAll(visible);
        return " and " + col + " in (" + visible.stream().map(i -> "?").collect(Collectors.joining(",")) + ")";
    }

    private List<Object> argsOf(String tenantId, List<Long> visible) {
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        if (visible != null) {
            args.addAll(visible);
        }
        return args;
    }

    private int count(String sql, List<Object> args) {
        Integer n = jdbcTemplate.queryForObject(sql, Integer.class, args.toArray());
        return n == null ? 0 : n;
    }

    private int count(String sql, Object... args) {
        Integer n = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private LocalDate parseDate(String v, String label) {
        if (StrUtil.isBlank(v)) {
            return null;
        }
        try {
            return LocalDate.parse(v.trim(), DATE_FMT);
        } catch (DateTimeParseException e) {
            throw new ServiceException(label + "格式应为 YYYY-MM-DD", 400);
        }
    }

    private BigDecimal avg(long total, long count) {
        if (count <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(total * 1.0 / count).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal pct(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(numerator * 100.0 / denominator).setScale(2, RoundingMode.HALF_UP);
    }

    private long longVal(Object o) {
        return o == null ? 0L : ((Number) o).longValue();
    }

    private int intVal(Object o) {
        return o == null ? 0 : ((Number) o).intValue();
    }
}
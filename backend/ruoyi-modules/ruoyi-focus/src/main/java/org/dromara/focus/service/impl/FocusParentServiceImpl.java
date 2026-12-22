package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.vo.FocusReportExportVo;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusParentService;
import org.dromara.focus.service.IFocusReportService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 家长端只读预留接口实现（F10.2 / F5.4 / AC-19 / T23）。
 *
 * <p>访问控制：仅当当前登录人在 {@code focus_child_member} 中登记为该儿童团队成员时才可查看；
 * 越权访问写审计 {@code module=parent, action=scope_denied, result=0} 并返回 40303，
 * 不返回儿童姓名或存在性信息。所有接口只读，不提供写入。</p>
 *
 * @author aiep-focus
 */
@Service
@RequiredArgsConstructor
public class FocusParentServiceImpl implements IFocusParentService {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int RECENT_LIMIT = 50;

    private final JdbcTemplate jdbcTemplate;
    private final AuditRecorder auditRecorder;
    private final IFocusReportService reportService;

    @Override
    public List<Map<String, Object>> children() {
        String tenantId = tenantId();
        Long userId = LoginHelper.getUserId();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select c.id as childId, c.child_no as childNo, c.name as name, c.gender as gender, "
                + "c.birth_date as birthDate, c.status as status, c.class_name as className, "
                + "c.consent_status as consentStatus, c.rescue_eligible as rescueEligible, "
                + "cm.member_role as memberRole, cm.is_primary as isPrimary "
                + "from focus_child_member cm join focus_child c on c.id = cm.child_id and c.tenant_id = cm.tenant_id "
                + "where cm.tenant_id = ? and cm.user_id = ? and cm.del_flag = '0' "
                + "and c.del_flag = '0' and c.status <> '0' order by c.id desc",
            tenantId, userId);
        return rows;
    }

    @Override
    public Map<String, Object> summary(Long childId) {
        Map<String, Object> child = requireOwnChild(childId);
        String tenantId = tenantId();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("child", child);

        List<Map<String, Object>> assessments = jdbcTemplate.queryForList(
            "select id, assessment_no as assessmentNo, assess_type as assessType, "
                + "date_format(assess_date, '%Y-%m-%d') as assessDate, total_score as totalScore, "
                + "strengths, concerns from focus_assessment where tenant_id = ? and child_id = ? "
                + "and del_flag = '0' and status = '3' order by assess_date desc, id desc limit 1",
            tenantId, childId);
        out.put("latestAssessment", assessments.isEmpty() ? null : assessments.get(0));

        Map<String, Object> activePlan = activePlan(tenantId, childId);
        out.put("activePlan", activePlan);
        out.put("familyTasks", activePlan == null ? List.of()
            : trainingItems(tenantId, childId, ((Number) activePlan.get("id")).longValue()));

        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(29);
        Map<String, Object> trainingSummary = new LinkedHashMap<>();
        Integer sessions = jdbcTemplate.queryForObject(
            "select count(*) from focus_training_session where tenant_id = ? and child_id = ? "
                + "and status = '1' and start_time >= ? and start_time < ?", Integer.class,
            tenantId, childId, Timestamp.valueOf(from.atStartOfDay()),
            Timestamp.valueOf(today.plusDays(1).atStartOfDay()));
        Integer minutes = jdbcTemplate.queryForObject(
            "select coalesce(round(sum(duration_sec) / 60), 0) from focus_training_session where tenant_id = ? "
                + "and child_id = ? and status = '1' and start_time >= ? and start_time < ?", Integer.class,
            tenantId, childId, Timestamp.valueOf(from.atStartOfDay()),
            Timestamp.valueOf(today.plusDays(1).atStartOfDay()));
        Map<String, Object> att = jdbcTemplate.queryForMap(
            "select count(*) as total, coalesce(sum(case when attendance in ('1','2') then 1 else 0 end), 0) as attended "
                + "from focus_schedule where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "and plan_date between ? and ?", tenantId, childId, from, today);
        long totalAtt = ((Number) att.get("total")).longValue();
        long attended = ((Number) att.get("attended")).longValue();
        trainingSummary.put("days", 30);
        trainingSummary.put("sessionCount", sessions == null ? 0 : sessions);
        trainingSummary.put("totalMinutes", minutes == null ? 0 : minutes);
        trainingSummary.put("attendanceRate", totalAtt == 0 ? 0.0
            : java.math.BigDecimal.valueOf(attended * 100.0 / totalAtt)
                .setScale(2, java.math.RoundingMode.HALF_UP));
        out.put("trainingSummary", trainingSummary);

        List<Map<String, Object>> reports = reports(childId);
        out.put("latestReport", reports.isEmpty() ? null : reports.get(0));
        out.put("readOnly", Boolean.TRUE);
        return out;
    }

    @Override
    public Map<String, Object> plans(Long childId) {
        requireOwnChild(childId);
        String tenantId = tenantId();
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Object> plan = activePlan(tenantId, childId);
        out.put("activePlan", plan);
        if (plan == null) {
            out.put("goals", List.of());
            out.put("trainingItems", List.of());
        } else {
            long planId = ((Number) plan.get("id")).longValue();
            out.put("goals", jdbcTemplate.queryForList(
                "select id, goal_no as goalNo, goal_type as goalType, goal_desc as goalDesc, "
                    + "baseline_value as baselineValue, target_value as targetValue, status "
                    + "from focus_iep_goal where tenant_id = ? and plan_id = ? and del_flag = '0' "
                    + "order by sort_order asc, id asc", tenantId, planId));
            out.put("trainingItems", trainingItems(tenantId, childId, planId));
        }
        out.put("familyNote", "家庭训练任务当前为只读预留接口；完成情况回填与文字 / 照片反馈待家长端页面立项并按同意范围开放。");
        return out;
    }

    @Override
    public List<Map<String, Object>> reports(Long childId) {
        requireOwnChild(childId);
        String tenantId = tenantId();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id, report_no as reportNo, report_type as reportType, "
                + "date_format(period_start, '%Y-%m-%d') as periodStart, "
                + "date_format(period_end, '%Y-%m-%d') as periodEnd, "
                + "date_format(signed_at, '%Y-%m-%d %H:%i:%s') as signedAt, snapshot_json "
                + "from focus_report where tenant_id = ? and child_id = ? and del_flag = '0' and status = '2' "
                + "order by period_end desc, id desc", tenantId, childId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", row.get("id"));
            m.put("reportNo", row.get("reportNo"));
            m.put("reportType", row.get("reportType"));
            m.put("periodStart", row.get("periodStart"));
            m.put("periodEnd", row.get("periodEnd"));
            m.put("signedAt", row.get("signedAt"));
            String snapshot = (String) row.get("snapshot_json");
            String trend = null;
            if (StrUtil.isNotBlank(snapshot)) {
                try {
                    JSONObject obj = JSONUtil.parseObj(snapshot);
                    trend = obj.getStr("trend");
                } catch (Exception ignored) {
                }
            }
            m.put("trend", trend);
            m.put("exportMode", "parent");
            result.add(m);
        }
        return result;
    }

    @Override
    public FocusReportExportVo exportParentReport(Long childId, Long reportId) {
        requireOwnChild(childId);
        if (reportId == null) {
            throw new ServiceException("报告ID不能为空", 400);
        }
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from focus_report where tenant_id = ? and id = ? and child_id = ? and del_flag = '0' "
                + "and status = '2'", Integer.class, tenantId(), reportId, childId);
        if (count == null || count == 0) {
            throw new ServiceException("报告不存在", 404);
        }
        return reportService.exportReport(reportId, "parent");
    }

    @Override
    public Map<String, Object> training(Long childId) {
        requireOwnChild(childId);
        String tenantId = tenantId();
        Map<String, Object> out = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(29);
        Map<String, Object> summary = new LinkedHashMap<>();
        Integer sessions = jdbcTemplate.queryForObject(
            "select count(*) from focus_training_session where tenant_id = ? and child_id = ? "
                + "and status = '1' and start_time >= ? and start_time < ?", Integer.class,
            tenantId, childId, Timestamp.valueOf(from.atStartOfDay()),
            Timestamp.valueOf(today.plusDays(1).atStartOfDay()));
        Integer minutes = jdbcTemplate.queryForObject(
            "select coalesce(round(sum(duration_sec) / 60), 0) from focus_training_session where tenant_id = ? "
                + "and child_id = ? and status = '1' and start_time >= ? and start_time < ?", Integer.class,
            tenantId, childId, Timestamp.valueOf(from.atStartOfDay()),
            Timestamp.valueOf(today.plusDays(1).atStartOfDay()));
        summary.put("days", 30);
        summary.put("sessionCount", sessions == null ? 0 : sessions);
        summary.put("totalMinutes", minutes == null ? 0 : minutes);
        out.put("summary", summary);
        out.put("sessions", jdbcTemplate.queryForList(
            "select id, session_id as sessionId, start_time as startTime, end_time as endTime, "
                + "duration_sec as durationSec, status, source, data_source as dataSource "
                + "from focus_training_session where tenant_id = ? and child_id = ? "
                + "order by start_time desc, id desc limit " + RECENT_LIMIT, tenantId, childId));
        return out;
    }

    // ==================== 内部 ====================

    private Map<String, Object> requireOwnChild(Long childId) {
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        String tenantId = tenantId();
        Long userId = LoginHelper.getUserId();
        Integer member = jdbcTemplate.queryForObject(
            "select count(*) from focus_child_member where tenant_id = ? and child_id = ? and user_id = ? "
                + "and del_flag = '0'", Integer.class, tenantId, childId, userId);
        if (member == null || member == 0) {
            try {
                auditRecorder.record(tenantId, "parent", "scope_denied", "child", String.valueOf(childId),
                    null, null, null, "0", "40303 " + FocusErrorCode.CHILD_SCOPE_DENIED.getMessage());
            } catch (Exception ignored) {
            }
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id as childId, child_no as childNo, name, gender, "
                + "date_format(birth_date, '%Y-%m-%d') as birthDate, status, class_name as className, "
                + "consent_status as consentStatus, rescue_eligible as rescueEligible "
                + "from focus_child where tenant_id = ? and id = ? and del_flag = '0' and status <> '0'",
            tenantId, childId);
        if (rows.isEmpty()) {
            throw new ServiceException("儿童不存在", 404);
        }
        return rows.get(0);
    }

    private Map<String, Object> activePlan(String tenantId, Long childId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id, plan_no as planNo, plan_type as planType, version_no as versionNo, "
                + "date_format(cycle_start, '%Y-%m-%d') as cycleStart, "
                + "date_format(cycle_end, '%Y-%m-%d') as cycleEnd, status "
                + "from focus_iep_plan where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "and is_current = '1' and status in ('3','4','5') order by id desc limit 1",
            tenantId, childId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private List<Map<String, Object>> trainingItems(String tenantId, Long childId, long planId) {
        return jdbcTemplate.queryForList(
            "select tp.id, tp.plan_item_no as planItemNo, tp.activity_desc as activityDesc, "
                + "l.level_name as levelName, tp.weekly_times as weeklyTimes, tp.minutes, tp.place, "
                + "tp.start_date as startDate, tp.end_date as endDate, tp.status, tp.exec_status as execStatus "
                + "from focus_training_plan tp left join focus_level l on l.id = tp.level_id "
                + "and l.tenant_id = tp.tenant_id where tp.tenant_id = ? and tp.child_id = ? and tp.plan_id = ? "
                + "and tp.del_flag = '0' and tp.status = '1' order by tp.id asc", tenantId, childId, planId);
    }

    private String tenantId() {
        return LoginHelper.getTenantId();
    }
}
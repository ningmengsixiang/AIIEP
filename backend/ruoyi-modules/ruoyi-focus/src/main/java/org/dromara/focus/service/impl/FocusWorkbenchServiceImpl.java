package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusWorkbenchCardVo;
import org.dromara.focus.domain.vo.FocusWorkbenchItemVo;
import org.dromara.focus.domain.vo.FocusWorkbenchKpiVo;
import org.dromara.focus.domain.vo.FocusWorkbenchSummaryVo;
import org.dromara.focus.service.IFocusWorkbenchService;
import org.dromara.system.service.ISysConfigService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色工作台聚合服务实现（F1.7 / AC-15 / AC-25 / T09）
 *
 * <p>工作台待办与到期提醒实时查询（不依赖定时任务结果，SDD 第 9 章）：
 * 待办卡片按当前登录角色权限返回（管理员放行全部）；儿童相关卡片按
 * {@link ChildScopeService#listVisibleChildIds()} 过滤负责范围（R11 / AC-12）；
 * 每卡返回总数与最多 8 条明细，并给出带筛选参数的「查看全部」路径。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusWorkbenchServiceImpl implements IFocusWorkbenchService {

    private static final int MAX_ITEMS = 8;
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Map<String, String> ASSESS_TYPE_LABELS = Map.of(
        "1", "基线评估", "2", "阶段评估", "3", "复评");
    private static final Map<String, String> PLAN_TYPE_LABELS = Map.of(
        "1", "IEP", "2", "IRP", "3", "送教上门教育康复方案");
    private static final Map<String, String> PLAN_STATUS_LABELS = Map.of(
        "3", "已生效", "4", "执行中", "5", "待复评");
    private static final Map<String, String> REPORT_TYPE_LABELS = Map.of(
        "1", "阶段报告", "2", "结案报告", "3", "评估报告", "4", "家长版报告");
    private static final Map<Integer, String> CONSENT_SCOPE_LABELS = new LinkedHashMap<>();
    private static final Map<Integer, String> GRANT_SCOPE_LABELS = new LinkedHashMap<>();

    static {
        CONSENT_SCOPE_LABELS.put(1, "评估与训练数据");
        CONSENT_SCOPE_LABELS.put(2, "影像与眼动数据");
        CONSENT_SCOPE_LABELS.put(4, "向转介机构共享");
        GRANT_SCOPE_LABELS.put(1, "档案摘要");
        GRANT_SCOPE_LABELS.put(2, "评估");
        GRANT_SCOPE_LABELS.put(4, "计划");
        GRANT_SCOPE_LABELS.put(8, "报告");
    }

    private final JdbcTemplate jdbcTemplate;
    private final ChildScopeService childScopeService;
    private final ISysConfigService sysConfigService;

    @Override
    public FocusWorkbenchSummaryVo summary() {
        String tenantId = safeTenantId();
        FocusWorkbenchSummaryVo summary = new FocusWorkbenchSummaryVo();
        summary.setTenantId(tenantId);
        summary.setRoles(currentRoles());
        summary.setAdmin(childScopeService.isAdmin());
        if (StrUtil.isBlank(tenantId) || FocusConstants.MASTER_TENANT.equals(tenantId)) {
            return summary;
        }
        List<Long> visibleChildIds = childScopeService.listVisibleChildIds();
        int consentDays = configDays(FocusConstants.CONFIG_CONSENT_REMIND_DAYS,
            FocusConstants.DEFAULT_CONSENT_REMIND_DAYS);
        int planDays = configDays(FocusConstants.CONFIG_PLAN_DUE_REMIND_DAYS,
            FocusConstants.DEFAULT_PLAN_DUE_REMIND_DAYS);
        int agreementDays = configDays(FocusConstants.CONFIG_AGREEMENT_REMIND_DAYS,
            FocusConstants.DEFAULT_AGREEMENT_REMIND_DAYS);
        int grantDays = configDays(FocusConstants.CONFIG_GRANT_REMIND_DAYS,
            FocusConstants.DEFAULT_GRANT_REMIND_DAYS);
        int rescueDays = configDays(FocusConstants.CONFIG_RESCUE_REMIND_DAYS,
            FocusConstants.DEFAULT_RESCUE_REMIND_DAYS);

        List<FocusWorkbenchCardVo> cards = new ArrayList<>();
        if (can("focus:assessment:review")) {
            cards.add(assessmentReviewCard(tenantId, visibleChildIds));
        }
        if (can("focus:plan:review")) {
            cards.add(planTodoCard(tenantId, visibleChildIds, "1", "planReview", "待审议",
                "待审议计划", "待审议的 IEP / IRP 计划", "待审议", "blue",
                "/focus/plan/index?status=1"));
        }
        if (can("focus:plan:sign")) {
            cards.add(planTodoCard(tenantId, visibleChildIds, "2", "planSign", "待签字",
                "待签字", "待机构与监护人签字的计划", "待签字", "orange",
                "/focus/plan/index?status=2"));
        }
        if (can("focus:stageReview:rate")) {
            cards.add(stageReviewCard(tenantId, visibleChildIds));
        }
        if (can("focus:report:sign")) {
            cards.add(reportAuditCard(tenantId, visibleChildIds));
        }
        cards.add(consentDueCard(tenantId, visibleChildIds, consentDays));
        cards.add(planDueCard(tenantId, visibleChildIds, planDays));
        cards.add(agreementDueCard(tenantId, agreementDays));
        cards.add(grantDueCard(tenantId, grantDays));
        if (can("focus:rescue:list")) {
            cards.add(rescueDueCard(tenantId, visibleChildIds, rescueDays));
        }
        summary.setCards(cards);
        summary.setKpi(buildKpi(tenantId, visibleChildIds, cards));
        return summary;
    }

    // ==================== 待办卡片 ====================

    private FocusWorkbenchCardVo assessmentReviewCard(String tenantId, List<Long> visible) {
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            " from focus_assessment a join focus_child c on c.id = a.child_id and c.tenant_id = a.tenant_id "
                + "where a.tenant_id = ? and a.del_flag = '0' and a.status = '2' and c.del_flag = '0'");
        args.add(tenantId);
        appendChildFilter(sql, args, "a.child_id", visible);
        int total = queryCount("select count(*)" + sql, args);
        FocusWorkbenchCardVo card = baseCard("assessmentReview", "待复核", "待复核评估",
            "待复核的评估（F3.6）", total, "暂无待复核评估", "blue");
        card.setViewAllPath("/focus/assessment/index?status=2");
        if (total == 0) {
            return card;
        }
        String listSql = "select a.id, a.assessment_no, a.child_id, c.name child_name, a.assess_type, a.assess_date"
            + sql + " order by a.assess_date asc, a.id asc limit " + MAX_ITEMS;
        card.setItems(jdbcTemplate.query(listSql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            long childId = rs.getLong("child_id");
            String childName = StrUtil.blankToDefault(rs.getString("child_name"), "-");
            String assessDate = formatSqlDate(rs.getDate("assess_date"));
            String type = ASSESS_TYPE_LABELS.getOrDefault(rs.getString("assess_type"), "评估");
            FocusWorkbenchItemVo item = newItem(String.valueOf(id), rs.getString("assessment_no"),
                childName + " · " + type + " · " + StrUtil.blankToDefault(assessDate, "-"),
                "待复核", "blue", assessDate, null, childId, childName);
            item.setLinkPath("/focus/assessment/detail?id=" + id);
            return item;
        }, args.toArray()));
        return card;
    }

    private FocusWorkbenchCardVo planTodoCard(String tenantId, List<Long> visible, String status,
                                              String key, String group, String title, String hint,
                                              String statusText, String tone, String viewAllPath) {
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            " from focus_iep_plan p join focus_child c on c.id = p.child_id and c.tenant_id = p.tenant_id "
                + "where p.tenant_id = ? and p.del_flag = '0' and p.status = ? and c.del_flag = '0'");
        args.add(tenantId);
        args.add(status);
        appendChildFilter(sql, args, "p.child_id", visible);
        int total = queryCount("select count(*)" + sql, args);
        FocusWorkbenchCardVo card = baseCard(key, group, title, hint, total,
            "暂无" + title, tone);
        card.setViewAllPath(viewAllPath);
        if (total == 0) {
            return card;
        }
        String listSql = "select p.id, p.plan_no, p.child_id, c.name child_name, p.plan_type, "
            + "p.cycle_start, p.cycle_end" + sql + " order by p.cycle_end asc, p.id asc limit " + MAX_ITEMS;
        card.setItems(jdbcTemplate.query(listSql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            long childId = rs.getLong("child_id");
            String childName = StrUtil.blankToDefault(rs.getString("child_name"), "-");
            String cycleEnd = formatSqlDate(rs.getDate("cycle_end"));
            String type = PLAN_TYPE_LABELS.getOrDefault(rs.getString("plan_type"), "计划");
            FocusWorkbenchItemVo item = newItem(String.valueOf(id), rs.getString("plan_no"),
                childName + " · " + type + " · 周期至 " + StrUtil.blankToDefault(cycleEnd, "-"),
                statusText, tone, cycleEnd, null, childId, childName);
            item.setLinkPath("/focus/plan/detail?id=" + id);
            return item;
        }, args.toArray()));
        return card;
    }

    private FocusWorkbenchCardVo stageReviewCard(String tenantId, List<Long> visible) {
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            " from focus_stage_review s join focus_child c on c.id = s.child_id and c.tenant_id = s.tenant_id "
                + "left join focus_iep_plan p on p.id = s.plan_id and p.tenant_id = s.tenant_id "
                + "where s.tenant_id = ? and s.del_flag = '0' and s.status = '0' and c.del_flag = '0'");
        args.add(tenantId);
        appendChildFilter(sql, args, "s.child_id", visible);
        int total = queryCount("select count(*)" + sql, args);
        FocusWorkbenchCardVo card = baseCard("stageReview", "待评量", "待评量",
            "待评量的阶段评量任务（F4.8）", total, "暂无待评量任务", "blue");
        card.setViewAllPath("/focus/plan/review?status=0");
        if (total == 0) {
            return card;
        }
        String listSql = "select s.id, s.review_no, s.child_id, c.name child_name, s.plan_id, p.plan_no, "
            + "s.review_date" + sql + " order by s.review_date asc, s.id asc limit " + MAX_ITEMS;
        card.setItems(jdbcTemplate.query(listSql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            long childId = rs.getLong("child_id");
            String childName = StrUtil.blankToDefault(rs.getString("child_name"), "-");
            String planNo = rs.getString("plan_no");
            String reviewDate = formatSqlDate(rs.getDate("review_date"));
            StringBuilder subtitle = new StringBuilder(childName);
            if (StrUtil.isNotBlank(planNo)) {
                subtitle.append(" · 计划 ").append(planNo);
            }
            if (StrUtil.isNotBlank(reviewDate)) {
                subtitle.append(" · 评量日 ").append(reviewDate);
            }
            FocusWorkbenchItemVo item = newItem(String.valueOf(id), rs.getString("review_no"),
                subtitle.toString(), "待评量", "blue", reviewDate, null, childId, childName);
            long planId = rs.getLong("plan_id");
            boolean planIdNull = rs.wasNull();
            item.setLinkPath("/focus/plan/review?id=" + id + (planIdNull ? "" : "&planId=" + planId));
            return item;
        }, args.toArray()));
        return card;
    }

    private FocusWorkbenchCardVo reportAuditCard(String tenantId, List<Long> visible) {
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            " from focus_report r join focus_child c on c.id = r.child_id and c.tenant_id = r.tenant_id "
                + "where r.tenant_id = ? and r.del_flag = '0' and r.status = '1' and c.del_flag = '0'");
        args.add(tenantId);
        appendChildFilter(sql, args, "r.child_id", visible);
        int total = queryCount("select count(*)" + sql, args);
        FocusWorkbenchCardVo card = baseCard("reportAudit", "待审核", "待审核报告",
            "待审核签发的阶段 / 结案报告（F8.2）", total, "暂无待审核报告", "blue");
        card.setViewAllPath("/focus/report/index?status=1");
        if (total == 0) {
            return card;
        }
        String listSql = "select r.id, r.report_no, r.child_id, c.name child_name, r.report_type, r.create_time"
            + sql + " order by r.create_time asc, r.id asc limit " + MAX_ITEMS;
        card.setItems(jdbcTemplate.query(listSql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            long childId = rs.getLong("child_id");
            String childName = StrUtil.blankToDefault(rs.getString("child_name"), "-");
            String type = REPORT_TYPE_LABELS.getOrDefault(rs.getString("report_type"), "报告");
            String createDate = formatTimestampDate(rs.getTimestamp("create_time"));
            FocusWorkbenchItemVo item = newItem(String.valueOf(id), rs.getString("report_no"),
                childName + " · " + type + " · 创建于 " + StrUtil.blankToDefault(createDate, "-"),
                "待审核", "blue", createDate, null, childId, childName);
            item.setLinkPath("/focus/report/detail?id=" + id);
            return item;
        }, args.toArray()));
        return card;
    }

    // ==================== 到期提醒卡片 ====================

    private FocusWorkbenchCardVo consentDueCard(String tenantId, List<Long> visible, int remindDays) {
        LocalDate today = LocalDate.now();
        LocalDate end = today.plusDays(remindDays);
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            " from focus_consent_record r join focus_child c on c.id = r.child_id and c.tenant_id = r.tenant_id "
                + "where r.tenant_id = ? and r.del_flag = '0' and r.status = '1' and r.expire_date is not null "
                + "and r.expire_date between ? and ? and c.del_flag = '0'");
        args.add(tenantId);
        args.add(java.sql.Date.valueOf(today.minusDays(30)));
        args.add(java.sql.Date.valueOf(end));
        appendChildFilter(sql, args, "r.child_id", visible);
        int total = queryCount("select count(*)" + sql, args);
        FocusWorkbenchCardVo card = reminderCard("consentDue", "同意书 " + remindDays + " 天内到期",
            "有效同意书将在 " + remindDays + " 天内到期", total, "暂无即将到期的同意书",
            remindDays, "/focus/child/consent?status=1&expireSoon=" + remindDays);
        if (total == 0) {
            return card;
        }
        String listSql = "select r.id, r.consent_no, r.child_id, c.name child_name, r.scope, r.expire_date"
            + sql + " order by r.expire_date asc, r.id asc limit " + MAX_ITEMS;
        card.setItems(jdbcTemplate.query(listSql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            long childId = rs.getLong("child_id");
            String childName = StrUtil.blankToDefault(rs.getString("child_name"), "-");
            LocalDate expireDate = toLocalDate(rs.getDate("expire_date"));
            long daysLeft = ChronoUnit.DAYS.between(today, expireDate);
            int scope = rs.getInt("scope");
            String scopeText = scopeLabels(scope, CONSENT_SCOPE_LABELS);
            boolean expired = daysLeft < 0;
            FocusWorkbenchItemVo item = newItem(String.valueOf(id), rs.getString("consent_no"),
                childName + " · " + scopeText + " · 有效期至 " + expireDate,
                daysText(daysLeft), expired ? "red" : "orange", expireDate.toString(), daysLeft, childId, childName);
            item.setLinkPath("/focus/child/consent?consentNo=" + rs.getString("consent_no"));
            return item;
        }, args.toArray()));
        boolean expired = card.getItems().stream().anyMatch(i -> i.getDaysLeft() != null && i.getDaysLeft() < 0);
        card.setState(expired ? "expired" : "dueSoon");
        card.setStatusText(expired ? "含已过期同意书" : total + " 项即将到期");
        card.setTone(expired ? "red" : "orange");
        return card;
    }

    private FocusWorkbenchCardVo planDueCard(String tenantId, List<Long> visible, int remindDays) {
        LocalDate today = LocalDate.now();
        LocalDate end = today.plusDays(remindDays);
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            " from focus_iep_plan p join focus_child c on c.id = p.child_id and c.tenant_id = p.tenant_id "
                + "where p.tenant_id = ? and p.del_flag = '0' and p.status in ('3', '4', '5') and c.del_flag = '0' "
                + "and p.cycle_end between ? and ?");
        args.add(tenantId);
        args.add(java.sql.Date.valueOf(today.minusDays(30)));
        args.add(java.sql.Date.valueOf(end));
        appendChildFilter(sql, args, "p.child_id", visible);
        int total = queryCount("select count(*)" + sql, args);
        FocusWorkbenchCardVo card = reminderCard("planDue", "待复评",
            "计划将在 " + remindDays + " 天内到期，请及时安排复评（F4.10）", total,
            "暂无 " + remindDays + " 天内到期的计划", remindDays,
            "/focus/plan/index?dueSoon=" + remindDays);
        if (total == 0) {
            return card;
        }
        String listSql = "select p.id, p.plan_no, p.child_id, c.name child_name, p.plan_type, p.cycle_end, p.status"
            + sql + " order by p.cycle_end asc, p.id asc limit " + MAX_ITEMS;
        card.setItems(jdbcTemplate.query(listSql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            long childId = rs.getLong("child_id");
            String childName = StrUtil.blankToDefault(rs.getString("child_name"), "-");
            LocalDate cycleEnd = toLocalDate(rs.getDate("cycle_end"));
            long daysLeft = ChronoUnit.DAYS.between(today, cycleEnd);
            String type = PLAN_TYPE_LABELS.getOrDefault(rs.getString("plan_type"), "计划");
            String planStatus = PLAN_STATUS_LABELS.getOrDefault(rs.getString("status"), "");
            boolean expired = daysLeft < 0;
            FocusWorkbenchItemVo item = newItem(String.valueOf(id), rs.getString("plan_no"),
                childName + " · " + type + " · 周期至 " + cycleEnd + (planStatus.isEmpty() ? "" : " · " + planStatus),
                daysText(daysLeft), expired ? "red" : "orange", cycleEnd.toString(), daysLeft, childId, childName);
            item.setLinkPath("/focus/plan/detail?id=" + id);
            return item;
        }, args.toArray()));
        boolean expired = card.getItems().stream().anyMatch(i -> i.getDaysLeft() != null && i.getDaysLeft() < 0);
        card.setState(expired ? "expired" : "dueSoon");
        card.setStatusText(expired ? "含已到期计划" : total + " 项待复评");
        card.setTone(expired ? "red" : "orange");
        return card;
    }

    private FocusWorkbenchCardVo agreementDueCard(String tenantId, int remindDays) {
        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusDays(remindDays);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id, org_name, agreement_no, agreement_end from focus_org_profile "
                + "where tenant_id = ? and del_flag = '0' and agreement_end is not null "
                + "and agreement_end <= ? order by id desc limit 1",
            tenantId, java.sql.Date.valueOf(threshold));
        FocusWorkbenchCardVo card = reminderCard("agreementDue", "定点协议到期提醒",
            "定点协议将在 " + remindDays + " 天内到期，过期后无法新增儿童与训练（F1.1 / AC-25）",
            0, "定点协议有效，暂无到期提醒", remindDays, "/focus/org");
        card.setState("normal");
        card.setStatusText("有效");
        card.setTone("green");
        if (rows.isEmpty()) {
            return card;
        }
        Map<String, Object> row = rows.get(0);
        LocalDate agreementEnd = toLocalDate((java.sql.Date) row.get("agreement_end"));
        if (agreementEnd == null) {
            return card;
        }
        long daysLeft = ChronoUnit.DAYS.between(today, agreementEnd);
        String orgName = StrUtil.blankToDefault((String) row.get("org_name"), "本机构");
        String agreementNo = (String) row.get("agreement_no");
        boolean expired = daysLeft < 0;
        String statusText = expired ? "已过期" : daysText(daysLeft);
        String title = StrUtil.isNotBlank(agreementNo) ? "定点协议 " + agreementNo : orgName + " 定点协议";
        String subtitle = orgName + " · 协议有效期至 " + agreementEnd;
        if (expired) {
            subtitle += "（已过期 " + (-daysLeft) + " 天）";
        }
        FocusWorkbenchItemVo item = newItem(String.valueOf(row.get("id")), title, subtitle,
            statusText, expired ? "red" : "orange", agreementEnd.toString(), daysLeft, null, null);
        item.setLinkPath("/focus/org");
        card.setItems(List.of(item));
        card.setTotal(1);
        card.setState(expired ? "expired" : "dueSoon");
        card.setStatusText(expired ? "已过期" : "即将到期");
        card.setTone(expired ? "red" : "orange");
        return card;
    }

    private FocusWorkbenchCardVo rescueDueCard(String tenantId, List<Long> visible, int remindDays) {
        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusDays(remindDays);
        LocalDate historyFloor = today.minusDays(30);
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            " from focus_rescue_record r left join focus_child c on c.id = r.child_id and c.tenant_id = r.tenant_id "
                + "where r.tenant_id = ? and r.del_flag = '0' and r.status in ('2','3','4','6') "
                + "and r.end_date is not null and r.end_date <= ? and r.end_date >= ?");
        args.add(tenantId);
        args.add(java.sql.Date.valueOf(threshold));
        args.add(java.sql.Date.valueOf(historyFloor));
        appendChildFilter(sql, args, "r.child_id", visible);
        int total = queryCount("select count(*)" + sql, args);
        FocusWorkbenchCardVo card = reminderCard("rescueDue", "救助到期提醒",
            "集中救助期限到期前 " + remindDays + " 天提醒；期满继续需 3 名以上专家联合评估（F9.5）",
            total, "暂无即将到期的救助周期", remindDays, "/focus/rescue/record");
        if (total == 0) {
            return card;
        }
        String listSql = "select r.id, r.rescue_no, r.child_id, c.name child_name, r.end_date, r.status"
            + sql + " order by r.end_date asc, r.id asc limit " + MAX_ITEMS;
        card.setItems(jdbcTemplate.query(listSql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            long childId = rs.getLong("child_id");
            String childName = StrUtil.blankToDefault(rs.getString("child_name"), "-");
            LocalDate endDate = toLocalDate(rs.getDate("end_date"));
            long daysLeft = ChronoUnit.DAYS.between(today, endDate);
            boolean expired = daysLeft < 0 || "6".equals(rs.getString("status"));
            String statusText = expired ? "已到期" : daysText(daysLeft);
            String subtitle = childName + " · 救助周期至 " + endDate
                + (expired ? "（已到期 " + Math.max(0, -daysLeft) + " 天）" : "");
            FocusWorkbenchItemVo item = newItem(String.valueOf(id), rs.getString("rescue_no"),
                subtitle, statusText, expired ? "red" : "orange", endDate.toString(), daysLeft,
                childId, childName);
            item.setLinkPath("/focus/rescue/record?id=" + id);
            return item;
        }, args.toArray()));
        boolean expired = card.getItems().stream().anyMatch(i -> "已到期".equals(i.getStatusText()));
        card.setState(expired ? "expired" : "dueSoon");
        card.setStatusText(expired ? "已到期" : total + " 项即将到期");
        card.setTone(expired ? "red" : "orange");
        return card;
    }

    private FocusWorkbenchCardVo grantDueCard(String tenantId, int remindDays) {
        LocalDateTime now = LocalDateTime.now();
        Timestamp threshold = Timestamp.valueOf(now.plusDays(remindDays));
        List<Object> args = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            " from focus_data_grant g "
                + "left join focus_child c on c.id = g.child_id and c.tenant_id = g.from_tenant_id "
                + "where g.del_flag = '0' and g.status = '1' "
                + "and (g.from_tenant_id = ? or g.to_tenant_id = ?) "
                + "and g.expire_time is not null and g.expire_time <= ? and g.expire_time >= ?");
        args.add(tenantId);
        args.add(tenantId);
        args.add(threshold);
        args.add(Timestamp.valueOf(now.minusDays(30)));
        int total = queryCount("select count(*)" + sql, args);
        FocusWorkbenchCardVo card = reminderCard("grantDue", "跨机构授权即将到期",
            "跨机构只读授权剩余有效期不足 " + remindDays + " 天或已过期（F0.4）", total,
            "暂无即将到期的跨机构授权", remindDays, "/focus/child/grant?view=sent");
        if (total == 0) {
            return card;
        }
        String listSql = "select g.id, g.grant_no, g.child_id, c.name child_name, g.from_tenant_id, g.to_tenant_id, "
            + "g.scopes, g.expire_time" + sql + " order by g.expire_time asc, g.id asc limit " + MAX_ITEMS;
        card.setItems(jdbcTemplate.query(listSql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            String fromTenant = rs.getString("from_tenant_id");
            String toTenant = rs.getString("to_tenant_id");
            boolean outgoing = tenantId.equals(fromTenant);
            long childId = rs.getLong("child_id");
            boolean childIdNull = rs.wasNull();
            String childName = rs.getString("child_name");
            LocalDateTime expireTime = toLocalDateTime(rs.getTimestamp("expire_time"));
            boolean expired = !expireTime.isAfter(now);
            long daysLeft = expired ? -Math.max(1, ChronoUnit.DAYS.between(expireTime.toLocalDate(), now.toLocalDate()))
                : (long) Math.ceil(Duration.between(now, expireTime).toMinutes() / 1440.0);
            String statusText = expired ? "已过期" : daysText(daysLeft);
            int scopes = rs.getInt("scopes");
            StringBuilder subtitle = new StringBuilder();
            if (StrUtil.isNotBlank(childName)) {
                subtitle.append(childName).append(" · ");
            }
            subtitle.append(outgoing ? "发出至 " + toTenant : "来自 " + fromTenant);
            subtitle.append(" · ").append(scopeLabels(scopes, GRANT_SCOPE_LABELS));
            FocusWorkbenchItemVo item = newItem(String.valueOf(id), rs.getString("grant_no"),
                subtitle.toString(), statusText, expired ? "red" : "orange",
                expireTime.format(DATE_TIME_FMT), daysLeft, childIdNull ? null : childId,
                StrUtil.isBlank(childName) ? null : childName);
            item.setLinkPath("/focus/child/grant?view=" + (outgoing ? "sent" : "received")
                + "&grantNo=" + rs.getString("grant_no"));
            return item;
        }, args.toArray()));
        boolean expired = card.getItems().stream().anyMatch(i -> "已过期".equals(i.getStatusText()));
        card.setState(expired ? "expired" : "dueSoon");
        card.setStatusText(expired ? "已过期" : "即将到期");
        card.setTone(expired ? "red" : "orange");
        return card;
    }

    // ==================== 公共辅助 ====================

    private FocusWorkbenchCardVo baseCard(String key, String group, String title, String hint,
                                          int total, String emptyText, String tone) {
        FocusWorkbenchCardVo card = new FocusWorkbenchCardVo();
        card.setKey(key);
        card.setGroup(group);
        card.setTitle(title);
        card.setHint(hint);
        card.setTotal(total);
        card.setEmptyText(emptyText);
        card.setTone(tone);
        return card;
    }

    private FocusWorkbenchCardVo reminderCard(String key, String title, String hint, int total,
                                              String emptyText, int remindDays, String viewAllPath) {
        FocusWorkbenchCardVo card = baseCard(key, "到期提醒", title, hint, total, emptyText, "orange");
        card.setRemindDays(remindDays);
        card.setViewAllPath(viewAllPath);
        card.setItems(new ArrayList<>());
        card.setState("normal");
        return card;
    }

    private FocusWorkbenchItemVo newItem(String id, String title, String subtitle, String statusText,
                                         String tone, String dueDate, Long daysLeft, Long childId,
                                         String childName) {
        FocusWorkbenchItemVo item = new FocusWorkbenchItemVo();
        item.setId(id);
        item.setTitle(StrUtil.blankToDefault(title, "-"));
        item.setSubtitle(subtitle);
        item.setStatusText(statusText);
        item.setTone(tone);
        item.setDueDate(dueDate);
        item.setDaysLeft(daysLeft);
        item.setChildId(childId);
        item.setChildName(childName);
        return item;
    }

    private int queryCount(String sql, List<Object> args) {
        Long n = jdbcTemplate.queryForObject(sql, Long.class, args.toArray());
        return n == null ? 0 : n.intValue();
    }

    private void appendChildFilter(StringBuilder sql, List<Object> args, String column, List<Long> visible) {
        if (visible == null) {
            return;
        }
        if (visible.isEmpty()) {
            sql.append(" and 1 = 0");
            return;
        }
        sql.append(" and ").append(column).append(" in (");
        for (int i = 0; i < visible.size(); i++) {
            if (i > 0) {
                sql.append(',');
            }
            sql.append('?');
        }
        sql.append(')');
        args.addAll(visible);
    }

    private boolean can(String permission) {
        if (childScopeService.isAdmin()) {
            return true;
        }
        try {
            LoginUser user = LoginHelper.getLoginUser();
            if (user == null) {
                return false;
            }
            Set<String> permissions = user.getMenuPermission();
            return permissions != null
                && (permissions.contains("*:*:*") || permissions.contains(permission));
        } catch (Exception e) {
            log.debug("读取当前用户权限失败 permission={}", permission, e);
            return false;
        }
    }

    private List<String> currentRoles() {
        try {
            LoginUser user = LoginHelper.getLoginUser();
            if (user == null || user.getRolePermission() == null) {
                return new ArrayList<>();
            }
            return user.getRolePermission().stream().sorted().collect(Collectors.toList());
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String safeTenantId() {
        try {
            return TenantHelper.getTenantId();
        } catch (Exception e) {
            return null;
        }
    }

    private int configDays(String key, int defaultDays) {
        try {
            String value = sysConfigService.selectConfigByKey(key);
            if (StrUtil.isNotBlank(value)) {
                int n = Integer.parseInt(value.trim());
                if (n >= 0) {
                    return n;
                }
            }
        } catch (Exception e) {
            log.warn("读取参数 {} 失败，使用默认 {}", key, defaultDays, e);
        }
        return defaultDays;
    }

    private String scopeLabels(int bits, Map<Integer, String> labels) {
        List<String> list = new ArrayList<>();
        for (Map.Entry<Integer, String> entry : labels.entrySet()) {
            if ((bits & entry.getKey()) == entry.getKey()) {
                list.add(entry.getValue());
            }
        }
        return list.isEmpty() ? "-" : String.join("、", list);
    }

    private String daysText(long daysLeft) {
        if (daysLeft < 0) {
            return "已过期 " + (-daysLeft) + " 天";
        }
        if (daysLeft == 0) {
            return "今天到期";
        }
        return "剩余 " + daysLeft + " 天";
    }

    private FocusWorkbenchKpiVo buildKpi(String tenantId, List<Long> visible,
                                         List<FocusWorkbenchCardVo> cards) {
        FocusWorkbenchKpiVo kpi = new FocusWorkbenchKpiVo();
        List<Object> childArgs = new ArrayList<>();
        StringBuilder childScope = new StringBuilder();
        appendChildFilter(childScope, childArgs, "c.id", visible);

        List<Object> childCountArgs = new ArrayList<>();
        StringBuilder childCondBuilder = new StringBuilder();
        appendChildFilter(childCondBuilder, childCountArgs, "c.id", visible);
        String childCond = childCondBuilder.toString();
        childCountArgs.add(0, tenantId);
        kpi.setChildCount(queryCount(
            "select count(*) from focus_child c where c.tenant_id = ? and c.del_flag = '0' "
                + "and c.status in ('1', '2')" + childCond, childCountArgs));

        List<Object> planArgs = new ArrayList<>();
        StringBuilder planCondBuilder = new StringBuilder();
        appendChildFilter(planCondBuilder, planArgs, "c.id", visible);
        String planCond = planCondBuilder.toString();
        planArgs.add(0, tenantId);
        kpi.setActivePlanCount(queryCount(
            "select count(*) from focus_iep_plan p join focus_child c on c.id = p.child_id "
                + "and c.tenant_id = p.tenant_id and c.del_flag = '0' where p.tenant_id = ? "
                + "and p.del_flag = '0' and p.is_current = '1' and p.status in ('3', '4')" + planCond, planArgs));

        List<Object> assessArgs = new ArrayList<>();
        StringBuilder assessCondBuilder = new StringBuilder();
        appendChildFilter(assessCondBuilder, assessArgs, "c.id", visible);
        String assessCond = assessCondBuilder.toString();
        assessArgs.add(0, tenantId);
        kpi.setOpenAssessmentCount(queryCount(
            "select count(*) from focus_assessment a join focus_child c on c.id = a.child_id "
                + "and c.tenant_id = a.tenant_id and c.del_flag = '0' where a.tenant_id = ? "
                + "and a.del_flag = '0' and a.status in ('0', '1')" + assessCond, assessArgs));

        LocalDate weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDateTime weekStartDt = weekStart.atStartOfDay();
        LocalDateTime nextWeekDt = weekStart.plusDays(7).atStartOfDay();
        List<Object> sessionArgs = new ArrayList<>();
        StringBuilder sessionCondBuilder = new StringBuilder();
        appendChildFilter(sessionCondBuilder, sessionArgs, "c.id", visible);
        String sessionCond = sessionCondBuilder.toString();
        sessionArgs.add(0, Timestamp.valueOf(nextWeekDt));
        sessionArgs.add(0, Timestamp.valueOf(weekStartDt));
        sessionArgs.add(0, tenantId);
        Map<String, Object> sessionStat = jdbcTemplate.queryForMap(
            "select count(*) as cnt, coalesce(sum(coalesce(duration_sec, 0)), 0) as secs "
                + "from focus_training_session s join focus_child c on c.id = s.child_id "
                + "and c.tenant_id = s.tenant_id and c.del_flag = '0' where s.tenant_id = ? "
                + "and s.status = '1' and s.start_time >= ? and s.start_time < ?" + sessionCond,
            sessionArgs.toArray());
        long cnt = sessionStat.get("cnt") == null ? 0 : ((Number) sessionStat.get("cnt")).longValue();
        long secs = sessionStat.get("secs") == null ? 0 : ((Number) sessionStat.get("secs")).longValue();
        kpi.setWeekSessionCount((int) cnt);
        kpi.setWeekTrainingMinutes((int) Math.round(secs / 60.0));

        int todo = 0;
        int reminder = 0;
        int overdue = 0;
        int dueSoon = 0;
        for (FocusWorkbenchCardVo card : cards) {
            int total = card.getTotal() == null ? 0 : card.getTotal();
            if ("到期提醒".equals(card.getGroup())) {
                reminder += total;
                for (FocusWorkbenchItemVo item : card.getItems()) {
                    Long daysLeft = item.getDaysLeft();
                    if (daysLeft != null && daysLeft < 0) {
                        overdue++;
                    } else if (daysLeft != null && daysLeft <= 7) {
                        dueSoon++;
                    }
                }
            } else {
                todo += total;
            }
        }
        kpi.setTodoTotal(todo);
        kpi.setReminderTotal(reminder);
        kpi.setOverdueTotal(overdue);
        kpi.setDueSoonTotal(dueSoon);
        return kpi;
    }

    private LocalDate toLocalDate(java.sql.Date date) {
        return date == null ? null : date.toLocalDate();
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private String formatSqlDate(java.sql.Date date) {
        return date == null ? null : date.toLocalDate().toString();
    }

    private String formatTimestampDate(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime().toLocalDate().toString();
    }
}
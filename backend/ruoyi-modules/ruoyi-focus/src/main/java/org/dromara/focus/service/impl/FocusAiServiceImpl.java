package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusAiGenerationLog;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusReport;
import org.dromara.focus.domain.bo.FocusAiLogBo;
import org.dromara.focus.domain.bo.FocusAiPlanSuggestBo;
import org.dromara.focus.domain.bo.FocusAiQaBo;
import org.dromara.focus.domain.bo.FocusAiReportSuggestBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusAiConfigVo;
import org.dromara.focus.domain.vo.FocusAiLogVo;
import org.dromara.focus.domain.vo.FocusAiPlanSuggestVo;
import org.dromara.focus.domain.vo.FocusAiQaVo;
import org.dromara.focus.domain.vo.FocusAiReportSuggestVo;
import org.dromara.focus.mapper.FocusAiGenerationLogMapper;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusReportMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusAiService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * AI 辅助与使用留痕服务实现（F13.1–F13.5 / AC-16 / T23）。
 *
 * <p>当前版本使用本地规则与内置政策知识库生成建议（不调用外部大模型），保证数据不出域；
 * 所有生成内容带 {@code aiFlag=true} 与显式 AI 标识，仅作为草稿展示，不自动写入正式目标或报告；
 * 每次调用写入 {@code focus_ai_generation_log}，输入摘要脱敏，支持人工标记采纳。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusAiServiceImpl implements IFocusAiService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final Pattern PHONE = Pattern.compile("1[3-9]\\d{9}");
    private static final Pattern ID_CARD = Pattern.compile("\\d{17}[\\dXx]");

    private static final List<KbEntry> KB = List.of(
        new KbEntry(
            "《国务院关于建立残疾儿童康复救助制度的意见》（国发〔2018〕20号）",
            "救助对象与救助内容",
            "救助对象为符合条件的 0—6 岁视力、听力、言语、肢体、智力等残疾儿童和孤独症儿童；康复救助包括以减轻功能障碍、改善功能状况、增强生活自理和社会参与能力为主要目的的手术、辅助器具配置和康复训练等。",
            "根据国发〔2018〕20号，救助对象为符合条件的 0—6 岁视力、听力、言语、肢体、智力等残疾儿童和孤独症儿童，康复救助内容包括手术、辅助器具配置和康复训练等。具体准入条件请以当地残联审核口径为准。",
            List.of("救助对象", "0-6", "0—6", "康复救助", "孤独症", "残疾儿童", "申请条件")),
        new KbEntry(
            "《残疾人基本康复服务目录（2025年版）》",
            "基本康复服务项目",
            "目录对康复评估、康复训练、辅助器具适配、支持性服务等基本康复服务项目作出规范，各地可结合实际细化服务内容和标准。",
            "《残疾人基本康复服务目录（2025年版）》涵盖康复评估、康复训练、辅助器具适配、支持性服务等基本康复服务项目；机构开展服务时应按目录规范记录服务项目与时长，具体细目以当地残联发布版本为准。",
            List.of("服务目录", "康复目录", "基本康复", "服务项目", "康复评估", "支持性服务", "辅助器具")),
        new KbEntry(
            "《国务院关于建立残疾儿童康复救助制度的意见》（国发〔2018〕20号）",
            "救助标准",
            "康复救助标准由县级以上地方人民政府依据本地经济社会发展水平和残疾儿童康复需求等实际情况确定，并建立动态调整机制。",
            "康复救助标准由县级以上地方人民政府结合本地实际确定并动态调整，各地标准可能存在差异。本系统月度结算单仅按机构配置标准生成并供监护人确认，不替代财政支付政策，具体补助金额请咨询当地残联。",
            List.of("救助标准", "补助标准", "补贴", "结算金额", "报销", "每月补助")),
        new KbEntry(
            "《“十四五”残疾人保障和发展规划》（国发〔2021〕10号）",
            "残疾人康复服务",
            "加强残疾人康复服务，实施精准康复服务行动，健全残疾人康复服务体系，提升康复服务质量。",
            "国发〔2021〕10号提出加强残疾人康复服务、实施精准康复服务行动、健全康复服务体系并提升服务质量；机构应坚持一人一案、精准评估、个别化干预与家庭协同。",
            List.of("十四五", "精准康复", "康复服务", "个别化", "康复计划", "一人一案"))
    );

    private final FocusAiGenerationLogMapper aiLogMapper;
    private final FocusChildMapper childMapper;
    private final FocusReportMapper reportMapper;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final JdbcTemplate jdbcTemplate;

    // ==================== 配置 / 总开关 ====================

    @Override
    public FocusAiConfigVo config() {
        FocusAiConfigVo vo = new FocusAiConfigVo();
        vo.setEnabled(aiEnabled());
        vo.setConfigKey(FocusConstants.CONFIG_AI_ENABLED);
        vo.setNotice(FocusConstants.AI_NOTICE);
        vo.setQaNotice(FocusConstants.AI_QA_NOTICE);
        vo.setModelVersion(FocusConstants.AI_MODEL_VERSION);
        vo.setKbVersion(FocusConstants.AI_KB_VERSION);
        return vo;
    }

    private boolean aiEnabled() {
        // 直接读取当前租户参数，避免全局 configKey 缓存跨租户串用，确保总开关即时生效
        List<String> values = jdbcTemplate.queryForList(
            "select config_value from sys_config where config_key = ? and tenant_id = ? limit 1",
            String.class, FocusConstants.CONFIG_AI_ENABLED, tenantId());
        String v = values.isEmpty() ? null : values.get(0);
        if (StrUtil.isBlank(v)) {
            return false;
        }
        String s = v.trim().toLowerCase();
        return "true".equals(s) || "1".equals(s) || "yes".equals(s) || "y".equals(s) || "on".equals(s);
    }

    private void requireEnabled() {
        if (!aiEnabled()) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception(
                "AI 辅助已关闭（系统参数 " + FocusConstants.CONFIG_AI_ENABLED + " 未开启），请先在系统配置中启用");
        }
    }

    // ==================== 计划建议 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusAiPlanSuggestVo planSuggest(FocusAiPlanSuggestBo bo) {
        requireEnabled();
        if (bo == null || bo.getChildId() == null) {
            throw new ServiceException("儿童不能为空", 400);
        }
        String tenantId = tenantId();
        FocusChild child = requireChild(tenantId, bo.getChildId());
        scopeService.assertAccess(child);

        List<Map<String, Object>> assessments = jdbcTemplate.queryForList(
            "select id, assessment_no, assess_date, dim_scores_json, total_score, strengths, concerns "
                + "from focus_assessment where tenant_id = ? and child_id = ? and del_flag = '0' and status = '3' "
                + "order by assess_date desc, id desc limit 1", tenantId, child.getId());
        if (assessments.isEmpty()) {
            throw new ServiceException("该儿童暂无已完成评估，无法生成计划建议",
                FocusErrorCode.REPORT_DATA_INCOMPLETE.getCode());
        }
        Map<String, Object> assess = assessments.get(0);
        String assessmentNo = str(assess.get("assessment_no"));
        LocalDate assessDate = toLocalDate(assess.get("assess_date"));
        String dimScoresJson = str(assess.get("dim_scores_json"));
        Map<String, BigDecimal> scores = parseDimScores(dimScoresJson);

        List<Map<String, Object>> dimRows = jdbcTemplate.queryForList(
            "select dimension_code, dimension_name from focus_dimension where tenant_id = ? and del_flag = '0' "
                + "order by sort_order asc, id asc", tenantId);
        Map<String, String> dimNames = new LinkedHashMap<>();
        for (Map<String, Object> row : dimRows) {
            dimNames.put(str(row.get("dimension_code")), str(row.get("dimension_name")));
        }
        for (String code : scores.keySet()) {
            dimNames.putIfAbsent(code, code);
        }
        List<String> weakDims = new ArrayList<>();
        List<String> scoredCodes = scores.entrySet().stream()
            .sorted(Comparator.comparing(Map.Entry::getValue))
            .map(Map.Entry::getKey).collect(Collectors.toList());
        for (String code : scoredCodes) {
            if (weakDims.size() < 3) {
                weakDims.add(code);
            }
        }
        for (String code : dimNames.keySet()) {
            if (weakDims.size() >= 3) {
                break;
            }
            if (!weakDims.contains(code)) {
                weakDims.add(code);
            }
        }

        List<Map<String, Object>> libRows = jdbcTemplate.queryForList(
            "select dimension_code, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, difficulty "
                + "from focus_goal_library where tenant_id = ? and del_flag = '0' and status = '0' "
                + "order by sort_order asc, id asc", tenantId);
        List<FocusAiPlanSuggestVo.GoalSuggestion> suggestions = new ArrayList<>();
        Set<String> usedDesc = new java.util.HashSet<>();
        for (String dim : weakDims) {
            int countForDim = 0;
            for (Map<String, Object> row : libRows) {
                if (suggestions.size() >= 5) {
                    break;
                }
                if (!Objects.equals(dim, str(row.get("dimension_code")))) {
                    continue;
                }
                String desc = str(row.get("goal_desc"));
                if (StrUtil.isBlank(desc) || !usedDesc.add(desc)) {
                    continue;
                }
                BigDecimal score = scores.get(dim);
                FocusAiPlanSuggestVo.GoalSuggestion g = new FocusAiPlanSuggestVo.GoalSuggestion();
                g.setDimensionCode(dim);
                g.setDimensionName(dimNames.getOrDefault(dim, dim));
                g.setGoalDesc(desc);
                g.setBaselineHint(StrUtil.blankToDefault(str(row.get("baseline_hint")), "以最近一次评估表现作为基线"));
                g.setTargetHint(StrUtil.blankToDefault(str(row.get("target_hint")), "在 8 周内较基线稳步提升"));
                g.setMeasureMethod(measureLabel(str(row.get("measure_method"))));
                g.setMeasureFreq(StrUtil.blankToDefault(str(row.get("measure_freq")), "每周 2–3 次，连续 4 周"));
                g.setRationale(score == null
                    ? "结合机构目标库与评估维度推荐，必须由专业人员逐条核对修改后使用。"
                    : "该维度评估得分相对较低（" + score.stripTrailingZeros().toPlainString()
                        + "），建议优先巩固；目标描述来自机构目标库，须人工核对修改后使用。");
                suggestions.add(g);
                countForDim++;
                if (countForDim >= 2) {
                    break;
                }
            }
        }
        if (suggestions.isEmpty()) {
            for (String dim : weakDims) {
                if (suggestions.size() >= 3) {
                    break;
                }
                String name = dimNames.getOrDefault(dim, dim);
                FocusAiPlanSuggestVo.GoalSuggestion g = new FocusAiPlanSuggestVo.GoalSuggestion();
                g.setDimensionCode(dim);
                g.setDimensionName(name);
                g.setGoalDesc("在「" + name + "」维度开展每周 2–3 次短时高频练习，逐步提升参与度与稳定性");
                g.setBaselineHint("以最近一次评估表现作为基线");
                g.setTargetHint("8 周内在该维度较基线提升约 20%");
                g.setMeasureMethod("观察量表");
                g.setMeasureFreq("每周 2–3 次，连续 4 周");
                g.setRationale("目标库暂无匹配模板，按评估维度生成通用建议，须经专业人员修订后使用。");
                suggestions.add(g);
            }
        }

        FocusAiPlanSuggestVo vo = new FocusAiPlanSuggestVo();
        vo.setNotice(FocusConstants.AI_NOTICE);
        vo.setModelVersion(FocusConstants.AI_MODEL_VERSION);
        vo.setChildId(child.getId());
        vo.setChildName(child.getName());
        vo.setAssessmentNo(assessmentNo);
        vo.setAssessmentDate(assessDate == null ? null : assessDate.toString());
        vo.setAssessmentSummary("已完成评估 " + StrUtil.blankToDefault(assessmentNo, "-")
            + (assess.get("total_score") == null ? "" : "，总分 " + assess.get("total_score"))
            + "；覆盖 " + dimNames.size() + " 个维度");
        vo.setSuggestions(suggestions);
        vo.setDisclaimer(FocusConstants.REPORT_DISCLAIMER);
        vo.setInputDigest(StrUtil.sub("场景=计划建议；儿童年龄=" + age(child) + "；已完成评估="
            + StrUtil.blankToDefault(assessmentNo, "-") + "；维度数=" + dimNames.size()
            + "；优先维度=" + String.join(",", weakDims) + "；候选目标=" + suggestions.size(),
            0, 500));

        String outputJson = JSONUtil.toJsonStr(vo);
        Long logId = saveLog(tenantId, FocusConstants.AI_SCENE_PLAN, vo.getInputDigest(), outputJson,
            FocusConstants.AI_MODEL_VERSION);
        vo.setLogId(logId);
        auditRecorder.record(tenantId, "ai", "plan_suggest", "ai_log", String.valueOf(logId),
            "AI 计划建议", null,
            truncate(JSONUtil.toJsonStr(Map.of("logId", logId, "childId", child.getId(),
                "suggestionCount", suggestions.size(), "aiFlag", true))), "1", null);
        return vo;
    }

    // ==================== 报告解读 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusAiReportSuggestVo reportSuggest(FocusAiReportSuggestBo bo) {
        requireEnabled();
        if (bo == null || (bo.getReportId() == null && bo.getChildId() == null)) {
            throw new ServiceException("报告ID或儿童ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusReport report;
        if (bo.getReportId() != null) {
            report = reportMapper.selectOne(Wrappers.<FocusReport>lambdaQuery()
                .eq(FocusReport::getTenantId, tenantId).eq(FocusReport::getId, bo.getReportId()));
            if (report == null) {
                throw new ServiceException("报告不存在", 404);
            }
        } else {
            FocusChild child = requireChild(tenantId, bo.getChildId());
            scopeService.assertAccess(child);
            report = reportMapper.selectOne(Wrappers.<FocusReport>lambdaQuery()
                .eq(FocusReport::getTenantId, tenantId)
                .eq(FocusReport::getChildId, child.getId())
                .eq(FocusReport::getStatus, FocusConstants.REPORT_STATUS_SIGNED)
                .orderByDesc(FocusReport::getPeriodEnd)
                .orderByDesc(FocusReport::getId)
                .last("limit 1"));
            if (report == null) {
                throw new ServiceException("该儿童暂无已签发报告，无法生成报告解读",
                    FocusErrorCode.REPORT_DATA_INCOMPLETE.getCode());
            }
        }
        FocusChild child = requireChild(tenantId, report.getChildId());
        scopeService.assertAccess(child);
        if (StrUtil.isBlank(report.getSnapshotJson())) {
            throw new ServiceException("报告快照不存在，无法生成解读",
                FocusErrorCode.REPORT_DATA_INCOMPLETE.getCode());
        }
        JSONObject snapshot;
        try {
            snapshot = JSONUtil.parseObj(report.getSnapshotJson());
        } catch (Exception e) {
            throw new ServiceException("报告快照格式异常，无法生成解读", 400);
        }
        String trend = StrUtil.blankToDefault(snapshot.getStr("trend"), "未知");
        JSONObject detail = snapshot.getJSONObject("trendDetail");
        BigDecimal base = detail == null ? null : detail.getBigDecimal("baseAvgRatio");
        BigDecimal current = detail == null ? null : detail.getBigDecimal("currentAvgRatio");
        BigDecimal delta = detail == null ? null : detail.getBigDecimal("delta");

        JSONArray dims = snapshot.getJSONArray("dimensions");
        String strongest = null;
        String weakest = null;
        BigDecimal strongestRatio = null;
        BigDecimal weakestRatio = null;
        if (dims != null) {
            for (int i = 0; i < dims.size(); i++) {
                JSONObject d = dims.getJSONObject(i);
                if (d == null) {
                    continue;
                }
                BigDecimal cur = d.getBigDecimal("currentRatio");
                String name = StrUtil.blankToDefault(d.getStr("dimensionName"), d.getStr("dimensionCode"));
                if (cur == null) {
                    continue;
                }
                if (strongestRatio == null || cur.compareTo(strongestRatio) > 0) {
                    strongestRatio = cur;
                    strongest = name;
                }
                if (weakestRatio == null || cur.compareTo(weakestRatio) < 0) {
                    weakestRatio = cur;
                    weakest = name;
                }
            }
        }
        JSONArray goals = snapshot.getJSONArray("goalAchievement");
        int goalTotal = goals == null ? 0 : goals.size();
        int achieved = 0;
        int partial = 0;
        int notAchieved = 0;
        List<String> pendingGoals = new ArrayList<>();
        if (goals != null) {
            for (int i = 0; i < goals.size(); i++) {
                JSONObject g = goals.getJSONObject(i);
                if (g == null) {
                    continue;
                }
                String level = g.getStr("achieveLevel");
                if ("1".equals(level)) {
                    achieved++;
                } else if ("2".equals(level)) {
                    partial++;
                    addGoalName(pendingGoals, g.getStr("goalDesc"));
                } else if ("3".equals(level)) {
                    notAchieved++;
                    addGoalName(pendingGoals, g.getStr("goalDesc"));
                }
            }
        }
        JSONObject training = snapshot.getJSONObject("training");
        int sessions = training == null ? 0 : training.getInt("sessions", 0);
        Integer totalMinutes = training == null ? null : training.getInt("totalMinutes", 0);

        StringBuilder interp = new StringBuilder();
        interp.append("报告 ").append(StrUtil.blankToDefault(report.getReportNo(), "-"))
            .append(" 显示，当前整体表现较基线「").append(trend).append("」");
        if (delta != null) {
            interp.append("（变化 ").append(signed(delta)).append(" 个百分点）");
        }
        interp.append("。");
        if (base != null && current != null) {
            interp.append("平均表现由 ").append(pct(base)).append(" 变为 ").append(pct(current)).append("。");
        }
        if (strongest != null && weakest != null) {
            interp.append("维度表现上，「").append(strongest).append("」相对较好（").append(pct(strongestRatio))
                .append("），「").append(weakest).append("」相对需要更多支持（").append(pct(weakestRatio)).append("）。");
        }
        interp.append("本周期共纳入目标 ").append(goalTotal).append(" 项，其中达成 ").append(achieved)
            .append(" 项、部分达成 ").append(partial).append(" 项、未达成 ").append(notAchieved).append(" 项；")
            .append("完成训练 ").append(sessions).append(" 场次");
        if (totalMinutes != null) {
            interp.append("，累计 ").append(totalMinutes).append(" 分钟");
        }
        interp.append("。");

        List<String> suggestions = new ArrayList<>();
        if (weakest != null) {
            suggestions.add("围绕「" + weakest + "」安排每周 2–3 次短时高频练习，并在下次阶段评量中复核目标进展。");
        }
        if (!pendingGoals.isEmpty()) {
            suggestions.add("对部分达成或未达成的目标（" + String.join("；", pendingGoals)
                + "）拆解为更小步骤，明确提示等级与家庭巩固任务。");
        }
        if (sessions == 0) {
            suggestions.add("本周期暂无完成训练场次，建议与家长沟通出勤安排并补齐训练记录。");
        } else if ("下降".equals(trend)) {
            suggestions.add("整体表现较基线下降，建议在团队会议上复评基线并评估训练强度、频次与目标适配度。");
        }
        suggestions.add("以上建议仅供专业人员参考，请结合课堂观察、家长反馈与阶段评量结果核对修订后，再写入正式报告。");

        List<String> cautions = List.of(
            "本解读由 AI 生成，仅供专业人员参考，不构成医学诊断依据。",
            "不得直接作为正式报告结论或自动写入个别化目标，须经人工核对确认。");

        FocusAiReportSuggestVo vo = new FocusAiReportSuggestVo();
        vo.setNotice(FocusConstants.AI_NOTICE);
        vo.setModelVersion(FocusConstants.AI_MODEL_VERSION);
        vo.setReportId(report.getId());
        vo.setReportNo(report.getReportNo());
        vo.setChildId(child.getId());
        vo.setChildName(child.getName());
        vo.setInterpretation(interp.toString());
        vo.setSuggestions(suggestions);
        vo.setCautions(cautions);
        vo.setDisclaimer(StrUtil.blankToDefault(snapshot.getStr("disclaimer"), FocusConstants.REPORT_DISCLAIMER));
        vo.setInputDigest(StrUtil.sub("场景=报告解读；报告=" + StrUtil.blankToDefault(report.getReportNo(), "-")
            + "；趋势=" + trend + "；基线均值=" + (base == null ? "-" : pct(base))
            + "；当前均值=" + (current == null ? "-" : pct(current))
            + "；维度数=" + (dims == null ? 0 : dims.size()) + "；目标数=" + goalTotal
            + "；训练场次=" + sessions, 0, 500));

        String outputJson = JSONUtil.toJsonStr(vo);
        Long logId = saveLog(tenantId, FocusConstants.AI_SCENE_REPORT, vo.getInputDigest(), outputJson,
            FocusConstants.AI_MODEL_VERSION);
        vo.setLogId(logId);
        auditRecorder.record(tenantId, "ai", "report_suggest", "ai_log", String.valueOf(logId),
            "AI 报告解读", null,
            truncate(JSONUtil.toJsonStr(Map.of("logId", logId, "reportId", report.getId(),
                "aiFlag", true))), "1", null);
        return vo;
    }

    // ==================== 政策问答 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusAiQaVo qa(FocusAiQaBo bo) {
        requireEnabled();
        if (bo == null || StrUtil.isBlank(bo.getQuestion())) {
            throw new ServiceException("问题不能为空", 400);
        }
        String raw = bo.getQuestion().trim();
        if (raw.length() > 500) {
            throw new ServiceException("问题不能超过 500 字", 400);
        }
        String question = sanitize(raw);
        List<ScoredKb> matched = new ArrayList<>();
        for (KbEntry entry : KB) {
            int score = 0;
            for (String kw : entry.keywords) {
                if (question.contains(kw)) {
                    score++;
                }
            }
            if (score > 0) {
                matched.add(new ScoredKb(entry, score));
            }
        }
        matched.sort((a, b) -> Integer.compare(b.score, a.score));
        FocusAiQaVo vo = new FocusAiQaVo();
        vo.setNotice(FocusConstants.AI_QA_NOTICE);
        vo.setModelVersion(FocusConstants.AI_KB_VERSION);
        vo.setQuestion(question);
        if (matched.isEmpty()) {
            vo.setGrounded(false);
            vo.setAnswer("知识库中暂未检索到可支撑该问题的政策条款，无法给出有依据的回答，也不进行推测或编造。"
                + "建议咨询当地残联或查阅最新政策文件后再确认。");
        } else {
            vo.setGrounded(true);
            StringBuilder answer = new StringBuilder();
            int limit = Math.min(2, matched.size());
            for (int i = 0; i < limit; i++) {
                KbEntry e = matched.get(i).entry;
                if (i > 0) {
                    answer.append("\n");
                }
                answer.append(e.answer);
                FocusAiQaVo.Citation c = new FocusAiQaVo.Citation();
                c.setTitle(e.title);
                c.setClause(e.clause);
                c.setExcerpt(e.excerpt);
                vo.getCitations().add(c);
            }
            vo.setAnswer(answer.toString());
        }
        vo.setInputDigest(StrUtil.sub("场景=政策问答；问题=" + question, 0, 500));
        String outputJson = JSONUtil.toJsonStr(vo);
        Long logId = saveLog(tenantId(), FocusConstants.AI_SCENE_QA, vo.getInputDigest(), outputJson,
            FocusConstants.AI_KB_VERSION);
        vo.setLogId(logId);
        auditRecorder.record(tenantId(), "ai", "qa", "ai_log", String.valueOf(logId),
            "AI 政策问答", null,
            truncate(JSONUtil.toJsonStr(Map.of("logId", logId, "grounded", Boolean.TRUE.equals(vo.getGrounded()),
                "citationCount", vo.getCitations().size(), "aiFlag", true))), "1", null);
        return vo;
    }

    // ==================== 使用留痕 ====================

    @Override
    public TableDataInfo<FocusAiLogVo> queryLogPageList(FocusAiLogBo bo, PageQuery pageQuery) {
        FocusAiLogBo q = bo == null ? new FocusAiLogBo() : bo;
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        String tenantId = tenantId();
        LocalDate from = parseDate(q.getFrom());
        LocalDate to = parseDate(q.getTo());
        if (from != null && to != null && from.isAfter(to)) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("开始日期不能晚于结束日期");
        }
        LambdaQueryWrapper<FocusAiGenerationLog> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusAiGenerationLog::getTenantId, tenantId)
            .eq(StrUtil.isNotBlank(q.getScene()), FocusAiGenerationLog::getScene, q.getScene())
            .eq(StrUtil.isNotBlank(q.getAdopted()), FocusAiGenerationLog::getAdopted, q.getAdopted())
            .ge(from != null, FocusAiGenerationLog::getCreateTime,
                from == null ? null : Timestamp.valueOf(from.atStartOfDay()))
            .lt(to != null, FocusAiGenerationLog::getCreateTime,
                to == null ? null : Timestamp.valueOf(to.plusDays(1).atStartOfDay()))
            .and(StrUtil.isNotBlank(q.getKeyword()), w -> w
                .like(FocusAiGenerationLog::getInputDigest, StrUtil.trim(q.getKeyword()))
                .or().like(FocusAiGenerationLog::getOutputJson, StrUtil.trim(q.getKeyword())));
        if (!scopeService.isAdmin()) {
            lqw.eq(FocusAiGenerationLog::getUserId, LoginHelper.getUserId());
        }
        lqw.orderByDesc(FocusAiGenerationLog::getCreateTime).orderByDesc(FocusAiGenerationLog::getId);
        Page<FocusAiGenerationLog> page = aiLogMapper.selectPage(pq.build(), lqw);
        Map<Long, String> userMap = loadUserNames(page.getRecords());
        List<FocusAiLogVo> vos = page.getRecords().stream()
            .map(l -> toLogVo(l, userMap.get(l.getUserId()))).collect(Collectors.toList());
        Page<FocusAiLogVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusAiLogVo queryLogById(Long id) {
        FocusAiGenerationLog l = requireLog(tenantId(), id);
        if (!scopeService.isAdmin() && !Objects.equals(l.getUserId(), LoginHelper.getUserId())) {
            throw new ServiceException("无权查看他人 AI 使用记录", 40303);
        }
        Map<Long, String> userMap = loadUserNames(List.of(l));
        return toLogVo(l, userMap.get(l.getUserId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusAiLogVo adopt(Long id) {
        String tenantId = tenantId();
        FocusAiGenerationLog l = requireLog(tenantId, id);
        if (!scopeService.isAdmin() && !Objects.equals(l.getUserId(), LoginHelper.getUserId())) {
            throw new ServiceException("无权操作他人 AI 使用记录", 40303);
        }
        if ("1".equals(l.getAdopted())) {
            return toLogVo(l, loadUserNames(List.of(l)).get(l.getUserId()));
        }
        l.setAdopted("1");
        l.setAdoptedTime(new Date());
        aiLogMapper.updateById(l);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("logId", l.getId());
        after.put("scene", l.getScene());
        after.put("adopted", "1");
        after.put("modelVersion", l.getModelVersion());
        auditRecorder.record(tenantId, "ai", "adopt", "ai_log", String.valueOf(l.getId()),
            "AI 采纳", null, truncate(JSONUtil.toJsonStr(after)), "1", null);
        return toLogVo(l, loadUserNames(List.of(l)).get(l.getUserId()));
    }

    // ==================== 内部辅助 ====================

    private Long saveLog(String tenantId, String scene, String inputDigest, String outputJson, String modelVersion) {
        FocusAiGenerationLog l = new FocusAiGenerationLog();
        l.setTenantId(tenantId);
        l.setUserId(LoginHelper.getUserId());
        l.setScene(scene);
        l.setInputDigest(StrUtil.sub(inputDigest, 0, 500));
        l.setOutputJson(outputJson);
        l.setModelVersion(modelVersion);
        l.setAdopted("0");
        aiLogMapper.insert(l);
        return l.getId();
    }

    private FocusAiGenerationLog requireLog(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("AI 使用记录ID不能为空", 400);
        }
        FocusAiGenerationLog l = aiLogMapper.selectOne(Wrappers.<FocusAiGenerationLog>lambdaQuery()
            .eq(FocusAiGenerationLog::getTenantId, tenantId).eq(FocusAiGenerationLog::getId, id));
        if (l == null) {
            throw new ServiceException("AI 使用记录不存在", 404);
        }
        return l;
    }

    private FocusAiLogVo toLogVo(FocusAiGenerationLog l, String userName) {
        FocusAiLogVo vo = new FocusAiLogVo();
        vo.setId(l.getId());
        vo.setUserId(l.getUserId());
        vo.setUserName(userName);
        vo.setScene(l.getScene());
        vo.setSceneLabel(sceneLabel(l.getScene()));
        vo.setInputDigest(l.getInputDigest());
        vo.setOutputJson(l.getOutputJson());
        vo.setModelVersion(l.getModelVersion());
        vo.setAdopted(l.getAdopted());
        vo.setAdoptedTime(l.getAdoptedTime());
        vo.setCreateTime(l.getCreateTime());
        return vo;
    }

    private String sceneLabel(String scene) {
        if (scene == null) {
            return "";
        }
        return switch (scene) {
            case "1" -> "计划建议";
            case "2" -> "报告解读";
            case "3" -> "政策问答";
            default -> scene;
        };
    }

    private Map<Long, String> loadUserNames(List<FocusAiGenerationLog> rows) {
        Set<Long> ids = rows.stream().map(FocusAiGenerationLog::getUserId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> map = new LinkedHashMap<>();
        for (Long id : ids) {
            List<String> names = jdbcTemplate.queryForList(
                "select coalesce(nullif(nick_name, ''), user_name) from sys_user where user_id = ? limit 1",
                String.class, id);
            map.put(id, names.isEmpty() ? null : names.get(0));
        }
        return map;
    }

    private FocusChild requireChild(String tenantId, Long childId) {
        if (childId == null) {
            throw new ServiceException("儿童不能为空", 400);
        }
        FocusChild c = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId).eq(FocusChild::getId, childId));
        if (c == null) {
            throw new ServiceException("儿童不存在", 404);
        }
        return c;
    }

    private Map<String, BigDecimal> parseDimScores(String json) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        if (StrUtil.isBlank(json)) {
            return map;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            for (String key : obj.keySet()) {
                try {
                    Object v = obj.get(key);
                    if (v instanceof Number n) {
                        map.put(key, new BigDecimal(String.valueOf(n)));
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            log.warn("解析评估维度得分失败: {}", e.getMessage());
        }
        return map;
    }

    private String measureLabel(String code) {
        if (code == null) {
            return "观察量表";
        }
        return switch (code) {
            case "1" -> "观察量表";
            case "2" -> "次数记录";
            case "3" -> "测试";
            case "4" -> "其他";
            default -> code;
        };
    }

    private void addGoalName(List<String> list, String desc) {
        if (StrUtil.isBlank(desc)) {
            return;
        }
        if (list.size() < 3) {
            list.add(StrUtil.sub(desc.trim(), 0, 30));
        }
    }

    private String sanitize(String s) {
        String out = PHONE.matcher(s).replaceAll("[手机号已脱敏]");
        out = ID_CARD.matcher(out).replaceAll("[证件号已脱敏]");
        return out.replaceAll("\\s+", " ").trim();
    }

    private String pct(BigDecimal v) {
        if (v == null) {
            return "-";
        }
        return v.setScale(1, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    private String signed(BigDecimal v) {
        BigDecimal b = v.setScale(1, RoundingMode.HALF_UP);
        return (b.compareTo(BigDecimal.ZERO) > 0 ? "+" : "") + b.toPlainString();
    }

    private long age(FocusChild child) {
        if (child.getBirthDate() == null) {
            return -1;
        }
        return java.time.temporal.ChronoUnit.YEARS.between(child.getBirthDate(), LocalDate.now());
    }

    private LocalDate parseDate(String v) {
        if (StrUtil.isBlank(v)) {
            return null;
        }
        try {
            return LocalDate.parse(v.trim(), DATE_FMT);
        } catch (DateTimeParseException e) {
            throw new ServiceException("日期格式应为 YYYY-MM-DD", 400);
        }
    }

    private LocalDate toLocalDate(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof java.sql.Date d) {
            return d.toLocalDate();
        }
        if (o instanceof LocalDate d) {
            return d;
        }
        return null;
    }

    private String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private String truncate(String json) {
        return StrUtil.sub(json, 0, AUDIT_JSON_MAX);
    }

    private String tenantId() {
        return LoginHelper.getTenantId();
    }

    private record KbEntry(String title, String clause, String excerpt, String answer, List<String> keywords) {
    }

    private record ScoredKb(KbEntry entry, int score) {
    }
}
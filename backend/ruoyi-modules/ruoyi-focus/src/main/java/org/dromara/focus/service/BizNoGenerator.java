package org.dromara.focus.service;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusNumberSeq;
import org.dromara.focus.mapper.FocusNumberSeqMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Map;
import java.util.Set;

/**
 * 业务编号生成器（SDD v1.0「业务编号规则（BizNoGenerator）」）。
 *
 * <p>规则（prefix / period / 示例）：</p>
 * <ul>
 *   <li>儿童 C / 0 / C-000001（6 位）</li>
 *   <li>评估 AS / yymm / AS-2612-0001；阶段评量 SM、报告 RP、同意书 CT、授权 GR、转介 RF、会议 MT、救助 RS、结算 ST 同为 yymm</li>
 *   <li>计划 IEP / IRP / SJ / yy / IEP-26-0001（4 位）</li>
 *   <li>报告更正版：RP-2612-0001-C1（{@link #correctionNo(String, int)}）</li>
 * </ul>
 *
 * <p>序号来源：{@code focus_number_seq} 唯一键 (tenant_id, prefix, period) 上的原子自增
 * （INSERT ... ON DUPLICATE KEY UPDATE current_val = LAST_INSERT_ID(current_val + 1)）；
 * 租户取当前登录态（{@link TenantHelper#getTenantId()}）；生成失败直接抛异常，不返回旧值。</p>
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class BizNoGenerator {

    private static final String PERIOD_NONE = "0";
    private static final String PERIOD_YYYY = "yyyy";
    private static final String PERIOD_YY = "yy";
    private static final String PERIOD_YYMM = "yymm";
    private static final String PERIOD_YYYYMMDD = "yyyymmdd";

    private static final DateTimeFormatter FMT_YYYY = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter FMT_YY = DateTimeFormatter.ofPattern("yy");
    private static final DateTimeFormatter FMT_YYMM = DateTimeFormatter.ofPattern("yyMM");
    private static final DateTimeFormatter FMT_YYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 计划类前缀（计划类型决定前缀） */
    private static final Set<String> PLAN_PREFIXES = Set.of(
        FocusConstants.PREFIX_PLAN_IEP, FocusConstants.PREFIX_PLAN_IRP, FocusConstants.PREFIX_PLAN_SJ);

    /** prefix → 编号规则 */
    private static final Map<String, Rule> RULES = Map.ofEntries(
        Map.entry(FocusConstants.PREFIX_CHILD, new Rule(PERIOD_NONE, 6)),
        Map.entry(FocusConstants.PREFIX_GLOBAL_INDEX, new Rule(PERIOD_YYYY, 6)),
        Map.entry(FocusConstants.PREFIX_ASSESSMENT, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_PLAN_IEP, new Rule(PERIOD_YY, 4)),
        Map.entry(FocusConstants.PREFIX_PLAN_IRP, new Rule(PERIOD_YY, 4)),
        Map.entry(FocusConstants.PREFIX_PLAN_SJ, new Rule(PERIOD_YY, 4)),
        Map.entry(FocusConstants.PREFIX_GOAL_MEETING, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_STAGE_REVIEW, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_CONSENT, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_GRANT, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_REFERRAL, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_REFERRAL_LOOP, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_SHARE_GRANT, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_EVAL_REF, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_HOME_TASK, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_REPORT, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_RESCUE, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_SETTLEMENT, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_TRAINING_ITEM, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_SCREEN, new Rule(PERIOD_YYYYMMDD, 4)),
        Map.entry(FocusConstants.PREFIX_SCREEN_LEAD, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_DTX_RX, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_ASSIST_EXAM, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_CLASSROOM_OBS, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_STRATEGY_CARD, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_STRATEGY_TPL, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_TOOLKIT, new Rule(PERIOD_YYMM, 4)),
        Map.entry(FocusConstants.PREFIX_ITINERANT, new Rule(PERIOD_YYMM, 4))
    );

    private final FocusNumberSeqMapper numberSeqMapper;

    /** 儿童编号：C-000001 */
    public String nextChildNo() {
        return next(FocusConstants.PREFIX_CHILD);
    }

    /** 2.0 全域主索引编号：GL-YYYY-######，固定平台租户 000000 按年重置 */
    public String nextGlobalIndexNo() {
        return next(FocusConstants.PREFIX_GLOBAL_INDEX, LocalDate.now(), FocusConstants.MASTER_TENANT);
    }

    /** 筛查编号：SCR-yyyymmdd-0001 */
    public String nextScreenNo() {
        return next(FocusConstants.PREFIX_SCREEN);
    }

    /** 筛查线索编号：SL-yymm-0001 */
    public String nextScreenLeadNo() {
        return next(FocusConstants.PREFIX_SCREEN_LEAD);
    }

    /** 数字疗法处方编号：RX-yymm-0001 */
    public String nextDtxRxNo() {
        return next(FocusConstants.PREFIX_DTX_RX);
    }

    /** 辅助检查编号：AE-yymm-0001 */
    public String nextStrategyCardNo() { return next(FocusConstants.PREFIX_STRATEGY_CARD); }
    public String nextStrategyTplNo() { return next(FocusConstants.PREFIX_STRATEGY_TPL); }
    public String nextToolkitNo() { return next(FocusConstants.PREFIX_TOOLKIT); }
    public String nextItinerantNo() { return next(FocusConstants.PREFIX_ITINERANT); }
    public String nextAssistExamNo() {
        return next(FocusConstants.PREFIX_ASSIST_EXAM);
    }

    /** 课堂快评编号：CO-yymm-0001 */
    public String nextClassroomObsNo() {
        return next(FocusConstants.PREFIX_CLASSROOM_OBS);
    }

    /** 评估编号：AS-yymm-0001 */
    public String nextAssessmentNo() {
        return next(FocusConstants.PREFIX_ASSESSMENT);
    }

    /**
     * 计划编号：IEP / IRP / SJ + yy（如 IEP-26-0001）
     *
     * @param planPrefix {@link FocusConstants#PREFIX_PLAN_IEP} / {@link FocusConstants#PREFIX_PLAN_IRP} / {@link FocusConstants#PREFIX_PLAN_SJ}
     */
    public String nextPlanNo(String planPrefix) {
        if (StrUtil.isBlank(planPrefix) || !PLAN_PREFIXES.contains(planPrefix)) {
            throw new ServiceException("计划类型前缀不合法: " + planPrefix);
        }
        return next(planPrefix);
    }

    /** 报告编号：RP-yymm-0001 */
    public String nextReportNo() {
        return next(FocusConstants.PREFIX_REPORT);
    }

    /** 阶段评量编号：SM-yymm-0001 */
    public String nextStageReviewNo() {
        return next(FocusConstants.PREFIX_STAGE_REVIEW);
    }

    /** 会议编号：MT-yymm-0001 */
    public String nextMeetingNo() {
        return next(FocusConstants.PREFIX_GOAL_MEETING);
    }

    /** 同意书编号：CT-yymm-0001 */
    public String nextConsentNo() {
        return next(FocusConstants.PREFIX_CONSENT);
    }

    /** 授权编号：GR-yymm-0001 */
    public String nextGrantNo() {
        return next(FocusConstants.PREFIX_GRANT);
    }

    /** 转介编号：RF-yymm-0001 */
    public String nextReferralNo() {
        return next(FocusConstants.PREFIX_REFERRAL);
    }

    /** 2.0 转介闭环编号：RL-yymm-0001（当前租户） */
    public String nextReferralLoopNo() {
        return next(FocusConstants.PREFIX_REFERRAL_LOOP);
    }

    /** 2.0 共享授权编号：SG-yymm-0001（固定平台租户 000000） */
    public String nextShareGrantNo() {
        return next(FocusConstants.PREFIX_SHARE_GRANT, LocalDate.now(), FocusConstants.MASTER_TENANT);
    }

    /** 2.0 评估复用编号：ER-yymm-0001（固定平台租户 000000） */
    public String nextEvalRefNo() {
        return next(FocusConstants.PREFIX_EVAL_REF, LocalDate.now(), FocusConstants.MASTER_TENANT);
    }

    /** 救助编号：RS-yymm-0001 */
    /** 家庭训练任务编号：HT-YYMM-0001（租户内按月） */
    public String nextHomeTaskNo() {
        return next(FocusConstants.PREFIX_HOME_TASK);
    }

    /** 居家干预指导内容编号：GL-YYYY-######（租户内按年；与平台主索引同前缀但租户不同） */
    public String nextGuidanceNo() {
        return next(FocusConstants.PREFIX_GLOBAL_INDEX);
    }

    public String nextRescueNo() {
        return next(FocusConstants.PREFIX_RESCUE);
    }

    /** 结算编号：ST-yymm-0001 */
    public String nextSettlementNo() {
        return next(FocusConstants.PREFIX_SETTLEMENT);
    }

    /** 训练计划项编号：TP-yymm-0001 */
    public String nextTrainingItemNo() {
        return next(FocusConstants.PREFIX_TRAINING_ITEM);
    }

    /**
     * 报告更正版编号：RP-2612-0001 → RP-2612-0001-C1
     *
     * @param reportNo 原报告编号
     * @param version  更正版本号（从 1 起）
     */
    public String correctionNo(String reportNo, int version) {
        if (StrUtil.isBlank(reportNo)) {
            throw new ServiceException("原报告编号不能为空");
        }
        if (version < 1) {
            throw new ServiceException("更正版本号不合法: " + version);
        }
        return reportNo + "-C" + version;
    }

    /**
     * 按前缀生成编号（当前日期作为周期）。
     *
     * @param prefix 编号前缀（见 {@link FocusConstants} 常量）
     */
    public String next(String prefix) {
        return next(prefix, LocalDate.now());
    }

    /**
     * 按前缀 + 指定日期生成编号（便于测试跨月 / 跨年切换周期）。
     */
    String next(String prefix, LocalDate date) {
        return next(prefix, date, TenantHelper.getTenantId());
    }

    private String next(String prefix, LocalDate date, String tenantId) {
        Rule rule = StrUtil.isBlank(prefix) ? null : RULES.get(prefix);
        if (rule == null) {
            throw new ServiceException("不支持的业务编号前缀: " + prefix);
        }
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("无法获取当前租户，无法生成业务编号");
        }
        String period = rule.period(date);
        FocusNumberSeq seq = new FocusNumberSeq();
        seq.setId(IdGeneratorUtil.nextLongId());
        seq.setTenantId(tenantId);
        seq.setPrefix(prefix);
        seq.setPeriod(period);
        seq.setUpdateTime(new Date());
        numberSeqMapper.nextVal(seq);
        Integer value = seq.getCurrentVal();
        if (value == null || value < 1) {
            throw new ServiceException("业务编号生成失败: " + prefix);
        }
        return rule.format(prefix, period, value);
    }

    /** 编号规则：周期段 + 序号位数 */
    private record Rule(String periodType, int width) {

        String period(LocalDate date) {
            return switch (periodType) {
                case PERIOD_YYYY -> date.format(FMT_YYYY);
                case PERIOD_YY -> date.format(FMT_YY);
                case PERIOD_YYMM -> date.format(FMT_YYMM);
                case PERIOD_YYYYMMDD -> date.format(FMT_YYMMDD);
                default -> PERIOD_NONE;
            };
        }

        String format(String prefix, String period, int value) {
            String serial = StrUtil.padPre(String.valueOf(value), width, '0');
            return PERIOD_NONE.equals(period) ? prefix + "-" + serial : prefix + "-" + period + "-" + serial;
        }
    }
}
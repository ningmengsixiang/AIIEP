package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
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
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusReport;
import org.dromara.focus.domain.FocusStageReview;
import org.dromara.focus.domain.bo.FocusReportDraftBo;
import org.dromara.focus.domain.bo.FocusReportGenerateBo;
import org.dromara.focus.domain.bo.FocusReportInvalidateBo;
import org.dromara.focus.domain.bo.FocusReportSignBo;
import org.dromara.focus.domain.event.ReportSignedEvent;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.GoalQuantifyValidator;
import org.dromara.focus.domain.service.ReportSnapshotService;
import org.dromara.focus.domain.vo.FocusReportExportVo;
import org.dromara.focus.domain.vo.FocusReportTrendPointVo;
import org.dromara.focus.domain.vo.FocusReportTrendVo;
import org.dromara.focus.domain.vo.FocusReportVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusReportMapper;
import org.dromara.focus.mapper.FocusStageReviewMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusReportService;
import org.dromara.focus.service.support.ReportPdfBuilder;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysConfigService;
import org.dromara.system.service.ISysOssService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 阶段报告服务实现（Report 聚合 / F8.1 / F8.2 / T21）。
 *
 * <ul>
 *   <li>生成：校验基线已完成评估、已确认阶段评量、周期内训练记录，缺项抛 40907；调用 DS09 生成快照，状态 0 草稿；</li>
 *   <li>编辑：仅草稿可改建议与备注（含禁用词校验），同步更新快照 suggestions；</li>
 *   <li>提交：0 草稿 → 1 待审核；</li>
 *   <li>签发：1 待审核 → 2 已签发，写入签发人 / 签发时间并封存快照（R06），发布 {@link ReportSignedEvent}；</li>
 *   <li>作废：2 已签发 → 3 已作废（原因必填）；更正须以 originReportId 生成新报告（编号 -C1 / -C2 …）。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusReportServiceImpl implements IFocusReportService {

    private static final Set<String> REPORT_TYPES = Set.of(
        FocusConstants.REPORT_TYPE_STAGE, FocusConstants.REPORT_TYPE_CLOSURE,
        FocusConstants.REPORT_TYPE_ASSESSMENT, FocusConstants.REPORT_TYPE_PARENT);
    private static final int SUGGESTION_MAX = 2000;
    private static final int REMARK_MAX = 500;
    private static final int REASON_MAX = 500;
    private static final int AUDIT_JSON_MAX = 2000;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int EXPORT_URL_EXPIRE_SECONDS = 900;
    private static final Set<String> EXPORT_MODES = Set.of("standard", "parent");

    private final FocusReportMapper reportMapper;
    private final FocusChildMapper childMapper;
    private final FocusIepPlanMapper planMapper;
    private final FocusStageReviewMapper reviewMapper;
    private final ReportSnapshotService reportSnapshotService;
    private final ChildScopeService scopeService;
    private final GoalQuantifyValidator goalQuantifyValidator;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;
    private final ApplicationEventPublisher eventPublisher;
    private final JdbcTemplate jdbcTemplate;
    private final ISysConfigService sysConfigService;
    private final ISysOssService sysOssService;
    private final ReportPdfBuilder reportPdfBuilder;

    @Override
    public TableDataInfo<FocusReportVo> queryPageList(Long childId, String status, String reportType,
                                                      String keyword, PageQuery pageQuery) {
        String tenantId = tenantId();
        String st = StrUtil.trimToNull(status);
        if (st != null && !Set.of(FocusConstants.REPORT_STATUS_DRAFT, FocusConstants.REPORT_STATUS_PENDING,
            FocusConstants.REPORT_STATUS_SIGNED, FocusConstants.REPORT_STATUS_INVALID).contains(st)) {
            throw new ServiceException("报告状态不合法", 400);
        }
        String type = StrUtil.trimToNull(reportType);
        if (type != null && !REPORT_TYPES.contains(type)) {
            throw new ServiceException("报告类型不合法", 400);
        }

        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pageQuery);
        }
        if (childId != null && visible != null && !visible.contains(childId)) {
            return emptyPage(pageQuery);
        }

        String kw = StrUtil.trimToNull(keyword);
        List<Long> kwChildIds = new ArrayList<>();
        if (kw != null) {
            List<FocusChild> matched = childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                .eq(FocusChild::getTenantId, tenantId)
                .and(w -> w.like(FocusChild::getName, kw).or().like(FocusChild::getChildNo, kw)));
            for (FocusChild c : matched) {
                kwChildIds.add(c.getId());
            }
        }

        LambdaQueryWrapper<FocusReport> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusReport::getTenantId, tenantId)
            .eq(childId != null, FocusReport::getChildId, childId)
            .eq(st != null, FocusReport::getStatus, st)
            .eq(type != null, FocusReport::getReportType, type);
        if (kw != null) {
            lqw.and(w -> {
                w.like(FocusReport::getReportNo, kw);
                if (!kwChildIds.isEmpty()) {
                    w.or().in(FocusReport::getChildId, kwChildIds);
                }
            });
        }
        if (childId == null && visible != null) {
            lqw.in(FocusReport::getChildId, visible);
        }
        lqw.orderByDesc(FocusReport::getCreateTime).orderByDesc(FocusReport::getId);
        Page<FocusReport> page = reportMapper.selectPage(pageQuery.build(), lqw);
        List<FocusReportVo> records = new ArrayList<>();
        for (FocusReport report : page.getRecords()) {
            records.add(toVo(tenantId, report, false));
        }
        Page<FocusReportVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(records);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusReportVo queryDetail(Long id) {
        String tenantId = tenantId();
        FocusReport report = requireReport(tenantId, id);
        requireAccessibleChild(tenantId, report.getChildId());
        return toVo(tenantId, report, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReportVo generate(FocusReportGenerateBo bo) {
        String tenantId = tenantId();
        if (bo == null) {
            throw new ServiceException("报告生成参数不能为空", 400);
        }
        if (bo.getChildId() == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        validatePeriod(bo.getPeriodStart(), bo.getPeriodEnd());
        FocusChild child = requireAccessibleChild(tenantId, bo.getChildId());

        String type = StrUtil.trimToNull(bo.getReportType());
        if (type == null) {
            type = FocusConstants.REPORT_TYPE_STAGE;
        } else if (!REPORT_TYPES.contains(type)) {
            throw new ServiceException("报告类型不合法", 400);
        }

        Long originRootId = null;
        String reportNo;
        if (bo.getOriginReportId() != null) {
            FocusReport origin = requireReport(tenantId, bo.getOriginReportId());
            if (!Objects.equals(origin.getChildId(), child.getId())) {
                throw new ServiceException("原报告不属于该儿童", 400);
            }
            if (!FocusConstants.REPORT_STATUS_INVALID.equals(origin.getStatus())) {
                throw new ServiceException("仅已作废报告可生成更正版", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
            }
            FocusReport root = origin;
            if (origin.getOriginReportId() != null) {
                FocusReport rootCandidate = reportMapper.selectById(origin.getOriginReportId());
                if (rootCandidate != null) {
                    root = rootCandidate;
                }
            }
            originRootId = root.getId();
            Long existing = reportMapper.selectCount(Wrappers.<FocusReport>lambdaQuery()
                .eq(FocusReport::getTenantId, tenantId)
                .eq(FocusReport::getOriginReportId, root.getId()));
            int version = (existing == null ? 0 : existing.intValue()) + 1;
            reportNo = bizNoGenerator.correctionNo(root.getReportNo(), version);
            type = StrUtil.blankToDefault(origin.getReportType(), type);
        } else {
            Long duplicate = reportMapper.selectCount(Wrappers.<FocusReport>lambdaQuery()
                .eq(FocusReport::getTenantId, tenantId)
                .eq(FocusReport::getChildId, child.getId())
                .eq(FocusReport::getPlanId, bo.getPlanId())
                .eq(FocusReport::getReviewId, bo.getReviewId())
                .in(FocusReport::getStatus, FocusConstants.REPORT_STATUS_DRAFT,
                    FocusConstants.REPORT_STATUS_PENDING, FocusConstants.REPORT_STATUS_SIGNED));
            if (duplicate != null && duplicate > 0) {
                throw new ServiceException("该评量已存在有效报告，请先作废后再生成", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
            }
            reportNo = bizNoGenerator.nextReportNo();
        }

        JSONObject snapshot = reportSnapshotService.build(child.getId(), bo.getPlanId(), bo.getReviewId(),
            bo.getPeriodStart(), bo.getPeriodEnd());
        FocusIepPlan plan = planMapper.selectById(bo.getPlanId());
        String suggestions = snapshot.getStr("suggestions");
        String assessmentIds = joinAssessmentIds(snapshot);

        Long userId = currentUserId();
        Date now = new Date();
        FocusReport report = new FocusReport();
        report.setReportNo(reportNo);
        report.setChildId(child.getId());
        report.setReportType(type);
        report.setPlanId(bo.getPlanId());
        report.setPlanVersion(plan == null ? null : plan.getVersionNo());
        report.setAssessmentIds(assessmentIds);
        report.setReviewId(bo.getReviewId());
        report.setPeriodStart(bo.getPeriodStart());
        report.setPeriodEnd(bo.getPeriodEnd());
        report.setStatus(FocusConstants.REPORT_STATUS_DRAFT);
        report.setSnapshotJson(snapshot.toString());
        report.setSuggestions(suggestions);
        report.setAiFlag("0");
        report.setExportCount(0);
        report.setOriginReportId(originRootId);
        report.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        report.setCreateBy(userId);
        report.setCreateTime(now);
        report.setUpdateBy(userId);
        report.setUpdateTime(now);
        reportMapper.insert(report);
        audit(tenantId, "generate", report, null, auditSnapshot(report));
        return toVo(tenantId, report, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReportVo updateDraft(FocusReportDraftBo bo) {
        String tenantId = tenantId();
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("报告ID不能为空", 400);
        }
        FocusReport report = requireReport(tenantId, bo.getId());
        requireAccessibleChild(tenantId, report.getChildId());
        if (!FocusConstants.REPORT_STATUS_DRAFT.equals(report.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        }
        String suggestions = bo.getSuggestions() == null ? "" : bo.getSuggestions().trim();
        if (suggestions.length() > SUGGESTION_MAX) {
            throw new ServiceException("建议内容不能超过 2000 字", 400);
        }
        String remark = bo.getRemark() == null ? null : bo.getRemark().trim();
        if (remark != null && remark.length() > REMARK_MAX) {
            throw new ServiceException("备注不能超过 500 字", 400);
        }
        goalQuantifyValidator.assertTextClean(suggestions, remark);

        String before = auditSnapshot(report);
        JSONObject snapshot = StrUtil.isBlank(report.getSnapshotJson())
            ? new JSONObject() : JSONUtil.parseObj(report.getSnapshotJson());
        snapshot.set("suggestions", suggestions);
        report.setSuggestions(suggestions);
        report.setRemark(remark);
        report.setSnapshotJson(snapshot.toString());
        report.setUpdateBy(currentUserId());
        report.setUpdateTime(new Date());
        reportMapper.updateById(report);
        audit(tenantId, "edit", report, before, auditSnapshot(report));
        return toVo(tenantId, report, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReportVo submit(Long id) {
        String tenantId = tenantId();
        FocusReport report = requireReport(tenantId, id);
        requireAccessibleChild(tenantId, report.getChildId());
        if (!FocusConstants.REPORT_STATUS_DRAFT.equals(report.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        }
        String before = auditSnapshot(report);
        report.setStatus(FocusConstants.REPORT_STATUS_PENDING);
        report.setUpdateBy(currentUserId());
        report.setUpdateTime(new Date());
        reportMapper.updateById(report);
        audit(tenantId, "submit", report, before, auditSnapshot(report));
        return toVo(tenantId, report, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReportVo sign(Long id, FocusReportSignBo bo) {
        String tenantId = tenantId();
        FocusReport report = requireReport(tenantId, id);
        requireAccessibleChild(tenantId, report.getChildId());
        if (!FocusConstants.REPORT_STATUS_PENDING.equals(report.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        }
        Long signerId = bo == null || bo.getSignedBy() == null ? currentUserId() : bo.getSignedBy();
        if (signerId != null && bo != null && bo.getSignedBy() != null) {
            Long exists = jdbcTemplate.queryForObject(
                "select count(1) from sys_user where tenant_id = ? and user_id = ?", Long.class, tenantId, signerId);
            if (exists == null || exists == 0) {
                throw new ServiceException("签发人不存在", 400);
            }
        }
        String signerName = userName(tenantId, signerId);
        if (StrUtil.isBlank(signerName)) {
            signerName = signerId == null ? "系统" : "用户" + signerId;
        }
        String before = auditSnapshot(report);
        Date now = new Date();
        JSONObject snapshot = StrUtil.isBlank(report.getSnapshotJson())
            ? new JSONObject() : JSONUtil.parseObj(report.getSnapshotJson());
        JSONObject signature = new JSONObject();
        signature.set("signedBy", signerName);
        signature.set("signedById", signerId);
        signature.set("signedAt", LocalDateTime.now().format(TIME_FMT));
        snapshot.set("signature", signature);
        snapshot.set("suggestions", report.getSuggestions());

        report.setStatus(FocusConstants.REPORT_STATUS_SIGNED);
        report.setSignedBy(signerId);
        report.setSignedAt(now);
        report.setSnapshotJson(snapshot.toString());
        report.setUpdateBy(currentUserId());
        report.setUpdateTime(now);
        reportMapper.updateById(report);
        audit(tenantId, "sign", report, before, auditSnapshot(report));
        eventPublisher.publishEvent(new ReportSignedEvent(tenantId, report.getId(), report.getReportNo(),
            report.getChildId()));
        return toVo(tenantId, report, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReportVo invalidate(Long id, FocusReportInvalidateBo bo) {
        String tenantId = tenantId();
        FocusReport report = requireReport(tenantId, id);
        requireAccessibleChild(tenantId, report.getChildId());
        if (!FocusConstants.REPORT_STATUS_SIGNED.equals(report.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        }
        String reason = bo == null ? null : StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("作废原因不能为空", 400);
        }
        if (reason.length() > REASON_MAX) {
            throw new ServiceException("作废原因不能超过 500 字", 400);
        }
        String before = auditSnapshot(report);
        report.setStatus(FocusConstants.REPORT_STATUS_INVALID);
        report.setInvalidReason(reason);
        report.setUpdateBy(currentUserId());
        report.setUpdateTime(new Date());
        reportMapper.updateById(report);
        audit(tenantId, "invalidate", report, before, auditSnapshot(report));
        return toVo(tenantId, report, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReportExportVo exportReport(Long id, String mode) {
        String tenantId = tenantId();
        FocusReport report = requireReport(tenantId, id);
        FocusChild child = requireAccessibleChild(tenantId, report.getChildId());
        String m = StrUtil.trimToNull(mode);
        if (m == null) {
            m = "standard";
        }
        if (!EXPORT_MODES.contains(m)) {
            throw new ServiceException("导出模式不合法（仅支持 standard 或 parent）", 400);
        }
        if (!FocusConstants.REPORT_STATUS_SIGNED.equals(report.getStatus())) {
            throw new ServiceException("仅已签发报告可导出", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        if (StrUtil.isBlank(report.getSnapshotJson())) {
            throw new ServiceException("报告快照不存在，无法导出", FocusErrorCode.REPORT_DATA_INCOMPLETE.getCode());
        }
        JSONObject snapshot = JSONUtil.parseObj(report.getSnapshotJson());
        String exportedAt = LocalDateTime.now().format(TIME_FMT);
        String operator = StrUtil.blankToDefault(userName(tenantId, currentUserId()), "系统");
        String orgName = jdbcTemplate.query(
            "select org_name from focus_org_profile where tenant_id = ? limit 1",
            rs -> rs.next() ? rs.getString(1) : null, tenantId);
        String safeOrg = StrUtil.blankToDefault(orgName, "AI-IEP");
        String planVersion = report.getPlanVersion() == null ? null : String.valueOf(report.getPlanVersion());
        if (StrUtil.isBlank(planVersion)) {
            JSONObject plan = snapshot.getJSONObject("plan");
            planVersion = plan == null ? null : plan.getStr("versionNo");
        }
        String modeLabel = "parent".equals(m) ? "家长版" : "标准版";
        String version = modeLabel + (StrUtil.isBlank(planVersion) ? "" : "·计划V" + planVersion)
            + ("1".equals(report.getAiFlag()) ? "·AI 生成" : "");
        String watermark = buildWatermark(safeOrg, operator, exportedAt, version);
        File dir = null;
        File pdfFile = null;
        try {
            byte[] pdf = reportPdfBuilder.buildPdf(report, snapshot, m, watermark);
            dir = Files.createTempDirectory("focus-report-export-").toFile();
            String fileName = "report-" + StrUtil.blankToDefault(report.getReportNo(), String.valueOf(report.getId()))
                + ("parent".equals(m) ? "-parent" : "") + ".pdf";
            pdfFile = new File(dir, fileName);
            Files.write(pdfFile.toPath(), pdf);
            SysOssVo oss = sysOssService.upload(pdfFile);
            String url = OssFactory.instance().createPresignedGetUrl(oss.getFileName(),
                Duration.ofSeconds(EXPORT_URL_EXPIRE_SECONDS));
            reportMapper.update(null, Wrappers.<FocusReport>lambdaUpdate()
                .eq(FocusReport::getTenantId, tenantId)
                .eq(FocusReport::getId, report.getId())
                .setSql("export_count = coalesce(export_count, 0) + 1"));
            int exportCount = (report.getExportCount() == null ? 0 : report.getExportCount()) + 1;

            FocusReportExportVo vo = new FocusReportExportVo();
            vo.setMode(m);
            vo.setModeLabel(modeLabel);
            vo.setOssId(oss.getOssId());
            vo.setFileName(oss.getOriginalName());
            vo.setUrl(url);
            vo.setExpireSeconds(EXPORT_URL_EXPIRE_SECONDS);
            vo.setWatermark(watermark);
            vo.setExportCount(exportCount);
            vo.setExportedAt(new Date());

            Map<String, Object> after = new LinkedHashMap<>();
            after.put("reportId", report.getId());
            after.put("reportNo", report.getReportNo());
            after.put("childId", child.getId());
            after.put("mode", m);
            after.put("modeLabel", modeLabel);
            after.put("ossId", oss.getOssId());
            after.put("fileName", oss.getOriginalName());
            after.put("watermark", watermark);
            after.put("expireSeconds", EXPORT_URL_EXPIRE_SECONDS);
            after.put("exportCount", exportCount);
            auditRecorder.record(tenantId, "report", "export", "report", String.valueOf(report.getId()),
                report.getReportNo(), null, StrUtil.subPre(JSONUtil.toJsonStr(after), AUDIT_JSON_MAX), "1", null);
            return vo;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("阶段报告导出失败 reportId={} mode={}", id, m, e);
            throw new ServiceException("报告导出失败：" + e.getMessage());
        } finally {
            if (pdfFile != null && pdfFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                pdfFile.delete();
            }
            if (dir != null && dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.delete();
            }
        }
    }

    @Override
    public FocusReportTrendVo queryTrend(Long childId) {
        String tenantId = tenantId();
        if (childId == null) {
            throw new ServiceException("儿童ID不能为空", 400);
        }
        FocusChild child = requireAccessibleChild(tenantId, childId);
        List<FocusReport> reports = reportMapper.selectList(Wrappers.<FocusReport>lambdaQuery()
            .eq(FocusReport::getTenantId, tenantId)
            .eq(FocusReport::getChildId, childId)
            .eq(FocusReport::getStatus, FocusConstants.REPORT_STATUS_SIGNED));
        reports.sort(Comparator
            .comparing(FocusReport::getPeriodEnd, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(FocusReport::getSignedAt, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(FocusReport::getId, Comparator.nullsLast(Comparator.naturalOrder())));

        FocusReportTrendVo vo = new FocusReportTrendVo();
        vo.setChildId(child.getId());
        vo.setChildNo(child.getChildNo());
        vo.setChildName(child.getName());
        Map<String, String> dimensionNames = new LinkedHashMap<>();
        List<FocusReportTrendPointVo> points = new ArrayList<>();
        for (FocusReport report : reports) {
            FocusReportTrendPointVo point = new FocusReportTrendPointVo();
            point.setReportId(report.getId());
            point.setReportNo(report.getReportNo());
            point.setReportType(report.getReportType());
            point.setPeriodStart(report.getPeriodStart());
            point.setPeriodEnd(report.getPeriodEnd());
            point.setStatus(report.getStatus());
            point.setSignedAt(report.getSignedAt());
            point.setSignedByName(userName(tenantId, report.getSignedBy()));
            if (StrUtil.isNotBlank(report.getSnapshotJson())) {
                try {
                    JSONObject snapshot = JSONUtil.parseObj(report.getSnapshotJson());
                    point.setTrend(snapshot.getStr("trend"));
                    JSONObject detail = snapshot.getJSONObject("trendDetail");
                    if (detail != null) {
                        point.setBaseAvgRatio(detail.getBigDecimal("baseAvgRatio"));
                        point.setCurrentAvgRatio(detail.getBigDecimal("currentAvgRatio"));
                        point.setDelta(detail.getBigDecimal("delta"));
                    }
                    if (point.getDelta() == null && point.getBaseAvgRatio() != null && point.getCurrentAvgRatio() != null) {
                        point.setDelta(point.getCurrentAvgRatio().subtract(point.getBaseAvgRatio())
                            .setScale(2, java.math.RoundingMode.HALF_UP));
                    }
                    JSONArray dims = snapshot.getJSONArray("dimensions");
                    if (dims != null) {
                        for (Object raw : dims) {
                            if (!(raw instanceof JSONObject d)) {
                                continue;
                            }
                            String code = d.getStr("dimensionCode");
                            if (StrUtil.isBlank(code)) {
                                continue;
                            }
                            dimensionNames.putIfAbsent(code, StrUtil.blankToDefault(d.getStr("dimensionName"), code));
                            BigDecimal current = d.getBigDecimal("currentRatio");
                            BigDecimal base = d.getBigDecimal("baseRatio");
                            if (current != null) {
                                point.getCurrentRatios().put(code, current);
                            }
                            if (base != null) {
                                point.getBaseRatios().put(code, base);
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("解析报告趋势快照失败 reportId={}: {}", report.getId(), e.getMessage());
                }
            }
            points.add(point);
        }
        vo.setReportCount(points.size());
        vo.setDimensionCodes(new ArrayList<>(dimensionNames.keySet()));
        vo.setDimensionNames(dimensionNames);
        vo.setPoints(points);
        vo.setMissingReports(jdbcTemplate.query(
            "select s.id review_id, s.review_no, s.review_date, s.plan_id, p.plan_no, p.version_no "
                + "from focus_stage_review s join focus_iep_plan p on p.id = s.plan_id and p.tenant_id = s.tenant_id "
                + "where s.tenant_id = ? and s.child_id = ? and s.del_flag = '0' and s.status = '2' "
                + "and not exists (select 1 from focus_report r where r.tenant_id = s.tenant_id "
                + "and r.child_id = s.child_id and r.review_id = s.id and r.del_flag = '0' and r.status = '2') "
                + "order by s.review_date asc, s.id asc",
            (rs, rowNum) -> {
                FocusReportTrendVo.MissingReport m = new FocusReportTrendVo.MissingReport();
                m.setReviewId(rs.getLong("review_id"));
                m.setReviewNo(rs.getString("review_no"));
                java.sql.Date rd = rs.getDate("review_date");
                m.setReviewDate(rd == null ? null : rd.toLocalDate());
                long planId = rs.getLong("plan_id");
                m.setPlanId(planId);
                m.setPlanNo(rs.getString("plan_no"));
                m.setPlanVersion(rs.getInt("version_no"));
                return m;
            }, tenantId, childId));
        return vo;
    }

    private String buildWatermark(String orgName, String operator, String exportedAt, String version) {
        String template = null;
        try {
            template = sysConfigService.selectConfigByKey(FocusConstants.CONFIG_REPORT_WATERMARK);
        } catch (Exception e) {
            log.warn("读取参数 {} 失败，使用默认水印模板", FocusConstants.CONFIG_REPORT_WATERMARK, e);
        }
        String wm = StrUtil.blankToDefault(template, FocusConstants.DEFAULT_REPORT_WATERMARK)
            .replace("{orgName}", orgName)
            .replace("{operator}", operator)
            .replace("{date}", exportedAt)
            .replace("{version}", version);
        String result = wm;
        if (!result.contains(orgName)) {
            result = result + " | " + orgName;
        }
        if (!result.contains(operator)) {
            result = result + " | 操作人:" + operator;
        }
        if (!result.contains(exportedAt)) {
            result = result + " | " + exportedAt;
        }
        if (!result.contains(version)) {
            result = result + " | 版本:" + version;
        }
        if (!result.contains("AI-IEP")) {
            result = result + " | AI-IEP";
        }
        return result;
    }

    // ==================== 私有方法 ====================

    private void validatePeriod(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("开始日期与结束日期不能为空");
        }
        if (start.isAfter(end)) {
            throw FocusErrorCode.TIME_RANGE_INVALID.exception("开始日期不能晚于结束日期");
        }
    }

    private FocusReport requireReport(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("报告ID不能为空", 400);
        }
        FocusReport report = reportMapper.selectOne(Wrappers.<FocusReport>lambdaQuery()
            .eq(FocusReport::getTenantId, tenantId)
            .eq(FocusReport::getId, id));
        if (report == null) {
            throw new ServiceException("报告不存在", 404);
        }
        return report;
    }

    private FocusChild requireAccessibleChild(String tenantId, Long childId) {
        FocusChild child = childId == null ? null : childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId));
        if (child == null) {
            throw new ServiceException("儿童不存在", 404);
        }
        scopeService.assertAccess(child);
        return child;
    }

    private FocusReportVo toVo(String tenantId, FocusReport report, boolean includeSnapshot) {
        FocusReportVo vo = new FocusReportVo();
        BeanUtil.copyProperties(report, vo, "snapshotJson", "delFlag");
        FocusChild child = report.getChildId() == null ? null : childMapper.selectById(report.getChildId());
        if (child != null) {
            vo.setChildNo(child.getChildNo());
            vo.setChildName(child.getName());
        }
        FocusIepPlan plan = report.getPlanId() == null ? null : planMapper.selectById(report.getPlanId());
        if (plan != null) {
            vo.setPlanNo(plan.getPlanNo());
        }
        FocusStageReview review = report.getReviewId() == null ? null : reviewMapper.selectById(report.getReviewId());
        if (review != null) {
            vo.setReviewNo(review.getReviewNo());
        }
        if (report.getOriginReportId() != null) {
            FocusReport origin = reportMapper.selectById(report.getOriginReportId());
            if (origin != null) {
                vo.setOriginReportNo(origin.getReportNo());
            }
        }
        vo.setSignedByName(userName(tenantId, report.getSignedBy()));
        if (StrUtil.isNotBlank(report.getSnapshotJson())) {
            try {
                JSONObject snapshot = JSONUtil.parseObj(report.getSnapshotJson());
                vo.setTrend(snapshot.getStr("trend"));
                JSONObject detail = snapshot.getJSONObject("trendDetail");
                if (detail != null) {
                    vo.setBaseAvgRatio(detail.getBigDecimal("baseAvgRatio"));
                    vo.setCurrentAvgRatio(detail.getBigDecimal("currentAvgRatio"));
                }
                if (includeSnapshot) {
                    vo.setSnapshot(snapshot);
                }
            } catch (Exception e) {
                log.warn("解析报告快照失败 reportId={}: {}", report.getId(), e.getMessage());
            }
        }
        return vo;
    }

    private String joinAssessmentIds(JSONObject snapshot) {
        JSONArray array = snapshot.getJSONArray("assessments");
        if (array == null || array.isEmpty()) {
            return null;
        }
        Set<String> ids = new LinkedHashSet<>();
        for (Object raw : array) {
            if (raw instanceof JSONObject item && item.get("id") != null) {
                ids.add(String.valueOf(item.get("id")));
            }
        }
        String joined = String.join(",", ids);
        return joined.length() > 200 ? joined.substring(0, 200) : joined;
    }

    private String userName(String tenantId, Long userId) {
        if (userId == null) {
            return null;
        }
        List<String> names = jdbcTemplate.query(
            "select nick_name, user_name from sys_user where tenant_id = ? and user_id = ? limit 1",
            (rs, rowNum) -> StrUtil.isNotBlank(rs.getString("nick_name"))
                ? rs.getString("nick_name") : rs.getString("user_name"),
            tenantId, userId);
        return names.isEmpty() ? null : names.get(0);
    }

    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private String tenantId() {
        try {
            String tenantId = TenantHelper.getTenantId();
            if (StrUtil.isNotBlank(tenantId)) {
                return tenantId;
            }
        } catch (Exception ignored) {
            // ignore
        }
        return FocusConstants.MASTER_TENANT;
    }

    private String auditSnapshot(FocusReport r) {
        return JSONUtil.toJsonStr(Map.of(
            "reportNo", StrUtil.nullToEmpty(r.getReportNo()),
            "childId", r.getChildId() == null ? "" : r.getChildId(),
            "status", StrUtil.nullToEmpty(r.getStatus()),
            "periodStart", r.getPeriodStart() == null ? "" : r.getPeriodStart().toString(),
            "periodEnd", r.getPeriodEnd() == null ? "" : r.getPeriodEnd().toString(),
            "suggestions", StrUtil.nullToEmpty(r.getSuggestions()),
            "invalidReason", StrUtil.nullToEmpty(r.getInvalidReason())));
    }

    private void audit(String tenantId, String action, FocusReport report, String before, String after) {
        auditRecorder.record(tenantId, "report", action, "report", String.valueOf(report.getId()),
            report.getReportNo(),
            before == null ? null : StrUtil.subPre(before, AUDIT_JSON_MAX),
            after == null ? null : StrUtil.subPre(after, AUDIT_JSON_MAX), "1", null);
    }

    private TableDataInfo<FocusReportVo> emptyPage(PageQuery pageQuery) {
        long pageNum = pageQuery != null && pageQuery.getPageNum() != null ? pageQuery.getPageNum() : 1L;
        long pageSize = pageQuery != null && pageQuery.getPageSize() != null ? pageQuery.getPageSize() : 10L;
        Page<FocusReportVo> page = new Page<>(pageNum, pageSize, 0);
        page.setRecords(new ArrayList<>());
        return TableDataInfo.build(page);
    }
}
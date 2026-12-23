package org.dromara.focus.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.config.ParentAuthInterceptor;
import org.dromara.focus.domain.bo.FocusParentSignBo;
import org.dromara.focus.domain.vo.FocusParentPlanVo;
import org.dromara.focus.domain.vo.FocusParentReportVo;
import org.dromara.focus.service.IFocusParentReportService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * 家长端报告 / 计划查看签字、家庭周摘要与通知元信息接口（/api/parent，T34）。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/parent")
public class FocusParentReportController extends BaseController {

    private final IFocusParentReportService reportService;

    @GetMapping("/reports")
    public R<List<FocusParentReportVo>> reports(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @RequestParam(required = false) Long childId) {
        return R.ok(reportService.reports(guardianId, childId));
    }

    @GetMapping("/reports/{id}")
    public R<FocusParentReportVo> reportDetail(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(reportService.reportDetail(guardianId, id));
    }

    @PostMapping("/reports/{id}/sign")
    public R<FocusParentReportVo> signReport(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id,
        @RequestBody(required = false) FocusParentSignBo bo) {
        return R.ok(reportService.signReport(guardianId, id, bo));
    }

    @GetMapping("/plans")
    public R<List<FocusParentPlanVo>> plans(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @RequestParam(required = false) Long childId) {
        return R.ok(reportService.plans(guardianId, childId));
    }

    @GetMapping("/plans/{id}")
    public R<FocusParentPlanVo> planDetail(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(reportService.planDetail(guardianId, id));
    }

    @PostMapping("/plans/{id}/sign")
    public R<FocusParentPlanVo> signPlan(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id,
        @RequestBody(required = false) FocusParentSignBo bo) {
        return R.ok(reportService.signPlan(guardianId, id, bo));
    }

    @GetMapping("/children/{childId}/family-summary")
    public R<Map<String, Object>> familySummary(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long childId,
        @RequestParam(required = false) String weekStart) {
        LocalDate ws = null;
        if (weekStart != null && !weekStart.isBlank()) {
            try {
                ws = LocalDate.parse(weekStart.trim());
            } catch (DateTimeParseException e) {
                throw new org.dromara.common.core.exception.ServiceException("weekStart 格式应为 yyyy-MM-dd", 400);
            }
        }
        return R.ok(reportService.familySummary(guardianId, childId, ws));
    }

    @GetMapping("/messages/meta")
    public R<Map<String, Object>> notifyMeta(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId) {
        return R.ok(reportService.notifyMeta(guardianId));
    }
}

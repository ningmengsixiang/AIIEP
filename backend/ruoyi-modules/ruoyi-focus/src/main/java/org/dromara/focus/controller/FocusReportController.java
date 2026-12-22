package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusReportDraftBo;
import org.dromara.focus.domain.bo.FocusReportGenerateBo;
import org.dromara.focus.domain.bo.FocusReportInvalidateBo;
import org.dromara.focus.domain.bo.FocusReportSignBo;
import org.dromara.focus.domain.vo.FocusReportExportVo;
import org.dromara.focus.domain.vo.FocusReportTrendVo;
import org.dromara.focus.domain.vo.FocusReportVo;
import org.dromara.focus.service.IFocusReportService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 阶段报告管理端接口（F8.1 / F8.2 / SDD T21）。
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/report")
public class FocusReportController extends BaseController {

    private final IFocusReportService reportService;

    /** 报告分页列表 */
    @SaCheckPermission("focus:report:list")
    @GetMapping("/list")
    public TableDataInfo<FocusReportVo> list(@RequestParam(required = false) Long childId,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) String reportType,
                                             @RequestParam(required = false) String keyword,
                                             PageQuery pageQuery) {
        return reportService.queryPageList(childId, status, reportType, keyword, pageQuery);
    }

    /** 历史报告趋势（仅已签发报告，按周期升序） */
    @SaCheckPermission("focus:report:list")
    @GetMapping("/trend")
    public R<FocusReportTrendVo> trend(@RequestParam(required = false) Long childId) {
        return R.ok(reportService.queryTrend(childId));
    }

    /** 报告详情（含快照） */
    @SaCheckPermission("focus:report:query")
    @GetMapping("/{id}")
    public R<FocusReportVo> detail(@PathVariable Long id) {
        return R.ok(reportService.queryDetail(id));
    }

    /** 生成报告（草稿） */
    @SaCheckPermission("focus:report:generate")
    @Log(title = "阶段报告", businessType = BusinessType.INSERT)
    @PostMapping("/generate")
    public R<FocusReportVo> generate(@RequestBody FocusReportGenerateBo bo) {
        return R.ok(reportService.generate(bo));
    }

    /** 修改报告建议（仅草稿） */
    @SaCheckPermission("focus:report:edit")
    @Log(title = "阶段报告", businessType = BusinessType.UPDATE)
    @PutMapping("/draft")
    public R<FocusReportVo> updateDraft(@RequestBody FocusReportDraftBo bo) {
        return R.ok(reportService.updateDraft(bo));
    }

    /** 提交审核（草稿 → 待审核） */
    @SaCheckPermission("focus:report:submit")
    @Log(title = "阶段报告", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/submit")
    public R<FocusReportVo> submit(@PathVariable Long id) {
        return R.ok(reportService.submit(id));
    }

    /** 签发报告（待审核 → 已签发，封存快照） */
    @SaCheckPermission("focus:report:sign")
    @Log(title = "阶段报告", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/sign")
    public R<FocusReportVo> sign(@PathVariable Long id,
                                 @RequestBody(required = false) FocusReportSignBo bo) {
        return R.ok(reportService.sign(id, bo));
    }

    /** 导出报告 PDF（mode=standard 标准版 / parent 家长版，水印 + 15 分钟 OSS 预签名链接 + export 审计） */
    @SaCheckPermission("focus:report:export")
    @Log(title = "阶段报告导出", businessType = BusinessType.EXPORT)
    @GetMapping("/{id}/export")
    public R<FocusReportExportVo> export(@PathVariable Long id,
                                         @RequestParam(required = false, defaultValue = "standard") String mode) {
        return R.ok(reportService.exportReport(id, mode));
    }

    /** 作废报告（已签发 → 已作废，原因必填） */
    @SaCheckPermission("focus:report:invalidate")
    @Log(title = "阶段报告", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/invalidate")
    public R<FocusReportVo> invalidate(@PathVariable Long id,
                                       @RequestBody FocusReportInvalidateBo bo) {
        return R.ok(reportService.invalidate(id, bo));
    }
}
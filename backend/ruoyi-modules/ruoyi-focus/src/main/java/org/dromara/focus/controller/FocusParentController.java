package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.focus.domain.vo.FocusReportExportVo;
import org.dromara.focus.service.IFocusParentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 家长端只读预留接口（AC-19 / T23，页面立项另排）。
 *
 * @author aiep-focus
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/parent")
public class FocusParentController {

    private final IFocusParentService parentService;

    @SaCheckLogin
    @GetMapping("/children")
    public R<List<Map<String, Object>>> children() {
        return R.ok(parentService.children());
    }

    @SaCheckLogin
    @GetMapping("/children/{childId}/summary")
    public R<Map<String, Object>> summary(@PathVariable Long childId) {
        return R.ok(parentService.summary(childId));
    }

    @SaCheckLogin
    @GetMapping("/children/{childId}/plans")
    public R<Map<String, Object>> plans(@PathVariable Long childId) {
        return R.ok(parentService.plans(childId));
    }

    @SaCheckLogin
    @GetMapping("/children/{childId}/reports")
    public R<List<Map<String, Object>>> reports(@PathVariable Long childId) {
        return R.ok(parentService.reports(childId));
    }

    @SaCheckLogin
    @GetMapping("/children/{childId}/reports/{reportId}/export")
    public R<FocusReportExportVo> exportReport(@PathVariable Long childId, @PathVariable Long reportId) {
        return R.ok(parentService.exportParentReport(childId, reportId));
    }

    @SaCheckLogin
    @GetMapping("/children/{childId}/training")
    public R<Map<String, Object>> training(@PathVariable Long childId) {
        return R.ok(parentService.training(childId));
    }
}
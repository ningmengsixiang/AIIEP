package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.IFocusScreenService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 管理端筛查记录详情 / 作废 / 重试分析（T36） */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/screen/record")
public class FocusScreenRecordController extends BaseController {

    private final IFocusScreenService screenService;

    @SaCheckPermission("focus:screenRecord:query")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(screenService.adminRecordDetail(id));
    }

    @SaCheckPermission("focus:screenRecord:invalidate")
    @Log(title = "筛查记录作废", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/invalidate")
    public R<Map<String, Object>> invalidate(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(screenService.invalidate(id, body));
    }

    @SaCheckPermission("focus:screenRecord:retry")
    @Log(title = "筛查分析重试", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/retry-analysis")
    public R<Map<String, Object>> retryAnalysis(@PathVariable Long id) {
        return R.ok(screenService.adminRetry(id));
    }
}

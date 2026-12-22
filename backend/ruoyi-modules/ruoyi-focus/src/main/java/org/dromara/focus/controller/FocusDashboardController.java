package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.focus.domain.vo.FocusDashboardOrgVo;
import org.dromara.focus.domain.vo.FocusDashboardWorkloadVo;
import org.dromara.focus.service.IFocusDashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据看板接口（F11.1 / F11.2 / T23）。
 *
 * @author aiep-focus
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/dashboard")
public class FocusDashboardController {

    private final IFocusDashboardService dashboardService;

    @SaCheckPermission("focus:dashboard:org")
    @GetMapping("/org")
    public R<FocusDashboardOrgVo> org() {
        return R.ok(dashboardService.org());
    }

    @SaCheckPermission("focus:dashboard:workload")
    @GetMapping("/workload")
    public R<FocusDashboardWorkloadVo> workload(@RequestParam(required = false) String from,
                                                @RequestParam(required = false) String to,
                                                @RequestParam(required = false) Long userId) {
        return R.ok(dashboardService.workload(from, to, userId));
    }
}
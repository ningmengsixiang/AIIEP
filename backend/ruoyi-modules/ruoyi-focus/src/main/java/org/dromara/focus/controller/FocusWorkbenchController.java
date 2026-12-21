package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.vo.FocusWorkbenchSummaryVo;
import org.dromara.focus.service.IFocusWorkbenchService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 角色工作台接口（F1.7 / AC-15 / T09）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/workbench")
public class FocusWorkbenchController extends BaseController {

    private final IFocusWorkbenchService workbenchService;

    /** 角色工作台待办与提醒聚合（按登录角色与负责儿童范围实时查询） */
    @SaCheckPermission("focus:workbench:view")
    @GetMapping("/summary")
    public R<FocusWorkbenchSummaryVo> summary() {
        return R.ok(workbenchService.summary());
    }
}
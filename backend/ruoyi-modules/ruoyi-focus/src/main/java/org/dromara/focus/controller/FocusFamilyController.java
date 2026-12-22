package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusFamilyBindCodeBo;
import org.dromara.focus.service.IFocusParentAppService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 家庭支持管理端接口：家长绑定码生成（T31，治疗师 / 医师派发一次性邀请码）。
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/family")
public class FocusFamilyController extends BaseController {

    private final IFocusParentAppService parentAppService;

    @SaCheckPermission("focus:child:query")
    @Log(title = "家长绑定码生成", businessType = BusinessType.INSERT)
    @PostMapping("/bind-code")
    public R<Map<String, Object>> createBindCode(@Validated @RequestBody FocusFamilyBindCodeBo bo) {
        return R.ok(parentAppService.createBindCode(bo));
    }
}
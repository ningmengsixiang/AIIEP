package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusOrgProfileBo;
import org.dromara.focus.domain.vo.FocusOrgProfileVo;
import org.dromara.focus.service.IFocusOrgProfileService;
import org.dromara.focus.service.ITenantProvisioningService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 机构资料与租户初始化接口（F1.1 / SDD T03）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/org")
public class FocusOrgController extends BaseController {

    private final IFocusOrgProfileService orgProfileService;
    private final ITenantProvisioningService tenantProvisioningService;

    /** 查询当前租户机构资料 */
    @SaCheckPermission(value = {"focus:workbench:view", "focus:org:edit"}, mode = SaMode.OR)
    @GetMapping("/profile")
    public R<FocusOrgProfileVo> profile() {
        return R.ok(orgProfileService.queryProfile());
    }

    /** 编辑当前租户机构资料 */
    @SaCheckPermission("focus:org:edit")
    @Log(title = "机构资料", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/profile")
    public R<Void> updateProfile(@Validated @RequestBody FocusOrgProfileBo bo) {
        orgProfileService.updateProfile(bo);
        return R.ok();
    }

    /** 平台超管重试租户初始化（幂等） */
    @SaCheckPermission("system:tenant:edit")
    @Log(title = "租户初始化", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/provision/{tenantId}")
    public R<Void> provision(@PathVariable String tenantId) {
        tenantProvisioningService.provisionByTenantId(tenantId);
        return R.ok();
    }
}

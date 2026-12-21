package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusReferralBo;
import org.dromara.focus.domain.bo.FocusReferralCancelBo;
import org.dromara.focus.domain.bo.FocusReferralCompleteBo;
import org.dromara.focus.domain.bo.FocusReferralSaveBo;
import org.dromara.focus.domain.vo.FocusReferralVo;
import org.dromara.focus.service.IFocusReferralService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 转介与安置接口（F2.4 / T08）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/referral")
public class FocusReferralController extends BaseController {

    private final IFocusReferralService referralService;

    /** 转介列表（按数据范围过滤） */
    @SaCheckPermission("focus:referral:list")
    @GetMapping("/list")
    public TableDataInfo<FocusReferralVo> list(FocusReferralBo bo, PageQuery pageQuery) {
        return referralService.queryPageList(bo, pageQuery);
    }

    /** 登记转介 */
    @SaCheckPermission("focus:referral:add")
    @Log(title = "转介安置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Valid @RequestBody FocusReferralSaveBo bo) {
        return R.ok(referralService.add(bo));
    }

    /** 修改转介（仅已登记状态） */
    @SaCheckPermission("focus:referral:edit")
    @Log(title = "转介安置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Valid @RequestBody FocusReferralSaveBo bo) {
        referralService.edit(bo);
        return R.ok();
    }

    /** 完成转介（转出可带 createGrant=true 同步创建跨机构只读授权） */
    @SaCheckPermission("focus:referral:complete")
    @Log(title = "转介安置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/complete")
    public R<Long> complete(@PathVariable Long id,
                            @RequestBody(required = false) FocusReferralCompleteBo bo) {
        return R.ok(referralService.complete(id, bo));
    }

    /** 取消转介（仅已登记状态，必填取消原因并写入审计） */
    @SaCheckPermission("focus:referral:complete")
    @Log(title = "转介安置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id, @Valid @RequestBody FocusReferralCancelBo bo) {
        referralService.cancel(id, bo);
        return R.ok();
    }
}
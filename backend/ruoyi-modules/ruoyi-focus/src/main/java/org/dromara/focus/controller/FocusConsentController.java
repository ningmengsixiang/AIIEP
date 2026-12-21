package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusConsentBo;
import org.dromara.focus.domain.bo.FocusConsentSignBo;
import org.dromara.focus.domain.bo.FocusConsentWithdrawBo;
import org.dromara.focus.domain.vo.FocusConsentValidVo;
import org.dromara.focus.domain.vo.FocusConsentVo;
import org.dromara.focus.service.IFocusConsentService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 知情同意接口（F2.2 / R01 / R02 / T07）
 *
 * <p>权限：focus:consent:list（列表 / 有效同意 / 采集前置校验）、focus:consent:add（签署）、
 * focus:consent:withdraw（撤回）。四个接口与 SDD 第 5.4 节一致；另提供
 * GET /focus/consent/check 作为各采集入口的统一前置校验（见 S1 验收记录设计偏差）。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/consent")
public class FocusConsentController extends BaseController {

    private final IFocusConsentService consentService;

    /** 同意记录分页列表 */
    @SaCheckPermission("focus:consent:list")
    @GetMapping("/list")
    public TableDataInfo<FocusConsentVo> list(FocusConsentBo bo, PageQuery pageQuery) {
        return consentService.queryPageList(bo, pageQuery);
    }

    /** 签署知情同意 */
    @SaCheckPermission("focus:consent:add")
    @Log(title = "知情同意", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Valid @RequestBody FocusConsentSignBo bo) {
        return R.ok(consentService.sign(bo));
    }

    /** 撤回知情同意（立即生效，需填写原因） */
    @SaCheckPermission("focus:consent:withdraw")
    @Log(title = "知情同意", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/withdraw")
    public R<Void> withdraw(@PathVariable Long id, @Valid @RequestBody FocusConsentWithdrawBo bo) {
        consentService.withdraw(id, bo);
        return R.ok();
    }

    /** 当前有效同意（含 scope 位；无有效同意返回 data=null） */
    @SaCheckPermission("focus:consent:list")
    @GetMapping("/valid/{childId}")
    public R<FocusConsentValidVo> valid(@PathVariable Long childId) {
        return R.ok(consentService.queryValid(childId));
    }

    /**
     * 采集前置校验（调用 ConsentGuard）：scope 缺省为 1（评估与训练数据），
     * 有效同意缺失返回 40301，未勾选对应范围位返回 40302，通过时返回命中的有效同意。
     */
    @SaCheckPermission(value = {"focus:consent:list", "focus:child:query"}, mode = SaMode.OR)
    @GetMapping("/check")
    public R<FocusConsentValidVo> check(@RequestParam Long childId,
                                        @RequestParam(required = false) Integer scope) {
        return R.ok(consentService.checkConsent(childId, scope));
    }
}
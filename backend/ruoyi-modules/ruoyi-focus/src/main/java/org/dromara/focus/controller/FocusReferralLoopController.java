package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusReferralLoopActionBo;
import org.dromara.focus.domain.bo.FocusReferralLoopBo;
import org.dromara.focus.domain.bo.FocusReferralLoopCreateBo;
import org.dromara.focus.domain.vo.FocusReferralLoopDetailVo;
import org.dromara.focus.domain.vo.FocusReferralLoopTimelineVo;
import org.dromara.focus.domain.vo.FocusReferralLoopVo;
import org.dromara.focus.service.IFocusReferralLoopService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 跨机构转介闭环管理端接口（F19.3 / AC-63 / T27）。
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/referral/loop")
public class FocusReferralLoopController extends BaseController {

    private final IFocusReferralLoopService referralLoopService;

    @SaCheckPermission("focus:referralLoop:query")
    @GetMapping("/list")
    public TableDataInfo<FocusReferralLoopVo> list(FocusReferralLoopBo bo, PageQuery pageQuery) {
        return referralLoopService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("focus:referralLoop:query")
    @GetMapping("/{id}")
    public R<FocusReferralLoopDetailVo> detail(@PathVariable Long id) {
        return R.ok(referralLoopService.queryDetail(id));
    }

    @SaCheckPermission("focus:referralLoop:add")
    @Log(title = "转介闭环", businessType = BusinessType.INSERT)
    @PostMapping
    public R<FocusReferralLoopTimelineVo> add(@Valid @RequestBody FocusReferralLoopCreateBo bo) {
        return R.ok(referralLoopService.create(bo));
    }

    @SaCheckPermission("focus:referralLoop:submit")
    @Log(title = "提交转介家长确认", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/submit")
    public R<FocusReferralLoopTimelineVo> submit(@PathVariable Long id,
                                                 @RequestBody(required = false) FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.submit(id, bo == null ? null : bo.getReason()));
    }

    /** 管理端代家长确认（T31 家长 H5 落地后由家长 token 接口复用同一服务方法） */
    @SaCheckPermission("focus:referralLoop:submit")
    @Log(title = "家长确认转介", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/confirm-parent")
    public R<FocusReferralLoopTimelineVo> confirmParent(@PathVariable Long id,
                                                        @RequestBody(required = false) FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.confirmParent(id, bo == null ? null : bo.getReason()));
    }

    @SaCheckPermission("focus:referralLoop:withdraw")
    @Log(title = "撤回转介", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/withdraw")
    public R<FocusReferralLoopTimelineVo> withdraw(@PathVariable Long id,
                                                   @RequestBody(required = false) FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.withdraw(id, bo == null ? null : bo.getReason()));
    }

    @SaCheckPermission("focus:referralLoop:resend")
    @Log(title = "重发转介", businessType = BusinessType.INSERT)
    @PostMapping("/{id}/resend")
    public R<FocusReferralLoopTimelineVo> resend(@PathVariable Long id,
                                                 @RequestBody(required = false) FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.resend(id, bo == null ? null : bo.getReason()));
    }

    @SaCheckPermission("focus:referralLoop:accept")
    @Log(title = "接案转介", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/accept")
    public R<FocusReferralLoopTimelineVo> accept(@PathVariable Long id,
                                                 @RequestBody(required = false) FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.accept(id, bo == null ? null : bo.getReason()));
    }

    @SaCheckPermission("focus:referralLoop:reject")
    @Log(title = "拒收转介", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/reject")
    public R<FocusReferralLoopTimelineVo> reject(@PathVariable Long id,
                                                 @RequestBody(required = false) FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.reject(id, bo == null ? null : bo.getReason()));
    }

    @SaCheckPermission("focus:referralLoop:start")
    @Log(title = "开始转介服务", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/start")
    public R<FocusReferralLoopTimelineVo> start(@PathVariable Long id,
                                                @RequestBody(required = false) FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.start(id, bo == null ? null : bo.getReason()));
    }

    @SaCheckPermission("focus:referralLoop:complete")
    @Log(title = "完成转介服务", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/complete")
    public R<FocusReferralLoopTimelineVo> complete(@PathVariable Long id,
                                                   @RequestBody(required = false) FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.complete(id, bo == null ? null : bo.getReason()));
    }

    /** 手动关闭（closeType 1–5、reason 必填；菜单未单列关闭按钮，沿用 complete 权限） */
    @SaCheckPermission("focus:referralLoop:complete")
    @Log(title = "关闭转介", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/close")
    public R<FocusReferralLoopTimelineVo> close(@PathVariable Long id,
                                                @Valid @RequestBody FocusReferralLoopActionBo bo) {
        return R.ok(referralLoopService.close(id, bo));
    }
}

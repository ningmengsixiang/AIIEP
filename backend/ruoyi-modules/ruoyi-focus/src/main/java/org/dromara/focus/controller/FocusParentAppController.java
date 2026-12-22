package org.dromara.focus.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.config.ParentAuthInterceptor;
import org.dromara.focus.domain.bo.FocusParentActionBo;
import org.dromara.focus.domain.bo.FocusParentBindBo;
import org.dromara.focus.domain.bo.FocusParentLoginBo;
import org.dromara.focus.domain.bo.FocusParentNotifyPrefBo;
import org.dromara.focus.domain.bo.FocusParentProfileBo;
import org.dromara.focus.domain.bo.FocusParentSendCodeBo;
import org.dromara.focus.domain.vo.FocusParentChildVo;
import org.dromara.focus.domain.vo.FocusParentGrantVo;
import org.dromara.focus.domain.vo.FocusParentLoginVo;
import org.dromara.focus.domain.vo.FocusParentMessageVo;
import org.dromara.focus.domain.vo.FocusParentProfileVo;
import org.dromara.focus.service.IFocusParentAppService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 家长端 H5 接口（/api/parent，独立 parent token，不与管理端互通；F17.1 / F17.8 / F19.9 / T31）。
 *
 * <p>除 send-code / login 外均由 {@link ParentAuthInterceptor} 校验 Bearer 家长 token；
 * 所有儿童数据访问先在服务层校验本人有效绑定。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/parent")
public class FocusParentAppController extends BaseController {

    private final IFocusParentAppService parentAppService;

    // ==================== 认证 ====================

    @PostMapping("/auth/send-code")
    public R<Map<String, Object>> sendCode(@Validated @RequestBody FocusParentSendCodeBo bo) {
        return R.ok(parentAppService.sendCode(bo));
    }

    @PostMapping("/auth/login")
    public R<FocusParentLoginVo> login(@Validated @RequestBody FocusParentLoginBo bo) {
        return R.ok(parentAppService.login(bo));
    }

    @PostMapping("/auth/logout")
    public R<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        parentAppService.logout(authorization);
        return R.ok();
    }

    // ==================== 我的 / 隐私 ====================

    @GetMapping("/me")
    public R<FocusParentProfileVo> me(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId) {
        return R.ok(parentAppService.me(guardianId));
    }

    @PutMapping("/me")
    public R<FocusParentProfileVo> updateMe(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                            @Validated @RequestBody FocusParentProfileBo bo) {
        return R.ok(parentAppService.updateProfile(guardianId, bo));
    }

    @PutMapping("/me/notify-pref")
    public R<FocusParentProfileVo> updateNotifyPref(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @RequestBody FocusParentNotifyPrefBo bo) {
        return R.ok(parentAppService.updateNotifyPref(guardianId, bo));
    }

    @PostMapping("/me/privacy-agree")
    public R<FocusParentProfileVo> agreePrivacy(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId) {
        return R.ok(parentAppService.agreePrivacy(guardianId));
    }

    @PostMapping("/me/close")
    public R<Void> closeAccount(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                @RequestHeader(value = "Authorization", required = false) String authorization,
                                @RequestBody(required = false) FocusParentActionBo bo) {
        parentAppService.closeAccount(guardianId, authorization, bo);
        return R.ok();
    }

    // ==================== 儿童与绑定 ====================

    @GetMapping("/children")
    public R<List<FocusParentChildVo>> children(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId) {
        return R.ok(parentAppService.children(guardianId));
    }

    @PostMapping("/bind")
    public R<FocusParentChildVo> bind(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                      @Validated @RequestBody FocusParentBindBo bo) {
        return R.ok(parentAppService.bind(guardianId, bo));
    }

    @PostMapping("/children/{bindingId}/unbind")
    public R<Void> unbind(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                          @PathVariable Long bindingId,
                          @RequestBody(required = false) FocusParentActionBo bo) {
        parentAppService.unbind(guardianId, bindingId, bo);
        return R.ok();
    }

    @PostMapping("/children/{bindingId}/primary")
    public R<FocusParentChildVo> setPrimary(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                            @PathVariable Long bindingId) {
        return R.ok(parentAppService.setPrimary(guardianId, bindingId));
    }

    @GetMapping("/children/{childId}/consents")
    public R<List<Map<String, Object>>> consents(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long childId) {
        return R.ok(parentAppService.consents(guardianId, childId));
    }

    // ==================== 授权中心 ====================

    @GetMapping("/grants")
    public R<List<FocusParentGrantVo>> grants(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId) {
        return R.ok(parentAppService.grants(guardianId));
    }

    @PostMapping("/grants/{grantId}/revoke")
    public R<FocusParentGrantVo> revokeGrant(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long grantId,
        @RequestBody(required = false) FocusParentActionBo bo) {
        return R.ok(parentAppService.revokeGrant(guardianId, grantId, bo));
    }

    @PostMapping("/grants/{grantId}/renew")
    public R<FocusParentGrantVo> renewGrant(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long grantId,
        @RequestBody(required = false) FocusParentActionBo bo) {
        return R.ok(parentAppService.renewGrant(guardianId, grantId, bo));
    }

    // ==================== 消息 ====================

    @GetMapping("/messages")
    public R<List<FocusParentMessageVo>> messages(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @RequestParam(required = false) Boolean unreadOnly) {
        return R.ok(parentAppService.messages(guardianId, unreadOnly));
    }

    @PostMapping("/messages/{id}/read")
    public R<Map<String, Object>> readMessage(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable String id) {
        return R.ok(parentAppService.readMessage(guardianId, id));
    }
}
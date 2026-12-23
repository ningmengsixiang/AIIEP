package org.dromara.focus.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.config.ParentAuthInterceptor;
import org.dromara.focus.service.IFocusParentConsentService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 家长端同意签署与按位撤回（/api/parent，T35/T51） */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/parent")
public class FocusParentConsentController extends BaseController {

    private final IFocusParentConsentService parentConsentService;

    @PostMapping("/children/{childId}/consents")
    public R<Map<String, Object>> sign(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long childId,
        @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(parentConsentService.sign(guardianId, childId, body));
    }

    @PostMapping("/consents/{consentId}/withdraw")
    public R<Map<String, Object>> withdraw(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long consentId,
        @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(parentConsentService.withdraw(guardianId, consentId, body));
    }
}

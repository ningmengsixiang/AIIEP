package org.dromara.focus.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.IFocusScreenService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 筛查分析回调（HMAC-SHA256 验签，签名失败 401）（T36） */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/parent/screen/analysis-callback")
public class FocusScreenCallbackController extends BaseController {

    private final IFocusScreenService screenService;

    @PostMapping
    public R<Map<String, Object>> callback(@RequestBody String rawBody,
                                           @RequestHeader(value = "X-Screen-Signature", required = false) String signature) {
        return R.ok(screenService.handleCallback(rawBody, signature));
    }
}

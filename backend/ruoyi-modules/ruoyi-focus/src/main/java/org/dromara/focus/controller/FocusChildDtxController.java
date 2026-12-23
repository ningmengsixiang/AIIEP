package org.dromara.focus.controller;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.IFocusDtxDialogService;
import org.dromara.focus.service.IFocusDtxSessionService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 儿童端数字疗法 API（配对码换 2 小时 token；独立 token 校验，不走机构登录）。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/child-api/dtx")
public class FocusChildDtxController extends BaseController {

    private final IFocusDtxSessionService sessionService;
    private final IFocusDtxDialogService dialogService;

    @PostMapping("/pair")
    public R<Map<String, Object>> pair(@RequestBody Map<String, Object> body) {
        return R.ok(sessionService.pair(body == null ? null : String.valueOf(body.get("pairCode"))));
    }

    @GetMapping("/context")
    public R<Map<String, Object>> context(@RequestHeader(value = "Authorization", required = false) String auth,
                                          @RequestHeader(value = "X-Child-Token", required = false) String childToken) {
        return R.ok(sessionService.context(token(auth, childToken)));
    }

    @PostMapping("/sessions/start")
    public R<Map<String, Object>> start(@RequestHeader(value = "Authorization", required = false) String auth,
                                        @RequestHeader(value = "X-Child-Token", required = false) String childToken,
                                        @RequestBody Map<String, Object> body) {
        return R.ok(sessionService.start(token(auth, childToken), body));
    }

    @PostMapping("/sessions/{sessionId}/dialog")
    public R<Map<String, Object>> dialog(@RequestHeader(value = "Authorization", required = false) String auth,
                                         @RequestHeader(value = "X-Child-Token", required = false) String childToken,
                                         @PathVariable String sessionId,
                                         @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(dialogService.dialog(token(auth, childToken), sessionId, body));
    }

    @PostMapping("/sessions/{sessionId}/finish")
    public R<Map<String, Object>> finish(@RequestHeader(value = "Authorization", required = false) String auth,
                                         @RequestHeader(value = "X-Child-Token", required = false) String childToken,
                                         @PathVariable String sessionId,
                                         @RequestBody Map<String, Object> body) {
        return R.ok(sessionService.finish(token(auth, childToken), sessionId, body));
    }

    @PostMapping("/sessions/{sessionId}/abort")
    public R<Map<String, Object>> abort(@RequestHeader(value = "Authorization", required = false) String auth,
                                        @RequestHeader(value = "X-Child-Token", required = false) String childToken,
                                        @PathVariable String sessionId,
                                        @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(sessionService.abort(token(auth, childToken), sessionId, body));
    }

    @PostMapping("/sessions/{sessionId}/safety")
    public R<Map<String, Object>> safety(@RequestHeader(value = "Authorization", required = false) String auth,
                                         @RequestHeader(value = "X-Child-Token", required = false) String childToken,
                                         @PathVariable String sessionId,
                                         @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? new java.util.HashMap<>() : new java.util.HashMap<>(body);
        b.put("sessionId", sessionId);
        return R.ok(sessionService.safety(token(auth, childToken), b));
    }

    private static String token(String auth, String childToken) {
        if (StrUtil.isNotBlank(childToken)) return childToken.trim();
        if (StrUtil.isBlank(auth)) return null;
        String a = auth.trim();
        return a.startsWith("Bearer ") ? a.substring(7).trim() : a;
    }
}

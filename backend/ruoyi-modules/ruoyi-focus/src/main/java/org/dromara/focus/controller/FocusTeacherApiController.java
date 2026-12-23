package org.dromara.focus.controller;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.service.InclusiveService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** 教师快评 H5 接口（T43 / T45 / T51；/api/teacher/** 独立教师 token）。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/teacher")
public class FocusTeacherApiController {
    private final InclusiveService service;

    private Map<String, Object> teacher(String xToken, String auth) {
        String token = StrUtil.isNotBlank(xToken) ? xToken : auth;
        if (StrUtil.isNotBlank(token) && token.startsWith("Bearer ")) token = token.substring(7);
        return service.requireTeacher(token);
    }

    @SuppressWarnings("unchecked")
    private <T> T run(String xToken, String auth, Function<Map<String, Object>, ?> fn) {
        Map<String, Object> t = teacher(xToken, auth);
        return (T) TenantHelper.dynamic(StrUtil.toString(t.get("tenantId")), () -> fn.apply(t));
    }

    @PostMapping("/auth/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, Object> body) { return R.ok(service.teacherLogin(body)); }

    @GetMapping("/me")
    public R<Map<String, Object>> me(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                     @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<Map<String, Object>>run(token, auth, t -> t));
    }

    @GetMapping("/students")
    public R<List<Map<String, Object>>> students(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                                 @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<List<Map<String, Object>>>run(token, auth, service::teacherStudents));
    }

    @PostMapping("/quick")
    public R<Map<String, Object>> quick(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                        @RequestHeader(value = "Authorization", required = false) String auth,
                                        @RequestBody Map<String, Object> body) {
        return R.ok(this.<Map<String, Object>>run(token, auth, t -> service.quickSave(t, body)));
    }

    @GetMapping("/quick/list")
    public R<List<Map<String, Object>>> quickList(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                                  @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<List<Map<String, Object>>>run(token, auth, service::teacherObservations));
    }

    @GetMapping("/strategies")
    public R<List<Map<String, Object>>> strategies(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                                   @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<List<Map<String, Object>>>run(token, auth, t -> service.confirmedCardsForTeacher(
            Long.parseLong(String.valueOf(t.get("userId"))), String.valueOf(t.get("tenantId")))));
    }

    @PostMapping("/strategies/{id}/use")
    public R<Map<String, Object>> useStrategy(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                              @RequestHeader(value = "Authorization", required = false) String auth,
                                              @PathVariable Long id) {
        return R.ok(this.<Map<String, Object>>run(token, auth, t -> service.useCard(id, t)));
    }

    @GetMapping("/templates")
    public R<List<Map<String, Object>>> templates(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                                  @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<List<Map<String, Object>>>run(token, auth, t -> service.activeTemplatesForTeacher(String.valueOf(t.get("tenantId")))));
    }

    @GetMapping("/kits")
    public R<List<Map<String, Object>>> kits(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                             @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<List<Map<String, Object>>>run(token, auth, t -> service.kitsForTeacher(String.valueOf(t.get("tenantId")))));
    }

    @GetMapping("/kits/{id}/download")
    public void downloadKit(@PathVariable Long id, @RequestHeader(value = "X-Teacher-Token", required = false) String token,
                            @RequestHeader(value = "Authorization", required = false) String auth,
                            HttpServletResponse response) throws IOException {
        byte[] pdf = this.<byte[]>run(token, auth, t -> service.exportKitPdfForTeacher(id, t));
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=toolkit-" + id + ".pdf");
        response.getOutputStream().write(pdf);
        response.flushBuffer();
    }

    @GetMapping("/tasks")
    public R<List<Map<String, Object>>> tasks(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                              @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<List<Map<String, Object>>>run(token, auth, service::teacherTasks));
    }

    @GetMapping("/messages")
    public R<List<Map<String, Object>>> messages(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                                 @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<List<Map<String, Object>>>run(token, auth, service::teacherMessages));
    }

    @GetMapping("/itinerant/list")
    public R<List<Map<String, Object>>> itinerants(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                                   @RequestHeader(value = "Authorization", required = false) String auth) {
        return R.ok(this.<List<Map<String, Object>>>run(token, auth, service::itinerantsForTeacher));
    }

    @PostMapping("/itinerant/save")
    public R<Map<String, Object>> saveItinerant(@RequestHeader(value = "X-Teacher-Token", required = false) String token,
                                                @RequestHeader(value = "Authorization", required = false) String auth,
                                                @RequestBody Map<String, Object> body) {
        return R.ok(this.<Map<String, Object>>run(token, auth, t -> service.saveItinerant(body, t)));
    }
}

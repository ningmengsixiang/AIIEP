package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.AssistService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** 辅助检查管理端（T46–T49；菜单 20111/20112/20113）。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus")
public class FocusAssistController extends BaseController {
    private final AssistService service;

    @SaCheckPermission("focus:assist:query")
    @GetMapping("/assist/exam/list")
    public R<List<Map<String, Object>>> exams(@RequestParam(required = false) String keyword, @RequestParam(required = false) String status,
                                              @RequestParam(required = false) String examType) {
        return R.ok(service.exams(keyword, status, examType));
    }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/exam/create")
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) { return R.ok(service.createExam(body)); }

    @SaCheckPermission("focus:assist:query")
    @GetMapping("/assist/exam/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) { return R.ok(service.examDetail(id)); }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/exam/{id}/eye-capture")
    public R<Map<String, Object>> eyeCapture(@PathVariable Long id, @RequestBody Map<String, Object> body) { return R.ok(service.eyeCapture(id, body)); }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/exam/{id}/quality-resolve")
    public R<Map<String, Object>> resolveQuality(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(service.resolveQuality(id, body == null ? Map.of() : body));
    }

    @SaCheckPermission("focus:assist:edit")
    @PostMapping("/assist/exam/{id}/eeg-report")
    public R<Map<String, Object>> uploadEeg(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                                            @RequestParam(required = false) String reportDate,
                                            @RequestParam(required = false) String device,
                                            @RequestParam(required = false) String conclusion) {
        Map<String, Object> b = new java.util.HashMap<>();
        b.put("reportDate", reportDate); b.put("device", device); b.put("conclusion", conclusion);
        return R.ok(service.uploadEeg(id, file, b));
    }

    @SaCheckPermission("focus:assist:edit")
    @PostMapping("/assist/exam/{id}/eeg-info")
    public R<Map<String, Object>> eegInfo(@PathVariable Long id, @RequestBody Map<String, Object> body) { return R.ok(service.patchEegInfo(id, body)); }

    @SaCheckPermission("focus:assist:query")
    @GetMapping("/assist/exam/{id}/eeg-file")
    public void eegFile(@PathVariable Long id, HttpServletResponse response) throws IOException {
        Map<String, Object> f = service.privateReportFile(id);
        response.setContentType("application/octet-stream");
        response.setHeader("Content-Disposition", "attachment; filename=report." + f.get("type"));
        response.getOutputStream().write((byte[]) f.get("bytes"));
        response.flushBuffer();
    }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/exam/{id}/annotations")
    public R<Map<String, Object>> annotations(@PathVariable Long id, @RequestBody Map<String, Object> body) { return R.ok(service.saveAnnotations(id, body)); }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/exam/{id}/ai-draft")
    public R<Map<String, Object>> aiDraft(@PathVariable Long id) { return R.ok(service.aiDraft(id)); }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/exam/{id}/submit")
    public R<Map<String, Object>> submit(@PathVariable Long id) { return R.ok(service.submitInterpretation(id)); }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/exam/{id}/confirm")
    public R<Map<String, Object>> confirm(@PathVariable Long id, @RequestBody Map<String, Object> body) { return R.ok(service.confirm(id, body)); }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/exam/{id}/invalidate")
    public R<Map<String, Object>> invalidate(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(service.invalidate(id, body == null ? Map.of() : body));
    }

    @SaCheckPermission("focus:assist:query")
    @GetMapping("/assist/assessment/{assessmentId}/selectable")
    public R<Map<String, Object>> selectable(@PathVariable Long assessmentId) { return R.ok(service.selectableForAssessment(assessmentId)); }

    @SaCheckPermission("focus:assist:query")
    @PostMapping("/assist/assessment/{assessmentId}/summary")
    public R<Map<String, Object>> summary(@PathVariable Long assessmentId, @RequestBody Map<String, Object> body) {
        return R.ok(service.bindSummary(assessmentId, body));
    }

    @SaCheckPermission("focus:device:query")
    @GetMapping("/device/list")
    public R<List<Map<String, Object>>> devices(@RequestParam(required = false) String keyword, @RequestParam(required = false) String status) {
        return R.ok(service.devices(keyword, status));
    }

    @SaCheckPermission("focus:device:query")
    @PostMapping("/device/save")
    public R<Map<String, Object>> saveDevice(@RequestBody Map<String, Object> body) { return R.ok(service.saveDevice(body)); }

    @SaCheckPermission("focus:device:query")
    @PostMapping("/device/{id}/status/{status}")
    public R<Map<String, Object>> deviceStatus(@PathVariable Long id, @PathVariable String status) { return R.ok(service.deviceStatus(id, status)); }
}

package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.InclusiveService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** 融合教育管理端（T42–T45 / T51；菜单 20141–20146）。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/inclusive")
public class FocusInclusiveController extends BaseController {
    private final InclusiveService service;

    /* T42 负责学生 */
    @SaCheckPermission("focus:classroomObs:query")
    @GetMapping("/student/list")
    public R<List<Map<String, Object>>> students(@RequestParam(required = false) String keyword) { return R.ok(service.adminStudents(keyword)); }

    @SaCheckPermission("focus:classroomObs:query")
    @GetMapping("/student/teachers")
    public R<List<Map<String, Object>>> teachers() { return R.ok(service.teachers()); }

    @SaCheckPermission("focus:classroomObs:query")
    @PostMapping("/student/assign")
    public R<Map<String, Object>> assign(@RequestBody Map<String, Object> body) { return R.ok(service.assignStudent(body)); }

    @SaCheckPermission("focus:classroomObs:query")
    @DeleteMapping("/student/{id}")
    public R<Void> remove(@PathVariable Long id) { service.removeStudent(id); return R.ok(); }

    @SaCheckPermission("focus:classroomObs:query")
    @GetMapping("/student/scope/{teacherId}")
    public R<List<Map<String, Object>>> scope(@PathVariable Long teacherId) {
        return R.ok(service.scopeStudents(teacherId, org.dromara.common.tenant.helper.TenantHelper.getTenantId()));
    }

    /* T43 课堂快评 */
    @SaCheckPermission("focus:classroomObs:query")
    @GetMapping("/observation/list")
    public R<List<Map<String, Object>>> observations(@RequestParam(required = false) String keyword, @RequestParam(required = false) String status) {
        return R.ok(service.adminObservations(keyword, status));
    }

    @SaCheckPermission("focus:classroomObs:query")
    @GetMapping("/observation/{id}")
    public R<Map<String, Object>> observation(@PathVariable Long id) { return R.ok(service.observationDetail(id)); }

    @SaCheckPermission("focus:classroomObs:query")
    @PostMapping("/observation/{id}/review")
    public R<Map<String, Object>> review(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(service.reviewObservation(id, body == null ? Map.of() : body));
    }

    /* T44 策略卡 / 模板 / 工具包 */
    @SaCheckPermission("focus:strategyCard:query")
    @GetMapping("/adapt/list")
    public R<List<Map<String, Object>>> cards(@RequestParam(required = false) String keyword, @RequestParam(required = false) String status) {
        return R.ok(service.cards(keyword, status, false));
    }

    @SaCheckPermission("focus:strategyCard:query")
    @PostMapping("/adapt/generate-from-goal")
    public R<Map<String, Object>> fromGoal(@RequestBody Map<String, Object> body) { return R.ok(service.generateFromGoal(body)); }

    @SaCheckPermission("focus:strategyCard:query")
    @PostMapping("/adapt/generate-from-template")
    public R<Map<String, Object>> fromTemplate(@RequestBody Map<String, Object> body) { return R.ok(service.generateFromTemplate(body)); }

    @SaCheckPermission("focus:strategyCard:query")
    @PostMapping("/adapt/ai-draft")
    public R<Map<String, Object>> aiDraft(@RequestBody Map<String, Object> body) { return R.ok(service.aiDraft(body)); }

    @SaCheckPermission("focus:strategyCard:query")
    @PostMapping("/adapt/{id}/confirm")
    public R<Map<String, Object>> confirm(@PathVariable Long id) { return R.ok(service.confirmCard(id)); }

    @SaCheckPermission("focus:strategyCard:query")
    @PostMapping("/adapt/{id}/stop")
    public R<Map<String, Object>> stop(@PathVariable Long id) { return R.ok(service.stopCard(id)); }

    @SaCheckPermission("focus:strategyCard:query")
    @PostMapping("/adapt/{id}/use")
    public R<Map<String, Object>> use(@PathVariable Long id) { return R.ok(service.useCard(id, null)); }

    @SaCheckPermission("focus:strategyTemplate:query")
    @GetMapping("/strategy/list")
    public R<List<Map<String, Object>>> templates() { return R.ok(service.templates()); }

    @SaCheckPermission("focus:strategyTemplate:query")
    @PostMapping("/strategy/save")
    public R<Map<String, Object>> saveTemplate(@RequestBody Map<String, Object> body) { return R.ok(service.saveTemplate(body)); }

    @SaCheckPermission("focus:strategyTemplate:query")
    @PostMapping("/strategy/{id}/status/{status}")
    public R<Map<String, Object>> templateStatus(@PathVariable Long id, @PathVariable String status) { return R.ok(service.templateStatus(id, status)); }

    @SaCheckPermission("focus:strategyTemplate:query")
    @PostMapping("/strategy/{id}/copy")
    public R<Map<String, Object>> copyTemplate(@PathVariable Long id) { return R.ok(service.copyTemplate(id)); }

    @SaCheckPermission("focus:inclusiveKit:query")
    @GetMapping("/kit/list")
    public R<List<Map<String, Object>>> kits() { return R.ok(service.kits()); }

    @SaCheckPermission("focus:inclusiveKit:query")
    @PostMapping("/kit/save")
    public R<Map<String, Object>> saveKit(@RequestBody Map<String, Object> body) { return R.ok(service.saveKit(body)); }

    @SaCheckPermission("focus:inclusiveKit:query")
    @GetMapping("/kit/{id}/export")
    public void exportKit(@PathVariable Long id, HttpServletResponse response) throws IOException {
        byte[] pdf = service.exportKitPdf(id);
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=toolkit-" + id + ".pdf");
        response.getOutputStream().write(pdf);
        response.flushBuffer();
    }

    /* T45 资源教室排课 */
    @SaCheckPermission("focus:inclusiveRoom:query")
    @GetMapping("/room/list")
    public R<List<Map<String, Object>>> roomWeek(@RequestParam(required = false) String weekStart) { return R.ok(service.roomWeek(weekStart)); }

    @SaCheckPermission("focus:inclusiveRoom:query")
    @PostMapping("/room/save")
    public R<Map<String, Object>> saveRoom(@RequestBody Map<String, Object> body) { return R.ok(service.saveRoom(body)); }

    @SaCheckPermission("focus:inclusiveRoom:query")
    @DeleteMapping("/room/{id}")
    public R<Void> deleteRoom(@PathVariable Long id) { service.deleteRoom(id); return R.ok(); }

    /* T51 巡回指导 / 评量观察联动 */
    @SaCheckPermission("focus:itinerant:query")
    @GetMapping("/itinerant/list")
    public R<List<Map<String, Object>>> itinerants(@RequestParam(required = false) String keyword) { return R.ok(service.itinerants(keyword)); }

    @SaCheckPermission("focus:itinerant:query")
    @PostMapping("/itinerant/save")
    public R<Map<String, Object>> saveItinerant(@RequestBody Map<String, Object> body) { return R.ok(service.saveItinerant(body, null)); }

    @SaCheckPermission("focus:classroomObs:query")
    @GetMapping("/eval-observations")
    public R<Map<String, Object>> evalObservations(@RequestParam Long childId) { return R.ok(service.evalObservations(childId)); }
}

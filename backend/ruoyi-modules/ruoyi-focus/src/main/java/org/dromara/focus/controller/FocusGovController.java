package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.focus.service.GovService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** 治理 / 协同 / 区域 / 场景编辑 / 开放接口（T50、T52、T53、T54）。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus")
public class FocusGovController {
    private final GovService service;

    /* T50 模型版本 */
    @SaCheckPermission("focus:screenModel:query")
    @GetMapping("/screen-model/list")
    public R<List<Map<String, Object>>> models() { return R.ok(service.modelVersions()); }

    @SaCheckPermission("focus:screenModel:query")
    @GetMapping("/screen-model/current")
    public R<Map<String, Object>> current() { return R.ok(service.currentModelVersion()); }

    @SaCheckPermission("focus:screenModel:query")
    @PostMapping("/screen-model/save")
    public R<Map<String, Object>> saveModel(@RequestBody Map<String, Object> body) { return R.ok(service.saveModelVersion(body)); }

    @SaCheckPermission("focus:screenModel:query")
    @PostMapping("/screen-model/{id}/publish")
    public R<Map<String, Object>> publish(@PathVariable Long id) { return R.ok(service.publishModelVersion(id)); }

    @SaCheckPermission("focus:screenModel:query")
    @PostMapping("/screen-model/{id}/offline")
    public R<Map<String, Object>> offline(@PathVariable Long id) { return R.ok(service.offlineModelVersion(id)); }

    @SaCheckPermission("focus:screenModel:query")
    @PostMapping("/screen-model/{id}/rollback")
    public R<Map<String, Object>> rollback(@PathVariable Long id) { return R.ok(service.rollbackModelVersion(id)); }

    @SaCheckPermission("focus:screenModel:query")
    @DeleteMapping("/screen-model/{id}")
    public R<Void> delete(@PathVariable Long id) { service.deleteModelVersion(id); return R.ok(); }

    /** F16.7 数字疗法处方/场次统计进入报告 */
    @SaCheckPermission("focus:dtxSession:query")
    @GetMapping("/dtx/report/summary")
    public R<Map<String, Object>> dtxSummary(@RequestParam(required = false) Long childId,
                                             @RequestParam(required = false) String from,
                                             @RequestParam(required = false) String to) {
        return R.ok(service.dtxReportSummary(childId, from, to));
    }

    /* T52 五维协同 */
    @SaCheckPermission("focus:collab:query")
    @GetMapping("/collab/team/list")
    public R<List<Map<String, Object>>> teams(@RequestParam(required = false) Boolean onlyMine) {
        return R.ok(service.collabTeams(Boolean.TRUE.equals(onlyMine)));
    }

    @SaCheckPermission("focus:collab:query")
    @PostMapping("/collab/team/create")
    public R<Map<String, Object>> createTeam(@RequestBody Map<String, Object> body) { return R.ok(service.createCollabTeam(body)); }

    @SaCheckPermission("focus:collab:query")
    @GetMapping("/collab/team/{id}")
    public R<Map<String, Object>> team(@PathVariable Long id) { return R.ok(service.teamDetail(id)); }

    @SaCheckPermission("focus:collab:query")
    @PostMapping("/collab/team/{id}/member")
    public R<Map<String, Object>> addMember(@PathVariable Long id, @RequestBody Map<String, Object> body) { return R.ok(service.addMember(id, body)); }

    @SaCheckPermission("focus:collab:query")
    @DeleteMapping("/collab/team/{id}/member/{memberId}")
    public R<Void> removeMember(@PathVariable Long id, @PathVariable Long memberId) { service.removeMember(id, memberId); return R.ok(); }

    @SaCheckPermission("focus:collab:query")
    @PostMapping("/collab/team/{id}/dissolve")
    public R<Map<String, Object>> dissolve(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(service.dissolveTeam(id, body == null ? Map.of() : body));
    }

    @SaCheckPermission("focus:collab:query")
    @PostMapping("/collab/team/{id}/task")
    public R<Map<String, Object>> addTask(@PathVariable Long id, @RequestBody Map<String, Object> body) { return R.ok(service.addTask(id, body)); }

    @SaCheckPermission("focus:collab:query")
    @PostMapping("/collab/task/{taskId}/status/{status}")
    public R<Map<String, Object>> taskStatus(@PathVariable Long taskId, @PathVariable String status) { return R.ok(service.taskStatus(taskId, status)); }

    @SaCheckPermission("focus:collab:query")
    @PostMapping("/collab/team/{id}/meeting")
    public R<Map<String, Object>> addMeeting(@PathVariable Long id, @RequestBody Map<String, Object> body) { return R.ok(service.addMeeting(id, body)); }

    /* T52 指标口径 */
    @SaCheckPermission("focus:metric:query")
    @GetMapping("/datahub/metric/list")
    public R<List<Map<String, Object>>> metrics() { return R.ok(service.metrics()); }

    @SaCheckPermission("focus:metric:query")
    @PostMapping("/datahub/metric/save")
    public R<Map<String, Object>> saveMetric(@RequestBody Map<String, Object> body) { return R.ok(service.saveMetric(body)); }

    @SaCheckPermission("focus:metric:query")
    @PostMapping("/datahub/metric/{id}/publish")
    public R<Map<String, Object>> publishMetric(@PathVariable Long id) { return R.ok(service.publishMetric(id)); }

    @SaCheckPermission("focus:metric:query")
    @PostMapping("/datahub/metric/{id}/stop")
    public R<Map<String, Object>> stopMetric(@PathVariable Long id) { return R.ok(service.stopMetric(id)); }

    @SaCheckPermission("focus:metric:query")
    @GetMapping("/datahub/metric/query")
    public R<Map<String, Object>> queryMetric(@RequestParam String metricCode, @RequestParam(required = false) Long childId) {
        return R.ok(service.queryMetric(metricCode, childId));
    }

    /* T53 区域看板 */
    @SaCheckPermission("focus:regionDashboard:query")
    @GetMapping("/region/dashboard")
    public R<Map<String, Object>> regionDashboard(@RequestParam(required = false) String from, @RequestParam(required = false) String to) {
        return R.ok(service.regionDashboard(from, to));
    }

    @SaCheckPermission("focus:regionDashboard:query")
    @PostMapping("/region/export")
    public R<Map<String, Object>> exportRegion(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        return R.ok(service.exportRegion((String) b.get("from"), (String) b.get("to")));
    }

    /** 15 分钟临时链接下载（token 本身即临时凭证，已在 security.excludes 放行）。 */
    @GetMapping("/region/export/download")
    public void download(@RequestParam String token, HttpServletResponse response) throws IOException {
        Map<String, Object> f = service.downloadRegionExport(token);
        response.setContentType("application/vnd.ms-excel;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=" + f.get("name"));
        response.getOutputStream().write((byte[]) f.get("bytes"));
        response.flushBuffer();
    }

    /* T54 情景编辑器 */
    @SaCheckPermission("focus:dtxScene:edit")
    @GetMapping("/dtx/scene/editor/list")
    public R<List<Map<String, Object>>> editorScenes() { return R.ok(service.editorScenes()); }

    @SaCheckPermission("focus:dtxScene:edit")
    @GetMapping("/dtx/scene/editor/templates")
    public R<Map<String, Object>> editorTemplates() { return R.ok(service.editorTemplates()); }

    @SaCheckPermission("focus:dtxScene:edit")
    @PostMapping("/dtx/scene/editor/draft")
    public R<Map<String, Object>> saveDraft(@RequestBody Map<String, Object> body) { return R.ok(service.saveSceneDraft(body)); }

    @SaCheckPermission("focus:dtxScene:edit")
    @GetMapping("/dtx/scene/editor/{id}/preview")
    public R<Map<String, Object>> preview(@PathVariable Long id) { return R.ok(service.previewScene(id)); }

    @SaCheckPermission("focus:dtxScene:edit")
    @PostMapping("/dtx/scene/editor/{id}/submit")
    public R<Map<String, Object>> submit(@PathVariable Long id) { return R.ok(service.submitScene(id)); }

    /* T54 开放接口 */
    @SaCheckPermission("focus:openApi:query")
    @GetMapping("/platform/open-api/doc")
    public R<Map<String, Object>> doc(@RequestParam(required = false) String format) { return R.ok(service.openApiDoc(format)); }

    @SaCheckPermission("focus:openApi:query")
    @GetMapping("/platform/open-api/templates/{type}")
    public R<Map<String, Object>> template(@PathVariable String type) { return R.ok(service.openApiTemplate(type)); }
}
